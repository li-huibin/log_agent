package com.logagent.http;

import com.logagent.trace.TraceContext;
import com.logagent.trace.SpanIdGenerator;
import com.logagent.http.TraceHttpClient.HttpResponse;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class TraceHttpClientTest {
    
    private TraceHttpClient client;
    
    @Before
    public void setUp() {
        client = new TraceHttpClient(3000, 5000);
        SpanIdGenerator.clear();
        TraceContext.clear();
    }
    
    @After
    public void tearDown() {
        TraceContext.clear();
        SpanIdGenerator.clear();
    }
    
    @Test
    public void testGet_WithExistingTrace() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        String parentSpanId = TraceContext.getSpanId();
        
        assertEquals("Root span should be 0", "0", parentSpanId);
        
        try {
            HttpResponse response = client.get("http://httpbin.org/get");
            
            assertNotNull("Response should not be null", response);
            assertEquals("TraceId should be preserved", parentTraceId, response.getTraceId());
            assertTrue("SpanId should be child of parent", response.getSpanId().startsWith("0."));
            
            String currentSpanId = TraceContext.getSpanId();
            assertEquals("Should restore parent span after call", parentSpanId, currentSpanId);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testGet_WithoutExistingTrace() throws Exception {
        assertNull("No trace should exist initially", TraceContext.getTraceId());
        
        try {
            HttpResponse response = client.get("http://httpbin.org/get");
            
            assertNotNull("Response should not be null", response);
            assertNotNull("TraceId should be generated", response.getTraceId());
            assertNotNull("SpanId should be generated", response.getSpanId());
        } finally {
            TraceContext.clear();
        }
    }
    
    @Test
    public void testPostJson() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        
        try {
            String jsonBody = "{\"name\":\"test\",\"value\":123}";
            HttpResponse response = client.postJson("http://httpbin.org/post", jsonBody);
            
            assertNotNull("Response should not be null", response);
            assertEquals("TraceId should be preserved", parentTraceId, response.getTraceId());
            assertTrue("Should be successful", response.isSuccess() || response.getStatusCode() > 0);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testPut() throws Exception {
        TraceContext.startTrace();
        
        try {
            String body = "test data";
            HttpResponse response = client.put("http://httpbin.org/put", body);
            
            assertNotNull("Response should not be null", response);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testDelete() throws Exception {
        TraceContext.startTrace();
        
        try {
            HttpResponse response = client.delete("http://httpbin.org/delete");
            
            assertNotNull("Response should not be null", response);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testMultipleSequentialCalls() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        
        try {
            HttpResponse response1 = client.get("http://httpbin.org/get");
            String spanId1 = response1.getSpanId();
            
            HttpResponse response2 = client.get("http://httpbin.org/get");
            String spanId2 = response2.getSpanId();
            
            HttpResponse response3 = client.get("http://httpbin.org/get");
            String spanId3 = response3.getSpanId();
            
            assertEquals("All calls should have same traceId", parentTraceId, response1.getTraceId());
            assertEquals("All calls should have same traceId", parentTraceId, response2.getTraceId());
            assertEquals("All calls should have same traceId", parentTraceId, response3.getTraceId());
            
            assertNotEquals("Each call should have unique spanId", spanId1, spanId2);
            assertNotEquals("Each call should have unique spanId", spanId2, spanId3);
            
            assertTrue("SpanIds should be siblings", spanId1.startsWith("0."));
            assertTrue("SpanIds should be siblings", spanId2.startsWith("0."));
            assertTrue("SpanIds should be siblings", spanId3.startsWith("0."));
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testAsyncCall() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        String parentSpanId = TraceContext.getSpanId();
        
        try {
            CompletableFuture<HttpResponse> future = client.getAsync("http://httpbin.org/get");
            
            HttpResponse response = future.get(10, TimeUnit.SECONDS);
            
            assertNotNull("Response should not be null", response);
            assertEquals("TraceId should be preserved in async", parentTraceId, response.getTraceId());
            assertTrue("SpanId should be child", response.getSpanId().startsWith("0."));
            
            String currentSpanId = TraceContext.getSpanId();
            assertEquals("Parent context should be restored", parentSpanId, currentSpanId);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testMultipleAsyncCalls() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        
        try {
            CompletableFuture<HttpResponse> future1 = client.getAsync("http://httpbin.org/get");
            CompletableFuture<HttpResponse> future2 = client.getAsync("http://httpbin.org/get");
            CompletableFuture<HttpResponse> future3 = client.getAsync("http://httpbin.org/get");
            
            CompletableFuture.allOf(future1, future2, future3).get(30, TimeUnit.SECONDS);
            
            HttpResponse response1 = future1.get();
            HttpResponse response2 = future2.get();
            HttpResponse response3 = future3.get();
            
            assertEquals("All async calls should have same traceId", parentTraceId, response1.getTraceId());
            assertEquals("All async calls should have same traceId", parentTraceId, response2.getTraceId());
            assertEquals("All async calls should have same traceId", parentTraceId, response3.getTraceId());
            
            assertNotEquals("Each async call should have unique spanId", 
                response1.getSpanId(), response2.getSpanId());
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testCustomHeaders() throws Exception {
        TraceContext.startTrace();
        
        try {
            Map<String, String> headers = new HashMap<>();
            headers.put("X-Custom-Header", "test-value");
            
            HttpResponse response = client.get("http://httpbin.org/get", headers);
            
            assertNotNull("Response should not be null", response);
            assertTrue("Should be successful or have response", response.getStatusCode() > 0);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testDefaultHeaders() throws Exception {
        TraceContext.startTrace();
        
        try {
            client.setDefaultHeader("X-Default-Header", "default-value");
            
            HttpResponse response = client.get("http://httpbin.org/get");
            
            assertNotNull("Response should not be null", response);
            
            client.removeDefaultHeader("X-Default-Header");
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testSpanIdHierarchy() throws Exception {
        TraceContext.startTrace();
        
        try {
            String rootSpanId = TraceContext.getSpanId();
            assertEquals("Root should be 0", "0", rootSpanId);
            
            HttpResponse response1 = client.get("http://httpbin.org/get");
            String childSpan1 = response1.getSpanId();
            
            HttpResponse response2 = client.get("http://httpbin.org/get");
            String childSpan2 = response2.getSpanId();
            
            assertEquals("First child should be 0.1", "0.1", childSpan1);
            assertEquals("Second child should be 0.2", "0.2", childSpan2);
            
            String parent1 = SpanIdGenerator.getParentSpanId(childSpan1);
            String parent2 = SpanIdGenerator.getParentSpanId(childSpan2);
            
            assertEquals("Parent of child1 should be root", rootSpanId, parent1);
            assertEquals("Parent of child2 should be root", rootSpanId, parent2);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testTraceContextRestoredAfterException() throws Exception {
        TraceContext.startTrace();
        String parentTraceId = TraceContext.getTraceId();
        String parentSpanId = TraceContext.getSpanId();
        
        try {
            try {
                client.get("http://invalid-url-that-does-not-exist:9999/test");
                fail("Should throw exception");
            } catch (Exception e) {
            }
            
            String currentTraceId = TraceContext.getTraceId();
            String currentSpanId = TraceContext.getSpanId();
            
            assertEquals("TraceId should be restored after exception", parentTraceId, currentTraceId);
            assertEquals("SpanId should be restored after exception", parentSpanId, currentSpanId);
        } finally {
            TraceContext.endTrace();
        }
    }
    
    @Test
    public void testConcurrentCalls() throws Exception {
        int threadCount = 5;
        CountDownLatch latch = new CountDownLatch(threadCount);
        
        for (int i = 0; i < threadCount; i++) {
            new Thread(() -> {
                TraceHttpClient localClient = null;
                try {
                    localClient = new TraceHttpClient(3000, 5000);
                    TraceContext.startTrace();
                    try {
                        HttpResponse response = localClient.get("http://httpbin.org/get");
                        assertNotNull(response);
                        assertNotNull(response.getTraceId());
                    } finally {
                        TraceContext.endTrace();
                    }
                } catch (Exception e) {
                } finally {
                    if (localClient != null) {
                        localClient.shutdown();
                    }
                    latch.countDown();
                }
            }).start();
        }
        
        boolean completed = latch.await(60, TimeUnit.SECONDS);
        assertTrue("All threads should complete", completed);
    }
}
