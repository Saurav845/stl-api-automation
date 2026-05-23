package com.sportstech.api.tokenvalidation.report;

import java.util.Set;

public record TokenValidationTestResult(
        String id,
        String className,
        String methodName,
        String displayName,
        Set<String> tags,
        String category,
        String status,
        long durationMs,
        String errorMessage,
        String stackTrace,
        TokenValidationApiEvidence evidence
) {
}
