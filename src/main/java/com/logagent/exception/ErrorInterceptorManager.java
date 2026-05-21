package com.logagent.exception;

import com.logagent.collector.LogQueue;
import com.logagent.infrastructure.AgentLogger;

import java.io.PrintStream;
import java.util.concurrent.atomic.AtomicBoolean;

public class ErrorInterceptorManager {
    private static ErrorStreamInterceptor errInterceptor;
    private static ErrorStreamInterceptor outInterceptor;
    private static final AtomicBoolean initialized = new AtomicBoolean(false);
    
    public static void initialize(LogQueue logQueue, String serviceName, String hostIp) {
        if (initialized.compareAndSet(false, true)) {
            try {
                installErrorInterceptor(logQueue, serviceName, hostIp);
                installOutputInterceptor(logQueue, serviceName, hostIp);
                AgentLogger.info("ErrorInterceptorManager initialized");
            } catch (Exception e) {
                AgentLogger.error("Failed to initialize ErrorInterceptorManager", e);
            }
        }
    }
    
    private static void installErrorInterceptor(LogQueue logQueue, String serviceName, String hostIp) {
        PrintStream originalErr = System.err;
        errInterceptor = new ErrorStreamInterceptor(originalErr, logQueue, serviceName, hostIp);
        System.setErr(errInterceptor);
        AgentLogger.info("System.err intercepted for error collection");
    }
    
    private static void installOutputInterceptor(LogQueue logQueue, String serviceName, String hostIp) {
        PrintStream originalOut = System.out;
        outInterceptor = new ErrorStreamInterceptor(originalOut, logQueue, serviceName, hostIp);
        System.setOut(outInterceptor);
        AgentLogger.info("System.out intercepted for error collection");
    }
    
    public static void shutdown() {
        if (initialized.get()) {
            try {
                if (errInterceptor != null) {
                    System.setErr(errInterceptor.getOriginalStream());
                    errInterceptor = null;
                }
                
                if (outInterceptor != null) {
                    System.setOut(outInterceptor.getOriginalStream());
                    outInterceptor = null;
                }
                
                initialized.set(false);
                AgentLogger.info("ErrorInterceptorManager shutdown complete");
            } catch (Exception e) {
                AgentLogger.error("Failed to shutdown ErrorInterceptorManager", e);
            }
        }
    }
    
    public static void enableInterception() {
        if (errInterceptor != null) {
            errInterceptor.enableInterception();
        }
        if (outInterceptor != null) {
            outInterceptor.enableInterception();
        }
    }
    
    public static void disableInterception() {
        if (errInterceptor != null) {
            errInterceptor.disableInterception();
        }
        if (outInterceptor != null) {
            outInterceptor.disableInterception();
        }
    }
}
