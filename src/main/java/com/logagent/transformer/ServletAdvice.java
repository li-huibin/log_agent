package com.logagent.transformer;

import com.logagent.infrastructure.AgentLogger;
import com.logagent.trace.TraceContext;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.SpanIdGenerator;
import net.bytebuddy.asm.Advice;

public class ServletAdvice {
    
    @Advice.OnMethodEnter
    public static void onEnter(
            @Advice.Argument(value = 0, optional = true) Object request,
            @Advice.Argument(value = 1, optional = true) Object response) {
        
        try {
            if (TraceContext.getTraceId() != null) {
                return;
            }
            
            String traceId = null;
            
            if (request instanceof javax.servlet.http.HttpServletRequest) {
                javax.servlet.http.HttpServletRequest httpRequest = (javax.servlet.http.HttpServletRequest) request;
                traceId = httpRequest.getHeader("X-Trace-Id");
                if (traceId == null || traceId.isEmpty()) {
                    traceId = httpRequest.getHeader("traceId");
                }
            }
            
            if (traceId == null || traceId.isEmpty()) {
                traceId = TraceIdGenerator.getInstance().generate();
            }
            
            TraceContext.setTraceId(traceId);
            TraceContext.setSpanId("0");
            
            setMDC(traceId, "0");
            
        } catch (Exception e) {
            AgentLogger.error("Failed to setup trace context in servlet", e);
        }
    }
    
    @Advice.OnMethodExit(onThrowable = Throwable.class)
    public static void onExit() {
        try {
            clearMDC();
            TraceContext.clear();
        } catch (Exception e) {
        }
    }
    
    public static void setMDC(String traceId, String spanId) {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "traceId", traceId);
            mdcClass.getMethod("put", String.class, String.class).invoke(null, "spanId", spanId);
        } catch (Exception e) {
        }
    }
    
    public static void clearMDC() {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            mdcClass.getMethod("remove", String.class).invoke(null, "traceId");
            mdcClass.getMethod("remove", String.class).invoke(null, "spanId");
            mdcClass.getMethod("clear").invoke(null);
        } catch (Exception e) {
        }
    }
}
