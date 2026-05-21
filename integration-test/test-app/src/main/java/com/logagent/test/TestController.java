package com.logagent.test;

import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

@RestController
@RequestMapping("/api")
public class TestController {
    private static final Logger logger = LoggerFactory.getLogger(TestController.class);

    @GetMapping("/test")
    public String test(@RequestParam(required = false) String name) {
        MDC.put("userId", "test-user-001");
        MDC.put("operation", "test-api");
        
        logger.info("Processing test request with name: {}", name);
        
        String result = "Hello, " + (name != null ? name : "World");
        
        logger.debug("Result: {}", result);
        
        MDC.clear();
        return result;
    }

    @PostMapping("/error")
    public String triggerError() {
        logger.info("About to trigger an error");
        
        try {
            throw new RuntimeException("Intentional error for testing");
        } catch (Exception e) {
            logger.error("Caught exception in error endpoint", e);
            return "Error logged";
        }
    }

    @GetMapping("/trace")
    public String testTrace(@RequestHeader(value = "X-Trace-Id", required = false) String traceId) {
        if (traceId != null) {
            MDC.put("traceId", traceId);
        }
        
        logger.info("Processing trace test with traceId: {}", traceId);
        
        simulateInternalCall();
        
        MDC.remove("traceId");
        return "Trace test completed";
    }

    private void simulateInternalCall() {
        logger.info("Internal service call simulation");
    }
}
