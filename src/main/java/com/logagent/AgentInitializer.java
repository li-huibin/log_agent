package com.logagent;

import com.logagent.collector.LogEventBuilder;
import com.logagent.collector.LogQueue;
import com.logagent.config.AgentConfig;
import com.logagent.config.ConfigurationManager;
import com.logagent.config.FileMonitorConfigLoader;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.model.FileMonitorConfig;
import com.logagent.exception.ErrorInterceptorManager;
import com.logagent.trace.TraceIdGenerator;
import com.logagent.trace.SequenceProvider;
import com.logagent.trace.RedisSequenceProvider;
import com.logagent.trace.LocalSequenceProvider;
import com.logagent.monitor.LogFileMonitorManager;
import com.logagent.sender.BatchSender;
import com.logagent.transformer.LogbackInterceptor;
import com.logagent.transformer.Log4j2Interceptor;
import com.logagent.transformer.TransformerRegistry;
import com.logagent.transformer.ServletInterceptor;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.InvocationTargetException;
import java.util.List;

public class AgentInitializer {
    private static LogQueue logQueue;
    private static BatchSender batchSender;
    private static LogFileMonitorManager fileMonitorManager;

    public static void premain(String agentArgs, Instrumentation instrumentation) {
        try {
            AgentLogger.info("LogAgent starting...");
            AgentLogger.info("Agent arguments: " + (agentArgs != null ? agentArgs : "none"));

            ConfigurationManager configManager = new ConfigurationManager(agentArgs);
            AgentConfig config = configManager.getConfig();

            if (!config.isEnabled()) {
                AgentLogger.info("LogAgent is disabled by configuration");
                return;
            }

            logQueue = new LogQueue(config.getQueueCapacity());
            AgentLogger.info("Log queue initialized with capacity: " + config.getQueueCapacity());

            initializeTraceIdGenerator();
            AgentLogger.info("TraceId generator initialized");

            LogEventBuilder eventBuilder = new LogEventBuilder(config.getAppName());

            batchSender = new BatchSender(logQueue, config);
            batchSender.start();
            AgentLogger.info("Batch sender started");

            LogbackInterceptor.initialize(logQueue, eventBuilder);
            Log4j2Interceptor.initialize(logQueue, eventBuilder);
            AgentLogger.info("Log interceptors initialized (Logback, Log4j2)");

            TransformerRegistry transformerRegistry = new TransformerRegistry(config);
            transformerRegistry.register(instrumentation);
            AgentLogger.info("Bytecode transformers registered - logs will be automatically captured from logging frameworks");
            
            try {
                ServletInterceptor.install(instrumentation);
            } catch (Exception e) {
                AgentLogger.warn("Failed to install servlet interceptor: " + e.getMessage());
            }

            ErrorInterceptorManager.initialize(logQueue, config.getAppName(), eventBuilder.getHostIp());
            AgentLogger.info("Error interceptor initialized");

            initializeFileMonitoring(logQueue, eventBuilder);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                AgentLogger.info("LogAgent shutting down...");
                
                ErrorInterceptorManager.shutdown();
                
                if (fileMonitorManager != null) {
                    fileMonitorManager.shutdown();
                }
                
                if (batchSender != null) {
                    batchSender.stop();
                }
                if (logQueue != null) {
                    logQueue.shutdown();
                }
                AgentLogger.info("LogAgent shutdown complete");
            }, "LogAgent-ShutdownHook"));

            AgentLogger.info("LogAgent started successfully");

        } catch (Exception e) {
            AgentLogger.error("Failed to initialize LogAgent", e);
        }
    }
    
    private static void initializeFileMonitoring(LogQueue logQueue, LogEventBuilder eventBuilder) {
        try {
            List<FileMonitorConfig> configs = FileMonitorConfigLoader.loadFromSystemProperty();
            
            if (!configs.isEmpty()) {
                fileMonitorManager = new LogFileMonitorManager(logQueue, eventBuilder);
                fileMonitorManager.initialize(configs);
            } else {
                AgentLogger.info("No file monitoring configured");
            }
        } catch (Exception e) {
            AgentLogger.error("Failed to initialize file monitoring", e);
        }
    }
    
    private static void initializeTraceIdGenerator() {
        try {
            Object redisTemplate = lookupRedisTemplate();
            
            if (redisTemplate != null) {
                SequenceProvider redisProvider = new RedisSequenceProvider(redisTemplate);
                if (redisProvider.isAvailable()) {
                    TraceIdGenerator.initialize(redisProvider);
                    AgentLogger.info("Using Redis sequence provider for TraceId generation");
                    return;
                }
            }
        } catch (Exception e) {
            AgentLogger.warn("Failed to initialize Redis sequence provider: " + e.getMessage());
        }
        
        SequenceProvider localProvider = new LocalSequenceProvider();
        TraceIdGenerator.initialize(localProvider);
        AgentLogger.info("Using local sequence provider for TraceId generation");
    }
    
    private static Object lookupRedisTemplate() {
        try {
            Class<?> springContextClass = Class.forName("org.springframework.context.ApplicationContext");
            AgentLogger.info("Spring context detected, attempting to lookup RedisTemplate");
            Object redisTemplate = springContextClass.getMethod("getBean", String.class).invoke(springContextClass, "redisTemplate");
            
            return redisTemplate;
        } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException
                    | NoSuchMethodException | SecurityException | ClassNotFoundException e) {
            AgentLogger.info("Spring context not detected, using local sequence provider");
            return null;
        }
    }
}
