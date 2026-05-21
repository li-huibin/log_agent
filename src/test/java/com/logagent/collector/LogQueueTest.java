package com.logagent.collector;

import com.logagent.model.LogEvent;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class LogQueueTest {
    private LogQueue queue;

    @Before
    public void setUp() {
        queue = new LogQueue(1024);
    }

    @After
    public void tearDown() {
        if (queue != null) {
            queue.shutdown();
        }
    }

    @Test
    public void testOfferAndGet() {
        LogEvent event = LogEvent.builder()
                .severity("INFO")
                .message("Test message")
                .build();

        assertTrue(queue.offer(event));

        java.util.List<LogEvent> events = queue.drain(10);
        assertEquals(1, events.size());
        assertEquals("INFO", events.get(0).getSeverity());
        assertEquals("Test message", events.get(0).getMessage());
    }

    @Test
    public void testOfferMultiple() {
        for (int i = 0; i < 10; i++) {
            LogEvent event = LogEvent.builder()
                    .severity("INFO")
                    .message("Message " + i)
                    .build();
            assertTrue(queue.offer(event));
        }

        java.util.List<LogEvent> events = queue.drain(20);
        assertEquals(10, events.size());
        for (int i = 0; i < 10; i++) {
            assertEquals("Message " + i, events.get(i).getMessage());
        }
    }

    @Test
    public void testOfferNull() {
        assertFalse(queue.offer(null));
    }

    @Test
    public void testDrainEmpty() {
        java.util.List<LogEvent> events = queue.drain(10);
        assertNotNull(events);
        assertTrue(events.isEmpty());
    }

    @Test
    public void testDrainWithLimit() {
        for (int i = 0; i < 20; i++) {
            LogEvent event = LogEvent.builder()
                    .severity("INFO")
                    .message("Message " + i)
                    .build();
            queue.offer(event);
        }

        java.util.List<LogEvent> events = queue.drain(5);
        assertEquals(5, events.size());
    }
}
