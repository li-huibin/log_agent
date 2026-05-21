package com.logagent.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class LogEventBatch {
    @JsonProperty("logs")
    private List<LogEvent> logs;

    public LogEventBatch() {
    }

    public LogEventBatch(List<LogEvent> logs) {
        this.logs = logs;
    }

    public List<LogEvent> getLogs() {
        return logs;
    }

    public void setLogs(List<LogEvent> logs) {
        this.logs = logs;
    }
}
