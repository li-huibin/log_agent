package com.logagent.trace;

import org.junit.Test;
import static org.junit.Assert.*;

public class TraceIdGeneratorTest {
    
    @Test
    public void testTraceIdFormat() {
        TraceIdGenerator generator = TraceIdGenerator.getInstance();
        String traceId = generator.generate();
        
        System.out.println("Generated TraceId: " + traceId);
        System.out.println("Length: " + traceId.length());
        System.out.println("IP Hex: " + traceId.substring(0, 8));
        System.out.println("Timestamp: " + traceId.substring(8, 21));
        System.out.println("Sequence: " + traceId.substring(21, 25));
        System.out.println("Process ID: " + traceId.substring(25, 30));
        
        assertNotNull("TraceId should not be null", traceId);
        assertEquals("TraceId length should be 30", 30, traceId.length());
        
        String ipHex = traceId.substring(0, 8);
        assertTrue("IP hex should be 8 characters", ipHex.length() == 8);
        for (char c : ipHex.toCharArray()) {
            assertTrue("IP hex should only contain hex characters", 
                (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'));
        }
        
        String timestamp = traceId.substring(8, 21);
        assertEquals("Timestamp should be 13 characters", 13, timestamp.length());
        long ts = Long.parseLong(timestamp);
        assertTrue("Timestamp should be reasonable", ts > 1000000000000L);
        
        String sequence = traceId.substring(21, 25);
        assertEquals("Sequence should be 4 characters", 4, sequence.length());
        int seq = Integer.parseInt(sequence);
        assertTrue("Sequence should be between 1000 and 9000", seq >= 1000 && seq <= 9000);
        
        String processId = traceId.substring(25, 30);
        assertEquals("Process ID should be 5 characters", 5, processId.length());
        int pid = Integer.parseInt(processId);
        assertTrue("Process ID should be positive", pid >= 0);
    }
    
    @Test
    public void testParseIpFromTraceId() {
        TraceIdGenerator generator = TraceIdGenerator.getInstance();
        String traceId = generator.generate();
        
        String ip = TraceIdGenerator.parseIpFromTraceId(traceId);
        System.out.println("Parsed IP: " + ip);
        
        assertNotNull("Parsed IP should not be null", ip);
        assertTrue("IP should contain dots", ip.contains("."));
        String[] parts = ip.split("\\.");
        assertEquals("IP should have 4 parts", 4, parts.length);
        
        for (String part : parts) {
            int value = Integer.parseInt(part);
            assertTrue("IP part should be between 0 and 255", value >= 0 && value <= 255);
        }
    }
    
    @Test
    public void testMultipleTraceIds() {
        TraceIdGenerator generator = TraceIdGenerator.getInstance();
        
        for (int i = 0; i < 10; i++) {
            String traceId = generator.generate();
            System.out.println("TraceId " + (i + 1) + ": " + traceId);
            
            assertEquals("All TraceIds should have length 30", 30, traceId.length());
            
            int seq = Integer.parseInt(traceId.substring(21, 25));
            assertTrue("All sequences should be between 1000 and 9000", seq >= 1000 && seq <= 9000);
        }
    }
    
    @Test
    public void testKnownIpConversion() {
        String testTraceId = "0ad1348f1403169275002100356696";
        
        String ip = TraceIdGenerator.parseIpFromTraceId(testTraceId);
        System.out.println("Test IP from 0ad1348f: " + ip);
        
        assertEquals("IP should be 10.209.52.143", "10.209.52.143", ip);
    }
}
