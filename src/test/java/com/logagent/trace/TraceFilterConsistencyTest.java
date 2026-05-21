package com.logagent.trace;

import com.logagent.collector.LogQueue;
import com.logagent.collector.LogEventBuilder;
import com.logagent.trace.LocalSequenceProvider;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class TraceFilterConsistencyTest {
    
    @Before
    public void setUp() {
        TraceIdGenerator.reset();
        SpanIdGenerator.clear();
        TraceContext.clear();
        TraceIdGenerator.initialize(new LocalSequenceProvider());
    }
    
    @Test
    public void testTraceContextMaintainsSameTraceId() {
        TraceContext.startTrace();
        String traceId1 = TraceContext.getTraceId();
        
        String generated1 = TraceIdGenerator.getInstance().generateWithContext();
        String generated2 = TraceIdGenerator.getInstance().generateWithContext();
        String generated3 = TraceIdGenerator.getInstance().generateWithContext();
        
        assertEquals("Generated traceId should match context", traceId1, generated1);
        assertEquals("Generated traceId should match context", traceId1, generated2);
        assertEquals("Generated traceId should match context", traceId1, generated3);
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testDifferentContextsHaveDifferentTraceIds() throws InterruptedException {
        TraceIdGenerator.reset();
        SpanIdGenerator.clear();
        TraceContext.clear();
        org.slf4j.MDC.clear();
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        TraceContext.startTrace();
        String traceId1 = TraceContext.getTraceId();
        TraceContext.endTrace();
        org.slf4j.MDC.clear();
        
        Thread.sleep(5);
        
        TraceContext.startTrace();
        String traceId2 = TraceContext.getTraceId();
        TraceContext.endTrace();
        org.slf4j.MDC.clear();
        
        Thread.sleep(5);
        
        TraceContext.startTrace();
        String traceId3 = TraceContext.getTraceId();
        TraceContext.endTrace();
        
        assertNotEquals("Different contexts should have different traceIds", traceId1, traceId2);
        assertNotEquals("Different contexts should have different traceIds", traceId2, traceId3);
    }
    
    @Test
    public void testGenerateWithContextReturnsExisting() {
        TraceContext.startTrace();
        String contextTraceId = TraceContext.getTraceId();
        
        for (int i = 0; i < 10; i++) {
            String generated = TraceIdGenerator.getInstance().generateWithContext();
            assertEquals("Should always return existing traceId", contextTraceId, generated);
        }
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testGenerateCreatesNewWhenNoContext() {
        TraceContext.clear();
        
        String traceId1 = TraceIdGenerator.getInstance().generate();
        String traceId2 = TraceIdGenerator.getInstance().generate();
        String traceId3 = TraceIdGenerator.getInstance().generate();
        
        assertNotEquals("Should generate different traceIds", traceId1, traceId2);
        assertNotEquals("Should generate different traceIds", traceId2, traceId3);
    }
    
    @Test
    public void testTraceIdNotChangedByMultipleCalls() {
        TraceContext.startTrace();
        String initialTraceId = TraceContext.getTraceId();
        
        TraceIdGenerator.getInstance().generateWithContext();
        String afterCall1 = TraceContext.getTraceId();
        
        TraceIdGenerator.getInstance().generateWithContext();
        String afterCall2 = TraceContext.getTraceId();
        
        assertEquals("TraceContext should not change", initialTraceId, afterCall1);
        assertEquals("TraceContext should not change", initialTraceId, afterCall2);
        
        TraceContext.endTrace();
    }
}

