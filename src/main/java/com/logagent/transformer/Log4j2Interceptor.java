package com.logagent.transformer;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;

public class Log4j2Interceptor {
    private static LogQueue logQueue;
    private static LogEventBuilder eventBuilder;
    private static volatile boolean initialized = false;

    public static void initialize(LogQueue queue, LogEventBuilder builder) {
        logQueue = queue;
        eventBuilder = builder;
        initialized = true;
        AgentLogger.info("Log4j2Interceptor initialized: queue=" + (queue != null) + ", builder=" + (builder != null));
    }

    public static void onLog(Object event) {
        if (!initialized || logQueue == null || eventBuilder == null || event == null) {
            return;
        }

        try {
            com.logagent.model.LogEvent logEvent = eventBuilder.buildFromLog4j2(event);
            boolean offered = logQueue.offer(logEvent);
            if (!offered) {
                AgentLogger.warn("Failed to offer log event to queue, queue may be full");
            }
        } catch (Exception e) {
            AgentLogger.error("Error in Log4j2Interceptor.onLog: " + e.getMessage());
        }
    }
}
