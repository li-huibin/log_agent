package com.logagent.sender;

import com.logagent.config.AgentConfig;
import com.logagent.infrastructure.AgentLogger;
import com.logagent.infrastructure.JsonSerializer;
import com.logagent.model.LogEvent;
import com.logagent.model.LogEventBatch;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class HttpSender {
    private final AgentConfig config;

    public HttpSender(AgentConfig config) {
        this.config = config;
    }

    public SendResult send(List<LogEvent> events) {
        if (events == null || events.isEmpty()) {
            return SendResult.success();
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(config.getServerUrl());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setConnectTimeout(config.getConnectTimeout());
            connection.setReadTimeout(config.getReadTimeout());
            connection.setDoOutput(true);

            for (Map.Entry<String, String> header : config.getExtraHeaders().entrySet()) {
                connection.setRequestProperty(header.getKey(), header.getValue());
            }

            LogEventBatch batch = new LogEventBatch(events);
            String jsonBody = JsonSerializer.toJson(batch);
            byte[] bodyBytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(bodyBytes);
                os.flush();
            }

            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return SendResult.success();
            } else {
                String errorMsg = "HTTP " + responseCode;
                boolean shouldRetry = responseCode >= 500;
                return SendResult.failure(errorMsg, shouldRetry);
            }

        } catch (Exception e) {
            AgentLogger.error("Failed to send logs to " + config.getServerUrl(), e);
            return SendResult.failure(e.getMessage(), true);
        } finally {
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Exception e) {
                }
            }
        }
    }

    public static class SendResult {
        private final boolean success;
        private final String errorMessage;
        private final boolean shouldRetry;

        private SendResult(boolean success, String errorMessage, boolean shouldRetry) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.shouldRetry = shouldRetry;
        }

        public static SendResult success() {
            return new SendResult(true, null, false);
        }

        public static SendResult failure(String errorMessage, boolean shouldRetry) {
            return new SendResult(false, errorMessage, shouldRetry);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public boolean shouldRetry() {
            return shouldRetry;
        }
    }
}
