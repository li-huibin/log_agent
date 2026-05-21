package com.logagent.monitor;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.FileMonitorConfig;
import com.logagent.model.LogEvent;
import com.logagent.trace.TraceContext;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

public class LogFileMonitor implements Runnable {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    
    private final FileMonitorConfig config;
    private final LogQueue logQueue;
    private final LogEventBuilder eventBuilder;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread monitorThread;
    private long lastPosition = 0;
    
    public LogFileMonitor(FileMonitorConfig config, LogQueue logQueue, LogEventBuilder eventBuilder) {
        this.config = config;
        this.logQueue = logQueue;
        this.eventBuilder = eventBuilder;
    }
    
    public void start() {
        if (running.compareAndSet(false, true)) {
            monitorThread = new Thread(this, "LogFileMonitor-" + config.getServiceName());
            monitorThread.setDaemon(true);
            monitorThread.start();
            AgentLogger.info("LogFileMonitor started for: " + config.getServiceName() + " -> " + config.getFilePath());
        }
    }
    
    public void stop() {
        if (running.compareAndSet(true, false)) {
            if (monitorThread != null) {
                monitorThread.interrupt();
                try {
                    monitorThread.join(3000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            AgentLogger.info("LogFileMonitor stopped for: " + config.getServiceName());
        }
    }
    
    @Override
    public void run() {
        Path filePath = Paths.get(config.getFilePath());
        
        while (running.get()) {
            try {
                if (!Files.exists(filePath)) {
                    Thread.sleep(5000);
                    continue;
                }
                
                long currentSize = Files.size(filePath);
                
                if (currentSize < lastPosition) {
                    lastPosition = 0;
                }
                
                if (currentSize > lastPosition) {
                    readNewLines(filePath);
                }
                
                Thread.sleep(1000);
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                AgentLogger.error("Error monitoring file: " + config.getFilePath(), e);
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }
    
    private void readNewLines(Path filePath) {
        try (RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "r")) {
            raf.seek(lastPosition);
            
            String line;
            while ((line = raf.readLine()) != null) {
                line = new String(line.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
                processLine(line);
            }
            
            lastPosition = raf.getFilePointer();
            
        } catch (IOException e) {
            AgentLogger.error("Failed to read file: " + config.getFilePath(), e);
        }
    }
    
    private void processLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            return;
        }
        
        try {
            LogEvent event = buildLogEvent(line);
            logQueue.offer(event);
        } catch (Exception e) {
            AgentLogger.error("Failed to process log line", e);
        }
    }
    
    private LogEvent buildLogEvent(String line) {
        LogEvent.Builder builder = LogEvent.builder();
        
        builder.service(config.getServiceName());
        builder.timestamp(FORMATTER.format(Instant.now()));
        builder.message(line);
        builder.severity("INFO");
        builder.ip(eventBuilder.getHostIp());
        builder.traceId(com.logagent.trace.TraceIdGenerator.getInstance().generate());

        return builder.build();
    }
    
    public String getServiceName() {
        return config.getServiceName();
    }
    
    public boolean isRunning() {
        return running.get();
    }
}
