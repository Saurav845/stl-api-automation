package com.sportstech.api.tokenvalidation.report;

import java.util.Map;

public record TokenValidationApiEvidence(
        String method,
        String endpoint,
        Map<String, String> requestHeaders,
        String requestBody,
        int responseStatus,
        String responseBody,
        Map<String, String> responseHeaders,
        String traceId,
        long durationMs
) {
}
