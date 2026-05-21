package com.logagent.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class FileMonitorConfig {
    @JsonProperty("serviceName")
    private String serviceName;
    
    @JsonProperty("filePath")
    private String filePath;
    
    @JsonProperty("enabled")
    private boolean enabled;

    public FileMonitorConfig() {
        this.enabled = true;
    }

    public FileMonitorConfig(String serviceName, String filePath) {
        this.serviceName = serviceName;
        this.filePath = filePath;
        this.enabled = true;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public String toString() {
        return "FileMonitorConfig{serviceName='" + serviceName + "', filePath='" + filePath + "', enabled=" + enabled + "}";
    }
}
