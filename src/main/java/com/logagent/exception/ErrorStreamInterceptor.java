package com.logagent.exception;

import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.LogEvent;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ErrorStreamInterceptor extends PrintStream {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
            .withZone(ZoneId.systemDefault());
    
    private static final Pattern EXCEPTION_PATTERN = Pattern.compile(
        "^([a-zA-Z_$][a-zA-Z0-9_$]*(?:\\.[a-zA-Z_$][a-zA-Z0-9_$]*)*Exception|Error): (.*)$"
    );
    
    private static final Pattern STACK_TRACE_PATTERN = Pattern.compile(
        "^\\s+at\\s+([a-zA-Z_$][a-zA-Z0-9_$]*(?:\\.[a-zA-Z_$][a-zA-Z0-9_$]*)*)\\.([a-zA-Z_$][a-zA-Z0-9_$]*)\\(([^:]+):([0-9]+)\\)$"
    );
    
    private final PrintStream originalStream;
    private final LogQueue logQueue;
    private final String serviceName;
    private final String hostIp;
    private final StringBuilder buffer = new StringBuilder();
    private final AtomicBoolean intercepting = new AtomicBoolean(true);
    
    private String currentException;
    private String currentMessage;
    private StringBuilder currentStackTrace;
    
    public ErrorStreamInterceptor(PrintStream original, LogQueue logQueue, String serviceName, String hostIp) {
        super(original);
        this.originalStream = original;
        this.logQueue = logQueue;
        this.serviceName = serviceName;
        this.hostIp = hostIp;
    }
    
    @Override
    public void println(String x) {
        originalStream.println(x);
        if (intercepting.get()) {
            processLine(x);
        }
    }
    
    @Override
    public void println(Object x) {
        originalStream.println(x);
        if (intercepting.get() && x != null) {
            processLine(x.toString());
        }
    }
    
    @Override
    public void print(String s) {
        originalStream.print(s);
    }
    
    @Override
    public void write(byte[] buf, int off, int len) {
        originalStream.write(buf, off, len);
    }
    
    @Override
    public void write(int b) {
        originalStream.write(b);
    }
    
    @Override
    public void flush() {
        originalStream.flush();
    }
    
    @Override
    public void close() {
        originalStream.close();
    }
    
    private void processLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            if (currentException != null) {
                sendException();
            }
            return;
        }
        
        try {
            Matcher exceptionMatcher = EXCEPTION_PATTERN.matcher(line);
            if (exceptionMatcher.matches()) {
                if (currentException != null) {
                    sendException();
                }
                
                currentException = exceptionMatcher.group(1);
                currentMessage = exceptionMatcher.group(2);
                currentStackTrace = new StringBuilder();
                return;
            }
            
            Matcher stackMatcher = STACK_TRACE_PATTERN.matcher(line);
            if (stackMatcher.matches() && currentException != null) {
                currentStackTrace.append(line).append("\n");
                return;
            }
            
            if (line.startsWith("\t") && currentException != null) {
                currentStackTrace.append(line).append("\n");
                return;
            }
            
            if (currentException != null) {
                sendException();
            }
            
        } catch (Exception e) {
            AgentLogger.error("Error processing exception line", e);
        }
    }
    
    private void sendException() {
        if (currentException == null) {
            return;
        }
        
        try {
            LogEvent.Builder builder = LogEvent.builder();
            
            builder.traceId(com.logagent.trace.TraceIdGenerator.getInstance().generate());
            builder.service(serviceName);
            builder.timestamp(FORMATTER.format(Instant.now()));
            builder.severity("ERROR");
            builder.ip(hostIp);
            
            String fullMessage = currentException + ": " + currentMessage;
            if (currentStackTrace != null && currentStackTrace.length() > 0) {
                fullMessage += "\n" + currentStackTrace.toString();
            }
            
            builder.message(fullMessage);
            builder.threadName(Thread.currentThread().getName());
            
            LogEvent event = builder.build();
            logQueue.offer(event);
            
        } catch (Exception e) {
            AgentLogger.error("Failed to send exception event", e);
        } finally {
            currentException = null;
            currentMessage = null;
            currentStackTrace = null;
        }
    }
    
    public void enableInterception() {
        intercepting.set(true);
    }
    
    public void disableInterception() {
        intercepting.set(false);
    }
    
    public PrintStream getOriginalStream() {
        return originalStream;
    }
}
