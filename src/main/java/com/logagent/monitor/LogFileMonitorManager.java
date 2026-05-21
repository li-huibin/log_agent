package com.logagent.monitor;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.FileMonitorConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class LogFileMonitorManager {
    private final List<LogFileMonitor> monitors;
    private final LogQueue logQueue;
    private final LogEventBuilder eventBuilder;
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    
    public LogFileMonitorManager(LogQueue logQueue, LogEventBuilder eventBuilder) {
        this.monitors = new ArrayList<>();
        this.logQueue = logQueue;
        this.eventBuilder = eventBuilder;
    }
    
    public void initialize(List<FileMonitorConfig> configs) {
        if (initialized.compareAndSet(false, true)) {
            if (configs == null || configs.isEmpty()) {
                AgentLogger.info("No file monitor configs provided");
                return;
            }
            
            for (FileMonitorConfig config : configs) {
                if (config != null && config.isEnabled() && config.getFilePath() != null) {
                    try {
                        LogFileMonitor monitor = new LogFileMonitor(config, logQueue, eventBuilder);
                        monitors.add(monitor);
                        monitor.start();
                    } catch (Exception e) {
                        AgentLogger.error("Failed to start monitor for: " + config.getServiceName(), e);
                    }
                }
            }
            
            AgentLogger.info("LogFileMonitorManager initialized with " + monitors.size() + " monitors");
        }
    }
    
    public void shutdown() {
        if (initialized.get()) {
            for (LogFileMonitor monitor : monitors) {
                try {
                    monitor.stop();
                } catch (Exception e) {
                    AgentLogger.error("Failed to stop monitor: " + monitor.getServiceName(), e);
                }
            }
            monitors.clear();
            AgentLogger.info("LogFileMonitorManager shutdown complete");
        }
    }
    
    public int getActiveMonitorCount() {
        return (int) monitors.stream().filter(LogFileMonitor::isRunning).count();
    }
}
