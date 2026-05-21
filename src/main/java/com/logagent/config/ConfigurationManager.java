package com.logagent.config;

import com.logagent.infrastructure.AgentLogger;

public class ConfigurationManager {
    private final AgentConfig config;

    public ConfigurationManager(String agentArgs) {
        AgentConfig defaultConfig = AgentConfig.defaultConfig();
        AgentConfig.Builder builder = AgentConfig.builder()
                .enabled(defaultConfig.isEnabled())
                .serverUrl(defaultConfig.getServerUrl())
                .batchSize(defaultConfig.getBatchSize())
                .flushInterval(defaultConfig.getFlushInterval())
                .queueCapacity(defaultConfig.getQueueCapacity())
                .maxRetries(defaultConfig.getMaxRetries())
                .retryInterval(defaultConfig.getRetryInterval())
                .connectTimeout(defaultConfig.getConnectTimeout())
                .readTimeout(defaultConfig.getReadTimeout())
                .appName(defaultConfig.getAppName());

        if (agentArgs != null && !agentArgs.trim().isEmpty()) {
            try {
                parseArguments(agentArgs, builder);
            } catch (Exception e) {
                AgentLogger.warn("Failed to parse agent arguments, using default config: " + e.getMessage());
            }
        }

        try {
            this.config = builder.build();
        } catch (Exception e) {
            AgentLogger.warn("Invalid configuration, using default: " + e.getMessage());
            throw e;
        }
    }

    private void parseArguments(String args, AgentConfig.Builder builder) {
        String[] pairs = args.split(";");
        for (String pair : pairs) {
            pair = pair.trim();
            if (pair.isEmpty()) {
                continue;
            }

            int eqIndex = pair.indexOf('=');
            if (eqIndex <= 0 || eqIndex == pair.length() - 1) {
                AgentLogger.warn("Invalid config format: " + pair);
                continue;
            }

            String key = pair.substring(0, eqIndex).trim();
            String value = pair.substring(eqIndex + 1).trim();

            try {
                switch (key) {
                    case "enabled":
                        builder.enabled(Boolean.parseBoolean(value));
                        break;
                    case "serverUrl":
                        builder.serverUrl(value);
                        break;
                    case "batchSize":
                        builder.batchSize(Integer.parseInt(value));
                        break;
                    case "flushInterval":
                        builder.flushInterval(Long.parseLong(value));
                        break;
                    case "queueCapacity":
                        builder.queueCapacity(Integer.parseInt(value));
                        break;
                    case "maxRetries":
                        builder.maxRetries(Integer.parseInt(value));
                        break;
                    case "retryInterval":
                        builder.retryInterval(Long.parseLong(value));
                        break;
                    case "connectTimeout":
                        builder.connectTimeout(Integer.parseInt(value));
                        break;
                    case "readTimeout":
                        builder.readTimeout(Integer.parseInt(value));
                        break;
                    case "appName":
                        builder.appName(value);
                        break;
                    default:
                        AgentLogger.warn("Unknown config key: " + key);
                }
            } catch (NumberFormatException e) {
                AgentLogger.warn("Invalid value for " + key + ": " + value);
            }
        }
    }

    public AgentConfig getConfig() {
        return config;
    }
}
