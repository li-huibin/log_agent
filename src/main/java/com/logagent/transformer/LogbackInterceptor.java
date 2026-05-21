package com.logagent.transformer;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.model.LogEvent;
import com.logagent.infrastructure.AgentLogger;

public class LogbackInterceptor {
    private static LogQueue logQueue;
    private static LogEventBuilder eventBuilder;
    private static volatile boolean initialized = false;

    public static void initialize(LogQueue queue, LogEventBuilder builder) {
        logQueue = queue;
        eventBuilder = builder;
        initialized = true;
        AgentLogger.info("LogbackInterceptor initialized: queue=" + (queue != null) + ", builder=" + (builder != null));
    }

    public static void onLog(Object event) {
        if (!initialized || logQueue == null || eventBuilder == null || event == null) {
            return;
        }

        try {
            LogEvent logEvent = eventBuilder.buildFromLogback(event);
            boolean offered = logQueue.offer(logEvent);
            if (!offered) {
                AgentLogger.warn("Failed to offer log event to queue, queue may be full");
            }
        } catch (Exception e) {
            AgentLogger.error("Error in LogbackInterceptor.onLog: " + e.getMessage());
        }
    }
}
