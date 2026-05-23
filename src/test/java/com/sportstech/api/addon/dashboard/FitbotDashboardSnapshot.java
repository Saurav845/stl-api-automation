package com.sportstech.api.addon.dashboard;

import java.util.List;

public record FitbotDashboardSnapshot(
        long sequence,
        String suiteName,
        String eventType,
        String status,
        String currentTest,
        String environment,
        String currentEndpoint,
        int totalTests,
        int passedCount,
        int failedCount,
        int skippedCount,
        int totalExecuted,
        int runningCount,
        int http2xxCount,
        int http4xxCount,
        int http5xxCount,
        int slaBreachCount,
        long suiteStartedAtEpochMillis,
        long elapsedMillis,
        long estimatedRemainingMillis,
        long currentTestDurationMillis,
        long averageDurationMillis,
        String slowestTestName,
        long slowestTestDurationMillis,
        String slowestEndpointName,
        long slowestEndpointDurationMillis,
        int suiteHealthScore,
        List<FitbotDashboardActivity> recentActivities,
        List<Long> recentDurations,
        List<String> failureHotspots,
        List<String> endpointHotspots,
        String latestSlaWarning,
        String latestFailureMessage,
        String reportUrl,
        String bugReportUrl,
        long updatedAtEpochMillis
) {
}
