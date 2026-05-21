package com.logagent.sender;

import com.logagent.collector.LogQueue;
import com.logagent.config.AgentConfig;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.LogEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class BatchSender implements Runnable {
    private final LogQueue logQueue;
    private final AgentConfig config;
    private final HttpSender httpSender;
    private final RetryPolicy retryPolicy;
    private final Thread senderThread;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final SendMetrics metrics;

    public BatchSender(LogQueue logQueue, AgentConfig config) {
        this.logQueue = logQueue;
        this.config = config;
        this.httpSender = new HttpSender(config);
        this.retryPolicy = new RetryPolicy(config.getMaxRetries(), config.getRetryInterval());
        this.metrics = new SendMetrics();
        this.senderThread = new Thread(this, "LogAgent-BatchSender");
        this.senderThread.setDaemon(true);
    }

    public void start() {
        if (running.compareAndSet(false, true)) {
            senderThread.start();
            AgentLogger.info("BatchSender started");
        }
    }

    public void stop() {
        if (running.compareAndSet(true, false)) {
            senderThread.interrupt();
            try {
                senderThread.join(5000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            AgentLogger.info("BatchSender stopped");
        }
    }

    @Override
    public void run() {
        List<LogEvent> batch = new ArrayList<>(config.getBatchSize());
        long lastFlushTime = System.currentTimeMillis();

        while (running.get()) {
            try {
                List<LogEvent> drained = logQueue.drain(config.getBatchSize() - batch.size());
                batch.addAll(drained);

                long now = System.currentTimeMillis();
                boolean shouldFlush = batch.size() >= config.getBatchSize() ||
                        (batch.size() > 0 && (now - lastFlushTime) >= config.getFlushInterval());

                if (shouldFlush) {
                    sendBatch(batch);
                    batch.clear();
                    lastFlushTime = now;
                }

                if (!shouldFlush && batch.isEmpty()) {
                    TimeUnit.MILLISECONDS.sleep(100);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                if (!batch.isEmpty()) {
                    sendBatch(batch);
                }
                break;
            } catch (Exception e) {
                AgentLogger.error("Error in BatchSender loop", e);
            }
        }

        if (!batch.isEmpty()) {
            sendBatch(batch);
        }
    }

    private void sendBatch(List<LogEvent> batch) {
        if (batch.isEmpty()) {
            return;
        }

        try {
            HttpSender.SendResult result = httpSender.send(batch);
            if (result.isSuccess()) {
                metrics.recordSuccess(batch.size());
            } else if (result.shouldRetry()) {
                boolean retrySuccess = retrySend(batch);
                if (retrySuccess) {
                    metrics.recordSuccess(batch.size());
                } else {
                    metrics.recordFailure(batch.size());
                }
            } else {
                metrics.recordFailure(batch.size());
                AgentLogger.warn("Failed to send logs (no retry): " + result.getErrorMessage());
            }
        } catch (Exception e) {
            metrics.recordFailure(batch.size());
            AgentLogger.error("Failed to send batch", e);
        }
    }

    private boolean retrySend(List<LogEvent> batch) {
        try {
            retryPolicy.execute(() -> {
                HttpSender.SendResult result = httpSender.send(batch);
                if (!result.isSuccess() && result.shouldRetry()) {
                    throw new RuntimeException("Send failed: " + result.getErrorMessage());
                }
                return result;
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public SendMetrics getMetrics() {
        return metrics;
    }

    public static class SendMetrics {
        private final AtomicLong successCount = new AtomicLong(0);
        private final AtomicLong failureCount = new AtomicLong(0);
        private final AtomicLong lastSendTime = new AtomicLong(0);

        public void recordSuccess(int count) {
            successCount.addAndGet(count);
            lastSendTime.set(System.currentTimeMillis());
        }

        public void recordFailure(int count) {
            failureCount.addAndGet(count);
        }

        public long getSuccessCount() {
            return successCount.get();
        }

        public long getFailureCount() {
            return failureCount.get();
        }

        public long getLastSendTime() {
            return lastSendTime.get();
        }

        public double getSuccessRate() {
            long total = successCount.get() + failureCount.get();
            if (total == 0) {
                return 1.0;
            }
            return (double) successCount.get() / total;
        }
    }
}
