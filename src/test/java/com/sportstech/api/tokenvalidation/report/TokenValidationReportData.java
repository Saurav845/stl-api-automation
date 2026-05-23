package com.sportstech.api.tokenvalidation.report;

import java.util.List;
import java.util.Map;

public record TokenValidationReportData(
        String title,
        String executionDateTime,
        String environment,
        String oldWebFluxBaseUrl,
        String newWebMvcBaseUrl,
        String branchName,
        String commitId,
        int totalTests,
        int passed,
        int failed,
        int skipped,
        double passPercentage,
        long p95Latency,
        long p99Latency,
        double errorRate,
        int fiveXxCount,
        String traceValidationStatus,
        String tokenLeakageValidationStatus,
        String overallReleaseDecision,
        Map<String, CategorySummary> categorySummaries,
        List<TokenValidationTestResult> results,
        List<TokenValidationBugReport> bugs
) {
    public record CategorySummary(String name, int total, int passed, int failed, int skipped) {
    }
}
