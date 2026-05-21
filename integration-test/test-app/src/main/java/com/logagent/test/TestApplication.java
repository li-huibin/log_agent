package com.logagent.test;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SpringBootApplication
@EnableScheduling
public class TestApplication {
    private static final Logger logger = LoggerFactory.getLogger(TestApplication.class);
    private int counter = 0;

    public static void main(String[] args) {
        SpringApplication.run(TestApplication.class, args);
    }

    @Scheduled(fixedRate = 5000)
    public void logPeriodically() {
        counter++;
        logger.info("Periodic log #{} - Test message from scheduled task", counter);
        
        if (counter % 3 == 0) {
            logger.warn("Warning log at count {}", counter);
        }
        
        if (counter % 5 == 0) {
            try {
                throw new RuntimeException("Test exception at count " + counter);
            } catch (Exception e) {
                logger.error("Error occurred", e);
            }
        }
    }
}
