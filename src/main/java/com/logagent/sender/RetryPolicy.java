package com.logagent.sender;

import com.logagent.infrastructure.AgentLogger;

import java.util.concurrent.TimeUnit;

public class RetryPolicy {
    private final int maxRetries;
    private final long initialInterval;

    public RetryPolicy(int maxRetries, long initialInterval) {
        this.maxRetries = maxRetries;
        this.initialInterval = initialInterval;
    }

    public <T> T execute(RetryableTask<T> task) {
        Exception lastException = null;
        int retryCount = 0;

        while (retryCount <= maxRetries) {
            try {
                T result = task.execute();
                if (retryCount > 0) {
                    AgentLogger.info("Operation succeeded after " + retryCount + " retries");
                }
                return result;
            } catch (Exception e) {
                lastException = e;

                if (retryCount < maxRetries) {
                    long delay = initialInterval * (1L << retryCount);
                    AgentLogger.warn("Operation failed, retry " + (retryCount + 1) + "/" + maxRetries +
                            " in " + delay + "ms: " + e.getMessage());
                    try {
                        TimeUnit.MILLISECONDS.sleep(delay);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                retryCount++;
            }
        }

        AgentLogger.error("Operation failed after " + maxRetries + " retries: " +
                (lastException != null ? lastException.getMessage() : "unknown"));
        throw new RuntimeException("Operation failed after retries", lastException);
    }

    public interface RetryableTask<T> {
        T execute() throws Exception;
    }
}
