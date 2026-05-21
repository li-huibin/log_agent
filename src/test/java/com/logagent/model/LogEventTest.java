package com.logagent.model;

import com.logagent.infrastructure.JsonSerializer;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class LogEventTest {

    @Test
    public void testBuildBasicEvent() {
        LogEvent event = LogEvent.builder()
                .severity("INFO")
                .message("Test message")
                .timestamp("2024-01-01 12:00:00.000")
                .service("test-service")
                .host("localhost")
                .build();

        assertNotNull(event);
        assertEquals("INFO", event.getSeverity());
        assertEquals("Test message", event.getMessage());
        assertEquals("2024-01-01 12:00:00.000", event.getTimestamp());
        assertEquals("test-service", event.getService());
        assertEquals("localhost", event.getHost());
    }

    @Test
    public void testBuildEventWithTraceId() {
        LogEvent event = LogEvent.builder()
                .traceId("abc-123-def")
                .severity("DEBUG")
                .message("Processing")
                .build();

        assertEquals("abc-123-def", event.getTraceId());
        assertEquals("DEBUG", event.getSeverity());
    }

    @Test
    public void testBuildEventWithAllFields() {
        LogEvent event = LogEvent.builder()
                .traceId("trace-123")
                .spanId("span-456")
                .severity("INFO")
                .source("api-gateway")
                .service("user-service")
                .host("localhost")
                .message("User login success")
                .userId("user-001")
                .duration(150L)
                .statusCode(200)
                .method("POST")
                .path("/api/v1/login")
                .userAgent("Mozilla/5.0")
                .ip("192.168.1.1")
                .timestamp("2024-01-01 12:00:00.000")
                .build();

        assertNotNull(event);
        assertEquals("trace-123", event.getTraceId());
        assertEquals("span-456", event.getSpanId());
        assertEquals("INFO", event.getSeverity());
        assertEquals("api-gateway", event.getSource());
        assertEquals("user-service", event.getService());
        assertEquals("localhost", event.getHost());
        assertEquals("User login success", event.getMessage());
        assertEquals("user-001", event.getUserId());
        assertEquals(Long.valueOf(150), event.getDuration());
        assertEquals(Integer.valueOf(200), event.getStatusCode());
        assertEquals("POST", event.getMethod());
        assertEquals("/api/v1/login", event.getPath());
        assertEquals("Mozilla/5.0", event.getUserAgent());
        assertEquals("192.168.1.1", event.getIp());
    }

    @Test
    public void testJsonSerialization() throws Exception {
        LogEvent event = LogEvent.builder()
                .traceId("abc-123")
                .severity("INFO")
                .timestamp("2024-01-01 12:00:00.000")
                .service("test-service")
                .host("localhost")
                .message("Test message")
                .build();

        String json = JsonSerializer.toJson(event);

        assertNotNull(json);
        assertTrue(json.contains("\"traceId\":\"abc-123\""));
        assertTrue(json.contains("\"severity\":\"INFO\""));
        assertTrue(json.contains("\"message\":\"Test message\""));
        assertTrue(json.contains("\"service\":\"test-service\""));
    }

    @Test
    public void testJsonListSerialization() throws Exception {
        List<LogEvent> events = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            events.add(LogEvent.builder()
                    .severity("INFO")
                    .message("Message " + i)
                    .service("test-service")
                    .build());
        }

        LogEventBatch batch = new LogEventBatch(events);
        String json = JsonSerializer.toJson(batch);

        assertNotNull(json);
        assertTrue(json.contains("\"logs\""));
        assertTrue(json.contains("Message 0"));
        assertTrue(json.contains("Message 1"));
        assertTrue(json.contains("Message 2"));
    }
}
