package com.logagent.collector;

import org.junit.Test;
import static org.junit.Assert.*;

public class LogEventBuilderTest {
    private LogEventBuilder builder;

    @Test
    public void testBuilderCreation() {
        builder = new LogEventBuilder("test-app");
        assertNotNull(builder);
    }
}
