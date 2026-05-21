package com.logagent.http;

import com.logagent.infrastructure.AgentLogger;
import com.logagent.trace.TraceContext;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.SpanIdGenerator;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TraceHttpClient {
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String SPAN_ID_HEADER = "X-Span-Id";
    private static final String PARENT_SPAN_ID_HEADER = "X-Parent-Span-Id";
    
    private static final int DEFAULT_CONNECT_TIMEOUT = 5000;
    private static final int DEFAULT_READ_TIMEOUT = 10000;
    
    private static final ExecutorService asyncExecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r);
        t.setName("TraceHttpClient-Async");
        t.setDaemon(true);
        return t;
    });
    
    private int connectTimeout = DEFAULT_CONNECT_TIMEOUT;
    private int readTimeout = DEFAULT_READ_TIMEOUT;
    private Map<String, String> defaultHeaders = new HashMap<>();
    
    public TraceHttpClient() {
    }
    
    public TraceHttpClient(int connectTimeout, int readTimeout) {
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }
    
    public void setDefaultHeader(String name, String value) {
        defaultHeaders.put(name, value);
    }
    
    public void removeDefaultHeader(String name) {
        defaultHeaders.remove(name);
    }
    
    public HttpResponse get(String url) throws Exception {
        return execute(url, "GET", null, null);
    }
    
    public HttpResponse get(String url, Map<String, String> headers) throws Exception {
        return execute(url, "GET", null, headers);
    }
    
    public HttpResponse post(String url, String body) throws Exception {
        return execute(url, "POST", body, null);
    }
    
    public HttpResponse post(String url, String body, Map<String, String> headers) throws Exception {
        return execute(url, "POST", body, headers);
    }
    
    public HttpResponse postJson(String url, String jsonBody) throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return execute(url, "POST", jsonBody, headers);
    }
    
    public HttpResponse put(String url, String body) throws Exception {
        return execute(url, "PUT", body, null);
    }
    
    public HttpResponse put(String url, String body, Map<String, String> headers) throws Exception {
        return execute(url, "PUT", body, headers);
    }
    
    public HttpResponse putJson(String url, String jsonBody) throws Exception {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return execute(url, "PUT", jsonBody, headers);
    }
    
    public HttpResponse delete(String url) throws Exception {
        return execute(url, "DELETE", null, null);
    }
    
    public HttpResponse delete(String url, Map<String, String> headers) throws Exception {
        return execute(url, "DELETE", null, headers);
    }
    
    public HttpResponse delete(String url, String body) throws Exception {
        return execute(url, "DELETE", body, null);
    }
    
    public CompletableFuture<HttpResponse> getAsync(String url) {
        return executeAsync(url, "GET", null, null);
    }
    
    public CompletableFuture<HttpResponse> getAsync(String url, Map<String, String> headers) {
        return executeAsync(url, "GET", null, headers);
    }
    
    public CompletableFuture<HttpResponse> postAsync(String url, String body) {
        return executeAsync(url, "POST", body, null);
    }
    
    public CompletableFuture<HttpResponse> postAsync(String url, String body, Map<String, String> headers) {
        return executeAsync(url, "POST", body, headers);
    }
    
    public CompletableFuture<HttpResponse> postJsonAsync(String url, String jsonBody) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return executeAsync(url, "POST", jsonBody, headers);
    }
    
    public CompletableFuture<HttpResponse> putAsync(String url, String body) {
        return executeAsync(url, "PUT", body, null);
    }
    
    public CompletableFuture<HttpResponse> putAsync(String url, String body, Map<String, String> headers) {
        return executeAsync(url, "PUT", body, headers);
    }
    
    public CompletableFuture<HttpResponse> deleteAsync(String url) {
        return executeAsync(url, "DELETE", null, null);
    }
    
    public CompletableFuture<HttpResponse> deleteAsync(String url, Map<String, String> headers) {
        return executeAsync(url, "DELETE", null, headers);
    }
    
    private HttpResponse execute(String url, String method, String body, Map<String, String> headers) throws Exception {
        String parentTraceId = TraceContext.getTraceId();
        String parentSpanId = TraceContext.getSpanId();
        
        if (parentTraceId == null || parentTraceId.isEmpty()) {
            parentTraceId = TraceIdGenerator.getInstance().generateWithContext();
            parentSpanId = "0";
            TraceContext.setTraceId(parentTraceId);
            TraceContext.setSpanId(parentSpanId);
        }
        
        String childSpanId = SpanIdGenerator.generateChild(parentSpanId);
        
        TraceContext.setSpanId(childSpanId);
        TraceContext.setParentSpanId(parentSpanId);
        setMDC(parentTraceId, childSpanId);
        
        try {
            AgentLogger.info(String.format("HTTP %s: %s, TraceId=%s, SpanId=%s, ParentSpanId=%s", 
                method, url, parentTraceId, childSpanId, parentSpanId));
            
            HttpResponse response = doExecute(url, method, body, headers, parentTraceId, childSpanId);
            
            AgentLogger.info(String.format("HTTP %s completed: %s, status=%d", method, url, response.getStatusCode()));
            
            return response;
        } finally {
            TraceContext.setSpanId(parentSpanId);
            TraceContext.setParentSpanId(null);
            setMDC(parentTraceId, parentSpanId);
        }
    }
    
    private void setMDC(String traceId, String spanId) {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "traceId", traceId);
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "spanId", spanId);
        } catch (Exception e) {
        }
    }
    
    private CompletableFuture<HttpResponse> executeAsync(String url, String method, String body, Map<String, String> headers) {
        String parentTraceId = TraceContext.getTraceId();
        String parentSpanId = TraceContext.getSpanId();
        
        if (parentTraceId == null || parentTraceId.isEmpty()) {
            parentTraceId = TraceIdGenerator.getInstance().generateWithContext();
            parentSpanId = "0";
        }
        
        final String traceId = parentTraceId;
        final String spanId = parentSpanId;
        final String childSpanId = SpanIdGenerator.generateChild(spanId);
        
        AgentLogger.info(String.format("HTTP Async %s: %s, TraceId=%s, SpanId=%s", 
            method, url, traceId, childSpanId));
        
        return CompletableFuture.supplyAsync(() -> {
            TraceContext.setTraceId(traceId);
            TraceContext.setSpanId(childSpanId);
            TraceContext.setParentSpanId(spanId);
            
            try {
                return doExecute(url, method, body, headers, traceId, childSpanId);
            } catch (Exception e) {
                throw new RuntimeException("HTTP request failed: " + url, e);
            } finally {
                TraceContext.clear();
            }
        }, asyncExecutor);
    }
    
    private HttpResponse doExecute(String url, String method, String body, 
                                   Map<String, String> headers, 
                                   String traceId, String spanId) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL urlObj = new URL(url);
            conn = (HttpURLConnection) urlObj.openConnection();
            
            conn.setRequestMethod(method);
            conn.setConnectTimeout(connectTimeout);
            conn.setReadTimeout(readTimeout);
            conn.setDoInput(true);
            
            if (body != null && !body.isEmpty()) {
                conn.setDoOutput(true);
            }
            
            conn.setRequestProperty(TRACE_ID_HEADER, traceId);
            conn.setRequestProperty(SPAN_ID_HEADER, spanId);
            
            if (TraceContext.getParentSpanId() != null) {
                conn.setRequestProperty(PARENT_SPAN_ID_HEADER, TraceContext.getParentSpanId());
            }
            
            for (Map.Entry<String, String> entry : defaultHeaders.entrySet()) {
                conn.setRequestProperty(entry.getKey(), entry.getValue());
            }
            
            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    conn.setRequestProperty(entry.getKey(), entry.getValue());
                }
            }
            
            if (body != null && !body.isEmpty()) {
                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = body.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }
            }
            
            int statusCode = conn.getResponseCode();
            
            StringBuilder responseBody = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(
                        statusCode >= 200 && statusCode < 300 
                            ? conn.getInputStream() 
                            : conn.getErrorStream(), 
                        StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    responseBody.append(line);
                }
            } catch (Exception e) {
            }
            
            Map<String, String> responseHeaders = new HashMap<>();
            for (Map.Entry<String, java.util.List<String>> entry : conn.getHeaderFields().entrySet()) {
                if (entry.getKey() != null && !entry.getValue().isEmpty()) {
                    responseHeaders.put(entry.getKey(), entry.getValue().get(0));
                }
            }
            
            return new HttpResponse(statusCode, responseBody.toString(), responseHeaders, traceId, spanId);
            
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
    
    public void shutdown() {
        asyncExecutor.shutdown();
    }
    
    public static class HttpResponse {
        private final int statusCode;
        private final String body;
        private final Map<String, String> headers;
        private final String traceId;
        private final String spanId;
        
        public HttpResponse(int statusCode, String body, Map<String, String> headers, 
                           String traceId, String spanId) {
            this.statusCode = statusCode;
            this.body = body;
            this.headers = headers;
            this.traceId = traceId;
            this.spanId = spanId;
        }
        
        public int getStatusCode() {
            return statusCode;
        }
        
        public String getBody() {
            return body;
        }
        
        public Map<String, String> getHeaders() {
            return headers;
        }
        
        public String getTraceId() {
            return traceId;
        }
        
        public String getSpanId() {
            return spanId;
        }
        
        public boolean isSuccess() {
            return statusCode >= 200 && statusCode < 300;
        }
        
        @Override
        public String toString() {
            return String.format("HttpResponse{status=%d, traceId=%s, spanId=%s, body=%s}", 
                statusCode, traceId, spanId, body != null && body.length() > 100 ? body.substring(0, 100) + "..." : body);
        }
    }
}
