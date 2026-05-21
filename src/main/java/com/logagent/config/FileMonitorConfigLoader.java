package com.logagent.config;

import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.FileMonitorConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileMonitorConfigLoader {
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    public static List<FileMonitorConfig> loadFromFile(String configFilePath) {
        if (configFilePath == null || configFilePath.trim().isEmpty()) {
            return new ArrayList<>();
        }
        
        File configFile = new File(configFilePath);
        if (!configFile.exists() || !configFile.isFile()) {
            AgentLogger.warn("File monitor config file not found: " + configFilePath);
            return new ArrayList<>();
        }
        
        try {
            List<FileMonitorConfig> configs = objectMapper.readValue(
                configFile,
                new TypeReference<List<FileMonitorConfig>>() {}
            );
            AgentLogger.info("Loaded " + configs.size() + " file monitor configs from: " + configFilePath);
            return configs;
        } catch (Exception e) {
            AgentLogger.error("Failed to load file monitor config: " + configFilePath, e);
            return new ArrayList<>();
        }
    }
    
    public static List<FileMonitorConfig> loadFromSystemProperty() {
        String configPath = System.getProperty("logagent.monitor.config");
        if (configPath != null && !configPath.trim().isEmpty()) {
            return loadFromFile(configPath);
        }
        
        String configEnv = System.getenv("LOGAGENT_MONITOR_CONFIG");
        if (configEnv != null && !configEnv.trim().isEmpty()) {
            return loadFromFile(configEnv);
        }
        
        return new ArrayList<>();
    }
}
