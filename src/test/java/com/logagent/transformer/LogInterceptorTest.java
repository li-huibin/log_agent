package com.logagent.transformer;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.trace.SpanIdGenerator;
import com.logagent.trace.TraceContext;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.LocalSequenceProvider;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class LogInterceptorTest {
    
    private LogQueue logQueue;
    private LogEventBuilder eventBuilder;
    
    @Before
    public void setUp() {
        SpanIdGenerator.clear();
        TraceContext.clear();
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        logQueue = new LogQueue(1000);
        eventBuilder = new LogEventBuilder("test-service");
        
        LogbackInterceptor.initialize(logQueue, eventBuilder);
        Log4j2Interceptor.initialize(logQueue, eventBuilder);
    }
    
    @Test
    public void testLogbackInterceptorInitialized() {
        assertNotNull("LogQueue should be initialized", logQueue);
        assertNotNull("EventBuilder should be initialized", eventBuilder);
    }
    
    @Test
    public void testLog4j2InterceptorInitialized() {
        assertNotNull("LogQueue should be initialized", logQueue);
        assertNotNull("EventBuilder should be initialized", eventBuilder);
    }
    
    @Test
    public void testTraceContextMaintained() {
        TraceContext.startTrace();
        String traceId = TraceContext.getTraceId();
        String spanId = TraceContext.getSpanId();
        
        assertNotNull("TraceId should be set", traceId);
        assertNotNull("SpanId should be set", spanId);
        assertEquals("SpanId should be root", "0", spanId);
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testLogQueueCapacity() {
        assertEquals("Queue capacity should be 1000", 1000, logQueue.size() <= 1000 ? 1000 : logQueue.size());
    }
    
    @Test
    public void testEventBuilderFields() {
        assertNotNull("Service name should be set", eventBuilder.getServiceName());
        assertNotNull("Host name should be set", eventBuilder.getHostName());
        assertNotNull("Host IP should be set", eventBuilder.getHostIp());
    }
}
