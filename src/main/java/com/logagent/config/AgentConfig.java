package com.logagent.config;

import java.util.HashMap;
import java.util.Map;

public class AgentConfig {
    private boolean enabled;
    private String serverUrl;
    private int batchSize;
    private long flushInterval;
    private int queueCapacity;
    private int maxRetries;
    private long retryInterval;
    private int connectTimeout;
    private int readTimeout;
    private String appName;
    private Map<String, String> extraHeaders;

    private AgentConfig() {
        this.extraHeaders = new HashMap<>();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static AgentConfig defaultConfig() {
        return builder()
                .enabled(true)
                .serverUrl("http://127.0.0.1:8324/api/logs/batch")
                .batchSize(20)
                .flushInterval(5000L)
                .queueCapacity(10000)
                .maxRetries(3)
                .retryInterval(1000L)
                .connectTimeout(5000)
                .readTimeout(10000)
                .appName("unknown")
                .build();
    }

    public void validate() {
        if (serverUrl == null || serverUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("serverUrl cannot be null or empty");
        }
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        if (flushInterval <= 0) {
            throw new IllegalArgumentException("flushInterval must be positive");
        }
        if (queueCapacity <= 0) {
            throw new IllegalArgumentException("queueCapacity must be positive");
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries cannot be negative");
        }
        if (retryInterval <= 0) {
            throw new IllegalArgumentException("retryInterval must be positive");
        }
        if (connectTimeout <= 0) {
            throw new IllegalArgumentException("connectTimeout must be positive");
        }
        if (readTimeout <= 0) {
            throw new IllegalArgumentException("readTimeout must be positive");
        }
    }

    public static class Builder {
        private AgentConfig config;

        public Builder() {
            config = new AgentConfig();
        }

        public Builder enabled(boolean enabled) {
            config.enabled = enabled;
            return this;
        }

        public Builder serverUrl(String serverUrl) {
            config.serverUrl = serverUrl;
            return this;
        }

        public Builder batchSize(int batchSize) {
            config.batchSize = batchSize;
            return this;
        }

        public Builder flushInterval(long flushInterval) {
            config.flushInterval = flushInterval;
            return this;
        }

        public Builder queueCapacity(int queueCapacity) {
            config.queueCapacity = queueCapacity;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            config.maxRetries = maxRetries;
            return this;
        }

        public Builder retryInterval(long retryInterval) {
            config.retryInterval = retryInterval;
            return this;
        }

        public Builder connectTimeout(int connectTimeout) {
            config.connectTimeout = connectTimeout;
            return this;
        }

        public Builder readTimeout(int readTimeout) {
            config.readTimeout = readTimeout;
            return this;
        }

        public Builder appName(String appName) {
            config.appName = appName;
            return this;
        }

        public Builder extraHeaders(Map<String, String> extraHeaders) {
            config.extraHeaders = extraHeaders;
            return this;
        }

        public AgentConfig build() {
            config.validate();
            return config;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public long getFlushInterval() {
        return flushInterval;
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public long getRetryInterval() {
        return retryInterval;
    }

    public int getConnectTimeout() {
        return connectTimeout;
    }

    public int getReadTimeout() {
        return readTimeout;
    }

    public String getAppName() {
        return appName;
    }

    public Map<String, String> getExtraHeaders() {
        return extraHeaders;
    }
}
