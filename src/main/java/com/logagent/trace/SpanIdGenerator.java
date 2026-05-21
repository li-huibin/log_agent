package com.logagent.trace;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class SpanIdGenerator {
    private static final ConcurrentHashMap<String, AtomicLong> childCounters = new ConcurrentHashMap<>();
    
    public static String generateRoot() {
        return "0";
    }
    
    public static String generate() {
        return generateRoot();
    }
    
    public static String generateChild(String parentSpanId) {
        if (parentSpanId == null || parentSpanId.isEmpty()) {
            return generateRoot();
        }
        
        AtomicLong counter = childCounters.computeIfAbsent(parentSpanId, k -> new AtomicLong(0L));
        long childNum = counter.incrementAndGet();
        
        return parentSpanId + "." + childNum;
    }
    
    public static String generateNextSibling(String parentSpanId) {
        if (parentSpanId == null || parentSpanId.isEmpty()) {
            return generateRoot();
        }
        
        int lastDotIndex = parentSpanId.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return generateRoot();
        }
        
        String grandParentSpanId = parentSpanId.substring(0, lastDotIndex);
        AtomicLong counter = childCounters.computeIfAbsent(grandParentSpanId, k -> new AtomicLong(0L));
        long siblingNum = counter.incrementAndGet();
        
        return grandParentSpanId + "." + siblingNum;
    }
    
    public static void cleanup(String spanId) {
        if (spanId != null) {
            childCounters.remove(spanId);
        }
    }
    
    public static void clear() {
        childCounters.clear();
    }
    
    public static void cleanupExpired(long expiryTimeMs) {
        if (childCounters.size() > 10000) {
            childCounters.clear();
        }
    }
    
    public static int getDepth(String spanId) {
        if (spanId == null || spanId.isEmpty()) {
            return 0;
        }
        
        int depth = 0;
        for (int i = 0; i < spanId.length(); i++) {
            if (spanId.charAt(i) == '.') {
                depth++;
            }
        }
        return depth + 1;
    }
    
    public static String getParentSpanId(String spanId) {
        if (spanId == null || spanId.isEmpty()) {
            return null;
        }
        
        int lastDotIndex = spanId.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return null;
        }
        
        return spanId.substring(0, lastDotIndex);
    }
}
