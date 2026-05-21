package com.logagent.collector;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class Log4j2EventProcessor {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    private static final int MAX_MESSAGE_LENGTH = 10240;
    private static final int MAX_EXCEPTION_LENGTH = 131072;
    
    private final String serviceName;
    private final String hostName;
    private final String hostIp;
    
    public Log4j2EventProcessor(String serviceName, String hostName, String hostIp) {
        this.serviceName = serviceName;
        this.hostName = hostName;
        this.hostIp = hostIp;
    }
    
    public com.logagent.model.LogEvent buildFromLog4j2(org.apache.logging.log4j.core.LogEvent event) {
        com.logagent.model.LogEvent.Builder builder = com.logagent.model.LogEvent.builder();

        String traceId = com.logagent.trace.TraceContext.getTraceId();
        String spanId = com.logagent.trace.TraceContext.getSpanId();
        
        Map<String, String> mdcMap = event.getContextMap();
        
        if (traceId == null) {
            traceId = MDCExtractor.extractTraceId(mdcMap);
        }
        
        if (traceId == null) {
            traceId = com.logagent.trace.TraceIdGenerator.getInstance().generateWithContext();
        }
        
        if (spanId == null && mdcMap != null) {
            spanId = mdcMap.get("spanId");
        }
        
        if (spanId == null) {
            spanId = com.logagent.trace.SpanIdGenerator.generateRoot();
        }
        
        builder.traceId(traceId);
        builder.spanId(spanId);

        builder.severity(event.getLevel().toString());

        String timestamp = FORMATTER.format(Instant.ofEpochMilli(event.getTimeMillis()));
        builder.timestamp(timestamp);

        builder.service(serviceName);
        builder.host(hostName);

        builder.threadName(event.getThreadName());
        
        String loggerName = event.getLoggerName();
        if (loggerName != null && !loggerName.isEmpty()) {
            builder.className(loggerName);
        }

        String message = event.getMessage() != null ? event.getMessage().getFormattedMessage() : "";
        if (message != null && message.length() > MAX_MESSAGE_LENGTH) {
            message = message.substring(0, MAX_MESSAGE_LENGTH) + "...[TRUNCATED]";
        }
        builder.message(message);

        if (mdcMap != null) {
            builder.userId(mdcMap.get("userId"));
            
            String durationStr = mdcMap.get("duration");
            if (durationStr != null) {
                try {
                    builder.duration(Long.parseLong(durationStr));
                } catch (NumberFormatException e) {
                }
            }

            String statusCodeStr = mdcMap.get("statusCode");
            if (statusCodeStr != null) {
                try {
                    builder.statusCode(Integer.parseInt(statusCodeStr));
                } catch (NumberFormatException e) {
                }
            }

            builder.method(mdcMap.get("method"));
            builder.path(mdcMap.get("path"));
            builder.userAgent(mdcMap.get("userAgent"));
            
            String clientIp = mdcMap.get("ip");
            builder.ip(clientIp != null ? clientIp : hostIp);
        } else {
            builder.ip(hostIp);
        }

        Throwable throwable = event.getThrown();
        if (throwable != null) {
            String exception = formatException(throwable);
            if (exception.length() > MAX_EXCEPTION_LENGTH) {
                exception = exception.substring(0, MAX_EXCEPTION_LENGTH) + "...[TRUNCATED]";
            }
            builder.message(message + "\n" + exception);
        }

        return builder.build();
    }
    
    private String generateDefaultTraceId() {
        return com.logagent.trace.TraceIdGenerator.getInstance().generate();
    }
    
    private String formatException(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return sw.toString();
    }
}
