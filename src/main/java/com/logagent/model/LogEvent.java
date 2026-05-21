package com.logagent.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class LogEvent {
    @JsonProperty("traceId")
    private String traceId;

    @JsonProperty("spanId")
    private String spanId;

    @JsonProperty("severity")
    private String severity;

    @JsonProperty("source")
    private String source;

    @JsonProperty("service")
    private String service;

    @JsonProperty("host")
    private String host;

    @JsonProperty("message")
    private String message;

    @JsonProperty("userId")
    private String userId;

    @JsonProperty("duration")
    private Long duration;

    @JsonProperty("statusCode")
    private Integer statusCode;

    @JsonProperty("method")
    private String method;

    @JsonProperty("path")
    private String path;

    @JsonProperty("userAgent")
    private String userAgent;

    @JsonProperty("ip")
    private String ip;

    @JsonProperty("timestamp")
    private String timestamp;

    @JsonProperty("className")
    private String className;

    @JsonProperty("threadName")
    private String threadName;

    public LogEvent() {
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getSpanId() {
        return spanId;
    }

    public void setSpanId(String spanId) {
        this.spanId = spanId;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Long getDuration() {
        return duration;
    }

    public void setDuration(Long duration) {
        this.duration = duration;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getThreadName() {
        return threadName;
    }

    public void setThreadName(String threadName) {
        this.threadName = threadName;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private LogEvent event;

        public Builder() {
            event = new LogEvent();
        }

        public Builder traceId(String traceId) {
            event.traceId = traceId;
            return this;
        }

        public Builder spanId(String spanId) {
            event.spanId = spanId;
            return this;
        }

        public Builder severity(String severity) {
            event.severity = severity;
            return this;
        }

        public Builder source(String source) {
            event.source = source;
            return this;
        }

        public Builder service(String service) {
            event.service = service;
            return this;
        }

        public Builder host(String host) {
            event.host = host;
            return this;
        }

        public Builder message(String message) {
            event.message = message;
            return this;
        }

        public Builder userId(String userId) {
            event.userId = userId;
            return this;
        }

        public Builder duration(Long duration) {
            event.duration = duration;
            return this;
        }

        public Builder statusCode(Integer statusCode) {
            event.statusCode = statusCode;
            return this;
        }

        public Builder method(String method) {
            event.method = method;
            return this;
        }

        public Builder path(String path) {
            event.path = path;
            return this;
        }

        public Builder userAgent(String userAgent) {
            event.userAgent = userAgent;
            return this;
        }

        public Builder ip(String ip) {
            event.ip = ip;
            return this;
        }

        public Builder timestamp(String timestamp) {
            event.timestamp = timestamp;
            return this;
        }

        public Builder className(String className) {
            event.className = className;
            return this;
        }

        public Builder threadName(String threadName) {
            event.threadName = threadName;
            return this;
        }

        public LogEvent build() {
            return event;
        }
    }
}
