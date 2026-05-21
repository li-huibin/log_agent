package com.logagent.trace;

import java.util.concurrent.ConcurrentHashMap;

public class TraceContext {
    private static final ThreadLocal<String> traceIdHolder = new ThreadLocal<>();
    private static final ThreadLocal<String> spanIdHolder = new ThreadLocal<>();
    private static final ThreadLocal<String> parentSpanIdHolder = new ThreadLocal<>();
    
    private static final ConcurrentHashMap<String, TraceInfo> traceCache = new ConcurrentHashMap<>();
    
    public static void startTrace() {
        String traceId = TraceIdGenerator.getInstance().generateWithContext();
        String spanId = SpanIdGenerator.generateRoot();
        
        traceIdHolder.set(traceId);
        spanIdHolder.set(spanId);
        parentSpanIdHolder.remove();
        
        TraceInfo info = new TraceInfo(traceId, spanId, System.currentTimeMillis());
        traceCache.put(traceId, info);
    }
    
    public static void startTrace(String traceId) {
        if (traceId == null || traceId.isEmpty()) {
            startTrace();
            return;
        }
        
        String spanId = SpanIdGenerator.generateRoot();
        
        traceIdHolder.set(traceId);
        spanIdHolder.set(spanId);
        parentSpanIdHolder.remove();
        
        TraceInfo info = traceCache.get(traceId);
        if (info == null) {
            info = new TraceInfo(traceId, spanId, System.currentTimeMillis());
            traceCache.put(traceId, info);
        } else {
            info.updateSpanId(spanId);
        }
    }
    
    public static void continueSpan() {
        String currentTraceId = getTraceId();
        String currentSpanId = getSpanId();
        
        if (currentTraceId == null) {
            startTrace();
            return;
        }
        
        String childSpanId = SpanIdGenerator.generateChild(currentSpanId);
        
        parentSpanIdHolder.set(currentSpanId);
        spanIdHolder.set(childSpanId);
        
        TraceInfo info = traceCache.get(currentTraceId);
        if (info != null) {
            info.updateSpanId(childSpanId);
        }
    }
    
    public static void endTrace() {
        String traceId = traceIdHolder.get();
        if (traceId != null) {
            TraceInfo info = traceCache.get(traceId);
            if (info != null) {
                info.setEndTime(System.currentTimeMillis());
            }
        }
        
        clear();
    }
    
    public static void clear() {
        traceIdHolder.remove();
        spanIdHolder.remove();
        parentSpanIdHolder.remove();
    }
    
    public static String getTraceId() {
        return traceIdHolder.get();
    }
    
    public static String getSpanId() {
        return spanIdHolder.get();
    }
    
    public static String getParentSpanId() {
        return parentSpanIdHolder.get();
    }
    
    public static void setTraceId(String traceId) {
        traceIdHolder.set(traceId);
    }
    
    public static void setSpanId(String spanId) {
        spanIdHolder.set(spanId);
    }
    
    public static void setParentSpanId(String parentSpanId) {
        parentSpanIdHolder.set(parentSpanId);
    }
    
    public static TraceInfo getTraceInfo(String traceId) {
        return traceCache.get(traceId);
    }
    
    public static void cleanExpiredTraces(long expiryTime) {
        long now = System.currentTimeMillis();
        traceCache.entrySet().removeIf(entry -> {
            TraceInfo info = entry.getValue();
            return info.getEndTime() > 0 && (now - info.getEndTime()) > expiryTime;
        });
    }
    
    public static class TraceInfo {
        private final String traceId;
        private volatile String spanId;
        private final long startTime;
        private volatile long endTime;
        
        public TraceInfo(String traceId, String spanId, long startTime) {
            this.traceId = traceId;
            this.spanId = spanId;
            this.startTime = startTime;
            this.endTime = 0L;
        }
        
        public String getTraceId() {
            return traceId;
        }
        
        public String getSpanId() {
            return spanId;
        }
        
        public void updateSpanId(String spanId) {
            this.spanId = spanId;
        }
        
        public long getStartTime() {
            return startTime;
        }
        
        public long getEndTime() {
            return endTime;
        }
        
        public void setEndTime(long endTime) {
            this.endTime = endTime;
        }
        
        public long getDuration() {
            if (endTime > 0) {
                return endTime - startTime;
            }
            return System.currentTimeMillis() - startTime;
        }
    }
}
