package com.logagent.trace;

import com.logagent.infrastructure.AgentLogger;

import java.lang.management.ManagementFactory;
import java.net.InetAddress;

public class TraceIdGenerator {
    private final String ipHex;
    private final String processId;
    private final SequenceProvider sequenceProvider;
    
    private static volatile TraceIdGenerator instance;
    
    private TraceIdGenerator(SequenceProvider sequenceProvider) {
        this.ipHex = generateIpHex();
        this.processId = generateProcessId();
        this.sequenceProvider = sequenceProvider != null ? sequenceProvider : new LocalSequenceProvider();
        
        AgentLogger.info("TraceIdGenerator initialized with IP hex: " + ipHex + ", process ID: " + processId);
    }
    
    public static TraceIdGenerator getInstance() {
        if (instance == null) {
            synchronized (TraceIdGenerator.class) {
                if (instance == null) {
                    instance = new TraceIdGenerator(null);
                }
            }
        }
        return instance;
    }
    
    public static void initialize(SequenceProvider sequenceProvider) {
        synchronized (TraceIdGenerator.class) {
            if (instance != null) {
                AgentLogger.warn("TraceIdGenerator re-initializing with new sequence provider");
            }
            instance = new TraceIdGenerator(sequenceProvider);
        }
    }
    
    public static void reset() {
        synchronized (TraceIdGenerator.class) {
            instance = null;
        }
    }
    
    public String generate() {
        long timestamp = System.currentTimeMillis();
        int seq = getNextSequence();
        
        StringBuilder sb = new StringBuilder(30);
        sb.append(ipHex);
        sb.append(String.format("%013d", timestamp));
        sb.append(String.format("%04d", seq));
        sb.append(processId);
        
        return sb.toString();
    }
    
    public String generateWithContext() {
        String traceId = TraceContext.getTraceId();
        if (traceId != null && !traceId.isEmpty()) {
            return traceId;
        }
        
        traceId = extractFromMDC();
        if (traceId != null && !traceId.isEmpty()) {
            return traceId;
        }
        
        return generate();
    }
    
    private String extractFromMDC() {
        try {
            Class<?> mdcClass = Class.forName("org.slf4j.MDC");
            String traceId = (String) mdcClass.getMethod("get", String.class).invoke(null, "traceId");
            if (traceId != null && !traceId.isEmpty()) {
                return traceId;
            }
            
            traceId = (String) mdcClass.getMethod("get", String.class).invoke(null, "X-B3-TraceId");
            if (traceId != null && !traceId.isEmpty()) {
                return traceId;
            }
        } catch (Exception e) {
        }
        return null;
    }
    
    private int getNextSequence() {
        try {
            return sequenceProvider.getNextSequence();
        } catch (Exception e) {
            AgentLogger.error("Failed to get sequence from provider, using local sequence: " + e.getMessage());
            LocalSequenceProvider localProvider = new LocalSequenceProvider();
            return localProvider.getNextSequence();
        }
    }
    
    private String generateIpHex() {
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            byte[] ipBytes = localHost.getAddress();
            
            StringBuilder sb = new StringBuilder(8);
            for (byte b : ipBytes) {
                sb.append(String.format("%02x", b & 0xFF));
            }
            return sb.toString();
        } catch (Exception e) {
            AgentLogger.warn("Failed to get IP address, using default: " + e.getMessage());
            return "00000000";
        }
    }
    
    private String generateProcessId() {
        try {
            String runtimeName = ManagementFactory.getRuntimeMXBean().getName();
            String pid = runtimeName.split("@")[0];
            return String.format("%05d", Integer.parseInt(pid) % 100000);
        } catch (Exception e) {
            AgentLogger.warn("Failed to get process ID, using default: " + e.getMessage());
            return "00001";
        }
    }
    
    public static String parseIpFromTraceId(String traceId) {
        if (traceId == null || traceId.length() < 8) {
            return null;
        }
        
        try {
            String ipHex = traceId.substring(0, 8);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i += 2) {
                if (i > 0) {
                    sb.append(".");
                }
                String hex = ipHex.substring(i, i + 2);
                sb.append(Integer.parseInt(hex, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
    
    public String getIpHex() {
        return ipHex;
    }
    
    public String getProcessId() {
        return processId;
    }
}
