package com.logagent.collector;

import java.util.Map;

public class MDCExtractor {
    private static final String DEFAULT_TRACE_ID_KEY = "traceId";
    private static final String ALTERNATIVE_TRACE_ID_KEY = "X-B3-TraceId";

    public static String extractTraceId(Map<String, String> mdc) {
        if (mdc == null || mdc.isEmpty()) {
            return null;
        }

        String traceId = mdc.get(DEFAULT_TRACE_ID_KEY);
        if (traceId != null && !traceId.isEmpty()) {
            return traceId;
        }

        traceId = mdc.get(ALTERNATIVE_TRACE_ID_KEY);
        if (traceId != null && !traceId.isEmpty()) {
            return traceId;
        }

        return null;
    }
}
