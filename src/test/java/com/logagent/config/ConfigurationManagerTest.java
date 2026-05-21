package com.logagent.config;

import org.junit.Test;
import static org.junit.Assert.*;

public class ConfigurationManagerTest {

    @Test
    public void testDefaultConfig() {
        ConfigurationManager manager = new ConfigurationManager(null);
        AgentConfig config = manager.getConfig();

        assertTrue(config.isEnabled());
        assertEquals("http://127.0.0.1:8324/api/logs/batch", config.getServerUrl());
        assertEquals(20, config.getBatchSize());
        assertEquals(5000L, config.getFlushInterval());
        assertEquals(10000, config.getQueueCapacity());
        assertEquals(3, config.getMaxRetries());
        assertEquals(1000L, config.getRetryInterval());
        assertEquals(5000, config.getConnectTimeout());
        assertEquals(10000, config.getReadTimeout());
        assertEquals("unknown", config.getAppName());
    }

    @Test
    public void testParseCustomConfig() {
        String args = "enabled=true;serverUrl=http://localhost:9000/api/logs;batchSize=50;appName=myapp";
        ConfigurationManager manager = new ConfigurationManager(args);
        AgentConfig config = manager.getConfig();

        assertTrue(config.isEnabled());
        assertEquals("http://localhost:9000/api/logs", config.getServerUrl());
        assertEquals(50, config.getBatchSize());
        assertEquals("myapp", config.getAppName());
    }

    @Test
    public void testParsePartialConfig() {
        String args = "batchSize=200;maxRetries=5";
        ConfigurationManager manager = new ConfigurationManager(args);
        AgentConfig config = manager.getConfig();

        assertEquals(200, config.getBatchSize());
        assertEquals(5, config.getMaxRetries());
        assertEquals("http://127.0.0.1:8324/api/logs/batch", config.getServerUrl());
    }

    @Test
    public void testInvalidConfig() {
        String args = "batchSize=invalid";
        ConfigurationManager manager = new ConfigurationManager(args);
        AgentConfig config = manager.getConfig();

        assertEquals(20, config.getBatchSize());
    }
}
