package com.logagent.trace;

import org.junit.Test;
import static org.junit.Assert.*;

public class TraceIdGeneratorContextTest {
    
    @Test
    public void testGenerateWithContext_PriorityTraceContext() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        String existingTraceId = "existing-trace-from-context";
        TraceContext.setTraceId(existingTraceId);
        
        String generated = TraceIdGenerator.getInstance().generateWithContext();
        
        assertEquals("Should use TraceContext traceId", existingTraceId, generated);
        
        TraceContext.clear();
    }
    
    @Test
    public void testGenerateWithContext_PriorityMDC() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        TraceContext.clear();
        
        String mdcTraceId = "existing-trace-from-mdc";
        org.slf4j.MDC.put("traceId", mdcTraceId);
        
        String generated = TraceIdGenerator.getInstance().generateWithContext();
        
        assertEquals("Should use MDC traceId when TraceContext is null", mdcTraceId, generated);
        
        org.slf4j.MDC.remove("traceId");
    }
    
    @Test
    public void testGenerateWithContext_GenerateNew() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        TraceContext.clear();
        org.slf4j.MDC.clear();
        
        String generated = TraceIdGenerator.getInstance().generateWithContext();
        
        assertNotNull("Should generate new traceId", generated);
        assertEquals("TraceId should be 30 chars", 30, generated.length());
        assertTrue("TraceId should be hex digits", generated.matches("^[0-9a-f]{30}$"));
    }
    
    @Test
    public void testGenerateWithContext_PriorityOrder() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        String contextTraceId = "trace-from-context";
        String mdcTraceId = "trace-from-mdc";
        
        TraceContext.setTraceId(contextTraceId);
        org.slf4j.MDC.put("traceId", mdcTraceId);
        
        String generated = TraceIdGenerator.getInstance().generateWithContext();
        
        assertEquals("TraceContext should have highest priority", contextTraceId, generated);
        
        TraceContext.clear();
        org.slf4j.MDC.remove("traceId");
    }
    
    @Test
    public void testGenerateWithContext_MDCAlternativeKey() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        TraceContext.clear();
        org.slf4j.MDC.clear();
        
        String b3TraceId = "b3-trace-id";
        org.slf4j.MDC.put("X-B3-TraceId", b3TraceId);
        
        String generated = TraceIdGenerator.getInstance().generateWithContext();
        
        assertEquals("Should use X-B3-TraceId from MDC", b3TraceId, generated);
        
        org.slf4j.MDC.remove("X-B3-TraceId");
    }
    
    @Test
    public void testGenerate_AlwaysNew() {
        TraceIdGenerator.initialize(new LocalSequenceProvider());
        
        TraceContext.setTraceId("existing-trace");
        
        String generated = TraceIdGenerator.getInstance().generate();
        
        assertNotEquals("generate() should always create new traceId", "existing-trace", generated);
        assertEquals("Generated traceId should be 30 chars", 30, generated.length());
        
        TraceContext.clear();
    }
}
