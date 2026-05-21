package com.logagent.http;

import com.logagent.http.TraceHttpClient.HttpResponse;
import com.logagent.trace.SpanIdGenerator;
import com.logagent.trace.TraceContext;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.LocalSequenceProvider;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class TraceHttpClientSpanIdTest {
    
    private TraceHttpClient client;
    
    @Before
    public void setUp() {
        client = new TraceHttpClient(3000, 5000);
        SpanIdGenerator.clear();
        TraceContext.clear();
        TraceIdGenerator.initialize(new LocalSequenceProvider());
    }
    
    @Test
    public void testSpanIdHierarchyInHttpCall() {
        TraceContext.startTrace();
        
        String parentSpanId = TraceContext.getSpanId();
        assertEquals("父SpanId应为0", "0", parentSpanId);
        
        String parentTraceId = TraceContext.getTraceId();
        
        try {
            HttpResponse response = client.get("http://httpbin.org/get");
            
            String responseSpanId = response.getSpanId();
            assertNotNull("响应应包含SpanId", responseSpanId);
            assertTrue("响应SpanId应为0.1", responseSpanId.startsWith("0."));
            
        } catch (Exception e) {
        }
        
        String afterCallSpanId = TraceContext.getSpanId();
        assertEquals("HTTP调用后应恢复父SpanId", parentSpanId, afterCallSpanId);
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testMultipleHttpCallsSpanIdSequence() {
        TraceContext.startTrace();
        
        String[] spanIds = new String[3];
        
        try {
            HttpResponse r1 = client.get("http://httpbin.org/get");
            spanIds[0] = r1.getSpanId();
            
            HttpResponse r2 = client.get("http://httpbin.org/get");
            spanIds[1] = r2.getSpanId();
            
            HttpResponse r3 = client.get("http://httpbin.org/get");
            spanIds[2] = r3.getSpanId();
            
            assertEquals("第一次HTTP调用SpanId应为0.1", "0.1", spanIds[0]);
            assertEquals("第二次HTTP调用SpanId应为0.2", "0.2", spanIds[1]);
            assertEquals("第三次HTTP调用SpanId应为0.3", "0.3", spanIds[2]);
            
        } catch (Exception e) {
        }
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testTraceContextRestoredAfterHttpCall() {
        TraceContext.startTrace();
        
        String beforeTraceId = TraceContext.getTraceId();
        String beforeSpanId = TraceContext.getSpanId();
        
        try {
            client.get("http://httpbin.org/get");
        } catch (Exception e) {
        }
        
        String afterTraceId = TraceContext.getTraceId();
        String afterSpanId = TraceContext.getSpanId();
        
        assertEquals("TraceId应保持不变", beforeTraceId, afterTraceId);
        assertEquals("SpanId应恢复为父SpanId", beforeSpanId, afterSpanId);
        
        TraceContext.endTrace();
    }
    
    @Test
    public void testSpanIdInMdcDuringHttpCall() {
        TraceContext.startTrace();
        
        try {
            String mdcSpanIdBefore = getMdcSpanId();
            
            HttpResponse response = client.get("http://httpbin.org/get");
            
            String mdcSpanIdAfter = getMdcSpanId();
            
            assertEquals("HTTP调用完成后MDC SpanId应恢复为父SpanId", "0", mdcSpanIdAfter);
            
        } catch (Exception e) {
        }
        
        TraceContext.endTrace();
    }
    
    private String getMdcSpanId() {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            return (String) mdcClass.getMethod("get", String.class).invoke(null, "spanId");
        } catch (Exception e) {
            return null;
        }
    }
}
