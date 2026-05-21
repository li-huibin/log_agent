package com.logagent.collector;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxy;
import com.logagent.model.LogEvent;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetAddress;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class LogEventBuilder {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    private static final int MAX_MESSAGE_LENGTH = 10240;
    private static final int MAX_EXCEPTION_LENGTH = 131072;

    private String serviceName;
    private String hostName;
    private String hostIp;
    private Log4j2EventProcessor log4j2Processor;

    public LogEventBuilder(String serviceName) {
        this.serviceName = serviceName;
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            this.hostName = localHost.getHostName();
            this.hostIp = localHost.getHostAddress();
        } catch (Exception e) {
            this.hostName = "unknown";
            this.hostIp = "unknown";
        }
    }

    public LogEvent buildFromLogback(Object event) {
        ILoggingEvent logbackEvent = (ILoggingEvent) event;
        LogEvent.Builder builder = LogEvent.builder();

        String traceId = com.logagent.trace.TraceContext.getTraceId();
        String spanId = com.logagent.trace.TraceContext.getSpanId();
        
        Map<String, String> mdcMap = logbackEvent.getMDCPropertyMap();
        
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

        builder.severity(logbackEvent.getLevel().toString());

        String timestamp = FORMATTER.format(Instant.ofEpochMilli(logbackEvent.getTimeStamp()));
        builder.timestamp(timestamp);

        builder.service(serviceName);
        builder.host(hostName);

        builder.threadName(logbackEvent.getThreadName());
        
        String loggerName = logbackEvent.getLoggerName();
        if (loggerName != null && !loggerName.isEmpty()) {
            builder.className(loggerName);
        }

        String message = logbackEvent.getFormattedMessage();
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

        ThrowableProxy throwableProxy = (ThrowableProxy) logbackEvent.getThrowableProxy();
        if (throwableProxy != null) {
            Throwable throwable = throwableProxy.getThrowable();
            if (throwable != null) {
                String exception = formatException(throwable);
                if (exception.length() > MAX_EXCEPTION_LENGTH) {
                    exception = exception.substring(0, MAX_EXCEPTION_LENGTH) + "...[TRUNCATED]";
                }
                builder.message(message + "\n" + exception);
            }
        }

        return builder.build();
    }
    
    public LogEvent buildFromLog4j2(Object event) {
        if (log4j2Processor == null) {
            log4j2Processor = new Log4j2EventProcessor(serviceName, hostName, hostIp);
        }
        return log4j2Processor.buildFromLog4j2((org.apache.logging.log4j.core.LogEvent) event);
    }
    
    public String getServiceName() {
        return serviceName;
    }
    
    public String getHostName() {
        return hostName;
    }
    
    public String getHostIp() {
        return hostIp;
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
