package com.logagent.infrastructure;

import org.junit.Test;
import static org.junit.Assert.*;

public class AgentLoggerTest {
    
    @Test
    public void testSlf4jDetection() {
        boolean available = AgentLogger.isSlf4jAvailable();
        System.out.println("SLF4J available: " + available);
        
        assertTrue("SLF4J should be available in test environment", available);
    }
    
    @Test
    public void testInfoLogging() {
        AgentLogger.info("Test info message");
    }
    
    @Test
    public void testWarnLogging() {
        AgentLogger.warn("Test warning message");
    }
    
    @Test
    public void testErrorLogging() {
        AgentLogger.error("Test error message");
    }
    
    @Test
    public void testErrorWithException() {
        Exception e = new RuntimeException("Test exception");
        AgentLogger.error("Test error with exception", e);
    }
    
    @Test
    public void testMultipleLogCalls() {
        for (int i = 0; i < 5; i++) {
            AgentLogger.info("Test message " + i);
        }
    }
}
