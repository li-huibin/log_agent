package com.logagent;

import com.logagent.config.AgentConfig;
import com.logagent.collector.LogQueue;
import com.logagent.collector.LogEventBuilder;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.LocalSequenceProvider;
import com.logagent.transformer.LogbackInterceptor;
import com.logagent.transformer.Log4j2Interceptor;
import com.logagent.sender.BatchSender;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class AgentNoConfigTest {
    
    @Test
    public void testAgentWorksWithoutFileMonitorConfig() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        AgentConfig config = AgentConfig.defaultConfig();
        
        LogQueue logQueue = new LogQueue(config.getQueueCapacity());
        LogEventBuilder eventBuilder = new LogEventBuilder(config.getAppName());
        
        LogbackInterceptor.initialize(logQueue, eventBuilder);
        Log4j2Interceptor.initialize(logQueue, eventBuilder);
        
        assertNotNull("LogQueue should be initialized", logQueue);
        assertNotNull("EventBuilder should be initialized", eventBuilder);
        
        BatchSender sender = new BatchSender(logQueue, config);
        sender.start();
        
        assertNotNull("BatchSender should be started", sender);
        
        sender.stop();
    }
    
    @Test
    public void testDefaultConfigIsValid() {
        AgentConfig config = AgentConfig.defaultConfig();
        
        assertTrue("Agent should be enabled by default", config.isEnabled());
        assertNotNull("ServerUrl should have default value", config.getServerUrl());
        assertTrue("BatchSize should be positive", config.getBatchSize() > 0);
        assertTrue("FlushInterval should be positive", config.getFlushInterval() > 0);
        assertTrue("QueueCapacity should be positive", config.getQueueCapacity() > 0);
    }
    
    @Test
    public void testLogQueueWorksIndependently() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        LogQueue logQueue = new LogQueue(100);
        
        assertNotNull("LogQueue should work without file monitoring config", logQueue);
        assertEquals("Initial size should be 0", 0, logQueue.size());
    }
}
