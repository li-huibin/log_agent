package com.logagent.infrastructure;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class AgentLogger {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    
    private static final String LOGGER_NAME = "com.logagent.LogAgent";
    private static volatile boolean slf4jAvailable = false;
    private static volatile Object logger = null;
    
    static {
        try {
            Class<?> loggerFactoryClass = Class.forName("org.slf4j.LoggerFactory");
            Class<?> loggerClass = Class.forName("org.slf4j.Logger");
            
            Object loggerFactory = loggerFactoryClass.getMethod("getLogger", String.class)
                    .invoke(null, LOGGER_NAME);
            
            if (loggerFactory != null) {
                logger = loggerFactory;
                slf4jAvailable = true;
            }
        } catch (Throwable e) {
            slf4jAvailable = false;
            logToSystem("INFO", "SLF4J not available, using System.err for logging");
        }
    }
    
    public static void info(String message) {
        if (slf4jAvailable) {
            logWithSlf4j("info", message);
        } else {
            logToSystem("INFO", message);
        }
    }
    
    public static void warn(String message) {
        if (slf4jAvailable) {
            logWithSlf4j("warn", message);
        } else {
            logToSystem("WARN", message);
        }
    }
    
    public static void error(String message) {
        if (slf4jAvailable) {
            logWithSlf4j("error", message);
        } else {
            logToSystem("ERROR", message);
        }
    }
    
    public static void error(String message, Throwable t) {
        if (slf4jAvailable) {
            logWithSlf4j("error", message, t);
        } else {
            logToSystem("ERROR", message);
            if (t != null) {
                System.err.println("[LogAgent] " + formatTimestamp() + " ERROR " + t.getClass().getName() + ": " + t.getMessage());
                t.printStackTrace(System.err);
            }
        }
    }
    
    private static void logWithSlf4j(String level, String message) {
        logWithSlf4j(level, message, null);
    }
    
    private static void logWithSlf4j(String level, String message, Throwable t) {
        try {
            Class<?> loggerClass = Class.forName("org.slf4j.Logger");
            
            Class<?>[] paramTypes = t != null 
                    ? new Class<?>[]{String.class, Throwable.class}
                    : new Class<?>[]{String.class};
            
            Object[] params = t != null 
                    ? new Object[]{message, t}
                    : new Object[]{message};
            
            loggerClass.getMethod(level, paramTypes).invoke(logger, params);
        } catch (Exception e) {
            logToSystem(level.toUpperCase(), message);
            if (t != null) {
                t.printStackTrace(System.err);
            }
        }
    }
    
    private static void logToSystem(String level, String message) {
        System.err.println("[LogAgent] " + formatTimestamp() + " " + level + " " + message);
    }
    
    private static String formatTimestamp() {
        return FORMATTER.format(Instant.now());
    }
    
    public static boolean isSlf4jAvailable() {
        return slf4jAvailable;
    }
}
