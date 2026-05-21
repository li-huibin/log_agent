package com.logagent.trace;

import com.logagent.infrastructure.AgentLogger;

public class RedisSequenceProvider implements SequenceProvider {
    private static final String REDIS_KEY = "logagent:trace:sequence";
    private static final int SEQUENCE_START = 1000;
    private static final int SEQUENCE_END = 9000;
    
    private final Object redisTemplate;
    private volatile boolean available = false;
    
    public RedisSequenceProvider(Object redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.available = checkRedisConnection();
        
        if (available) {
            AgentLogger.info("RedisSequenceProvider initialized successfully");
        } else {
            AgentLogger.warn("RedisSequenceProvider initialization failed, will use local sequence");
        }
    }
    
    @Override
    public int getNextSequence() throws Exception {
        if (!available || redisTemplate == null) {
            throw new Exception("Redis is not available");
        }
        
        try {
            Long value = executeRedisCommand();
            
            if (value == null) {
                value = (long) SEQUENCE_START;
            }
            
            int sequence = SEQUENCE_START + (int) ((value - SEQUENCE_START) % (SEQUENCE_END - SEQUENCE_START + 1));
            
            return sequence;
        } catch (Exception e) {
            AgentLogger.error("Failed to get sequence from Redis: " + e.getMessage());
            throw e;
        }
    }
    
    private Long executeRedisCommand() {
        try {
            Class<?> redisTemplateClass = redisTemplate.getClass();
            java.lang.reflect.Method method = redisTemplateClass.getMethod("opsForValue");
            Object valueOps = method.invoke(redisTemplate);
            
            Class<?> valueOpsClass = valueOps.getClass();
            java.lang.reflect.Method incrementMethod = valueOpsClass.getMethod("increment", String.class, long.class);
            Long result = (Long) incrementMethod.invoke(valueOps, REDIS_KEY, 1L);
            
            return result;
        } catch (Exception e) {
            AgentLogger.error("Failed to execute Redis command: " + e.getMessage());
            return null;
        }
    }
    
    private boolean checkRedisConnection() {
        if (redisTemplate == null) {
            return false;
        }
        
        try {
            Class<?> redisTemplateClass = redisTemplate.getClass();
            java.lang.reflect.Method hasKeyMethod = redisTemplateClass.getMethod("hasKey", Object.class);
            Boolean result = (Boolean) hasKeyMethod.invoke(redisTemplate, REDIS_KEY + ":test");
            return result != null;
        } catch (Exception e) {
            AgentLogger.warn("Redis connection check failed: " + e.getMessage());
            return false;
        }
    }
    
    @Override
    public boolean isAvailable() {
        return available;
    }
    
    public void setAvailable(boolean available) {
        this.available = available;
    }
}
