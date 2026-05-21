package com.logagent.trace;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.LogEvent;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class TraceFilter implements Filter {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    
    private static final String TRACE_ID_HEADER = "traceId";
    private static final String SPAN_ID_HEADER = "spanId";
    
    private final LogQueue logQueue;
    private final LogEventBuilder eventBuilder;
    
    public TraceFilter(LogQueue logQueue, LogEventBuilder eventBuilder) {
        this.logQueue = logQueue;
        this.eventBuilder = eventBuilder;
    }
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        if (!(request instanceof HttpServletRequest) || !(response instanceof HttpServletResponse)) {
            chain.doFilter(request, response);
            return;
        }
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        String traceId = httpRequest.getHeader(TRACE_ID_HEADER);
        String spanId = null;
        
        try {
            if (traceId == null || traceId.isEmpty()) {
                TraceContext.startTrace();
                traceId = TraceContext.getTraceId();
                spanId = TraceContext.getSpanId();
            } else {
                spanId = httpRequest.getHeader(SPAN_ID_HEADER);
                if (spanId == null || spanId.isEmpty()) {
                    spanId = "0";
                }
                TraceContext.setTraceId(traceId);
                TraceContext.setSpanId(spanId);
            }
            
            setMDC(traceId, spanId);
            
            httpResponse.setHeader(TRACE_ID_HEADER, traceId);
            httpResponse.setHeader(SPAN_ID_HEADER, spanId);
            
            long startTime = System.currentTimeMillis();
            
            try {
                chain.doFilter(request, response);
            } finally {
                long duration = System.currentTimeMillis() - startTime;
                
                logRequest(httpRequest, httpResponse, traceId, duration);
            }
            
        } catch (Exception e) {
            AgentLogger.error("Error in TraceFilter", e);
            throw e;
        } finally {
            clearMDC();
            TraceContext.clear();
        }
    }
    
    private void setMDC(String traceId, String spanId) {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "traceId", traceId);
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "spanId", spanId);
        } catch (Exception e) {
            AgentLogger.warn("Failed to set MDC: " + e.getMessage());
        }
    }
    
    private void clearMDC() {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            mdcClass.getMethod("remove", String.class).invoke(null, "traceId");
            mdcClass.getMethod("remove", String.class).invoke(null, "spanId");
        } catch (Exception e) {
        }
    }
    
    @Override
    public void destroy() {
    }
    
    private void logRequest(HttpServletRequest request, HttpServletResponse response,
                           String traceId, long duration) {
        try {
            LogEvent.Builder builder = LogEvent.builder();
            
            builder.traceId(traceId);
            builder.spanId(TraceContext.getSpanId());
            builder.severity(response.getStatus() >= 400 ? "ERROR" : "INFO");
            builder.timestamp(FORMATTER.format(Instant.now()));
            
            builder.method(request.getMethod());
            builder.path(request.getRequestURI());
            builder.statusCode(response.getStatus());
            builder.duration(duration);
            
            builder.message(String.format("%s %s - %d (%dms)",
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                duration));
            
            builder.userAgent(request.getHeader("User-Agent"));
            
            String clientIp = getClientIp(request);
            builder.ip(clientIp);
            
            builder.threadName(Thread.currentThread().getName());
            
            LogEvent event = builder.build();
            logQueue.offer(event);
            
        } catch (Exception e) {
            AgentLogger.error("Failed to log request", e);
        }
    }
    
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        
        return ip;
    }
}
