package com.logagent.mock;

import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
public class LogReceiverController {
    private static final Logger logger = LoggerFactory.getLogger(LogReceiverController.class);
    private final List<Map<String, Object>> receivedLogs = new CopyOnWriteArrayList<>();

    @PostMapping("/api/logs")
    public String receiveLogs(@RequestBody Map<String, Object> payload) {
        List<Map<String, Object>> logs = (List<Map<String, Object>>) payload.get("logs");
        if (logs != null) {
            receivedLogs.addAll(logs);
            logger.info("Received {} logs, total: {}", logs.size(), receivedLogs.size());
            
            for (Map<String, Object> log : logs) {
                logger.info("  - TraceId: {}, Severity: {}, Message: {}", 
                    log.get("traceId"), log.get("severity"), log.get("message"));
            }
        }
        return "OK";
    }

    @GetMapping("/api/logs/count")
    public int getLogCount() {
        return receivedLogs.size();
    }

    @GetMapping("/api/logs/all")
    public List<Map<String, Object>> getAllLogs() {
        return receivedLogs;
    }

    @DeleteMapping("/api/logs")
    public String clearLogs() {
        int count = receivedLogs.size();
        receivedLogs.clear();
        return "Cleared " + count + " logs";
    }
}
