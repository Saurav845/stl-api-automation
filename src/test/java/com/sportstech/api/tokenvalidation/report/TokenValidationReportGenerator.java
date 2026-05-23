package com.sportstech.api.tokenvalidation.report;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.sportstech.api.tokenvalidation.config.TokenValidationConfig;
import com.sportstech.api.tokenvalidation.utils.PercentileUtils;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TokenValidationReportGenerator {

    public static final Path REPORT_DIR = Path.of("target/token-validation-report");
    public static final Path HTML_REPORT = REPORT_DIR.resolve("index.html");
    public static final Path JSON_SUMMARY = REPORT_DIR.resolve("execution-summary.json");
    public static final Path BUG_REPORT = REPORT_DIR.resolve("bug-report.html");

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final TokenValidationConfig config = TokenValidationConfig.getInstance();

    public TokenValidationReportData generate(List<TokenValidationTestResult> results,
                                              String branchName,
                                              String commitId) {
        try {
            Files.createDirectories(REPORT_DIR);
            TokenValidationReportData data = buildData(results, branchName, commitId);
            Files.writeString(JSON_SUMMARY, MAPPER.writeValueAsString(data), StandardCharsets.UTF_8);
            Files.writeString(HTML_REPORT, renderHtml(data), StandardCharsets.UTF_8);
            Files.writeString(BUG_REPORT, renderBugReportHtml(data), StandardCharsets.UTF_8);
            return data;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate token validation report", e);
        }
    }

    private TokenValidationReportData buildData(List<TokenValidationTestResult> results,
                                                String branchName,
                                                String commitId) {
        int total = results.size();
        int passed = count(results, "PASSED");
        int failed = count(results, "FAILED");
        int skipped = count(results, "SKIPPED");
        double passPercentage = total == 0 ? 0 : (passed * 100.0) / total;

        List<Long> latencies = results.stream()
                .map(TokenValidationTestResult::evidence)
                .filter(evidence -> evidence != null && evidence.durationMs() > 0)
                .map(TokenValidationApiEvidence::durationMs)
                .collect(Collectors.toCollection(ArrayList::new));
        int fiveXx = (int) results.stream()
                .map(TokenValidationTestResult::evidence)
                .filter(evidence -> evidence != null && evidence.responseStatus() >= 500)
                .count();
        long failedHttpResponses = results.stream()
                .map(TokenValidationTestResult::evidence)
                .filter(evidence -> evidence != null && (evidence.responseStatus() >= 500 || evidence.responseStatus() == 0))
                .count();
        double errorRate = latencies.isEmpty() ? 0 : failedHttpResponses / (double) latencies.size();

        List<TokenValidationBugReport> bugs = results.stream()
                .filter(result -> "FAILED".equals(result.status()))
                .map(result -> TokenValidationBugReportFactory.from(
                        result, config.getEnv(), commitId, config.endpointPath()))
                .toList();

        Map<String, TokenValidationReportData.CategorySummary> categorySummaries = new LinkedHashMap<>();
        for (String category : List.of("Functional Regression", "Security Validation", "Contract Parity",
                "Performance Smoke", "Observability Validation", "Virtual Thread / Concurrency", "Integration Validation")) {
            List<TokenValidationTestResult> categoryResults = results.stream()
                    .filter(result -> category.equals(result.category()))
                    .toList();
            categorySummaries.put(category, new TokenValidationReportData.CategorySummary(
                    category,
                    categoryResults.size(),
                    count(categoryResults, "PASSED"),
                    count(categoryResults, "FAILED"),
                    count(categoryResults, "SKIPPED")));
        }

        String traceStatus = summarizeCategory(results, "Observability Validation", "Trace validation not executed");
        String tokenLeakageStatus = results.stream()
                .filter(result -> (result.displayName() + result.methodName()).toLowerCase().contains("leak"))
                .anyMatch(result -> "FAILED".equals(result.status()))
                ? "FAILED" : "PASSED_OR_NOT_EXECUTED";
        String releaseDecision;
        if (failed > 0) {
            releaseDecision = "NO-GO pending defect triage";
        } else if (passed == 0 && skipped > 0) {
            releaseDecision = "NOT READY: token validation suite is implemented but backend/devops inputs are not enabled";
        } else if (skipped > 0) {
            releaseDecision = "CONDITIONAL GO: passed executed checks, but skipped gates require backend/devops sign-off";
        } else {
            releaseDecision = "GO: all captured token validation gates passed";
        }

        return new TokenValidationReportData(
                "Token Verification Migration Validation Report",
                DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(Instant.now().atZone(ZoneId.systemDefault())),
                config.getEnv(),
                config.oldWebFluxBaseUrl(),
                config.newWebMvcBaseUrl(),
                branchName,
                commitId,
                total,
                passed,
                failed,
                skipped,
                passPercentage,
                PercentileUtils.percentile(latencies, 95),
                PercentileUtils.percentile(latencies, 99),
                errorRate,
                fiveXx,
                traceStatus,
                tokenLeakageStatus,
                releaseDecision,
                categorySummaries,
                List.copyOf(results),
                bugs
        );
    }

    private String renderHtml(TokenValidationReportData data) {
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>%s</title>
                  %s
                </head>
                <body>
                  <main>
                    <h1>%s</h1>
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                    %s
                  </main>
                </body>
                </html>
                """.formatted(
                esc(data.title()),
                styles(),
                esc(data.title()),
                section("1. Executive Summary", executiveSummary(data)),
                section("2. Build / Environment Details", environmentTable(data)),
                section("3. Test Scope", scope()),
                section("4. Execution Summary", executionSummary(data)),
                categorySection("5. Functional Regression Results", data, "Functional Regression"),
                categorySection("6. Security Validation Results", data, "Security Validation"),
                categorySection("7. Contract Parity Results", data, "Contract Parity"),
                categorySection("8. Performance Smoke Results", data, "Performance Smoke"),
                categorySection("9. Observability Validation Results", data, "Observability Validation"),
                categorySection("10. Integration Validation Results", data, "Integration Validation"),
                section("11. Defects / Bugs Identified", defectSummary(data)),
                section("12. Risk Assessment", riskAssessment(data)),
                section("13. Release Recommendation", "<p><strong>" + esc(data.overallReleaseDecision()) + "</strong></p>"),
                section("14. Sign-off Checklist", signOffChecklist(data)));
    }

    private String renderBugReportHtml(TokenValidationReportData data) {
        String bugs = data.bugs().isEmpty()
                ? "<p>No failed token validation scenarios were captured.</p>"
                : data.bugs().stream().map(this::renderBug).collect(Collectors.joining("\n"));
        return """
                <!doctype html>
                <html lang="en">
                <head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Token Validation Bug Report</title>%s</head>
                <body><main><h1>Token Verification Migration Bug Report</h1>%s</main></body>
                </html>
                """.formatted(styles(), bugs);
    }

    private String renderBug(TokenValidationBugReport bug) {
        TokenValidationApiEvidence api = bug.apiDetails();
        return """
                <section class="card bug">
                  <h2>%s</h2>
                  <table>
                    <tr><th>Severity</th><td>%s</td></tr>
                    <tr><th>Priority</th><td>%s</td></tr>
                    <tr><th>Environment</th><td>%s</td></tr>
                    <tr><th>Service</th><td>%s</td></tr>
                    <tr><th>Build / Commit</th><td>%s</td></tr>
                    <tr><th>Scenario</th><td>%s</td></tr>
                  </table>
                  <h3>Steps to Reproduce</h3><ol>%s</ol>
                  <h3>Expected Result</h3><p>%s</p>
                  <h3>Actual Result</h3><p>%s</p>
                  <h3>API Details</h3>%s
                  <h3>Impact</h3><p>%s</p>
                  <h3>RCA / Possible Cause</h3><p>%s</p>
                  <h3>Evidence</h3><ul>%s</ul>
                </section>
                """.formatted(
                esc(bug.title()), esc(bug.severity()), esc(bug.priority()), esc(bug.environment()),
                esc(bug.service()), esc(bug.buildCommit()), esc(bug.scenario()),
                bug.stepsToReproduce().stream().map(step -> "<li>" + esc(step) + "</li>").collect(Collectors.joining()),
                esc(bug.expectedResult()), esc(bug.actualResult()), apiDetails(api),
                esc(bug.impact()), esc(bug.rcaPossibleCause()),
                bug.evidence().stream().map(item -> "<li>" + esc(item) + "</li>").collect(Collectors.joining()));
    }

    private String executiveSummary(TokenValidationReportData data) {
        return "<p>This report summarizes API automation coverage for the token verification migration from Spring WebFlux to Spring WebMVC with Java virtual-thread validation hooks.</p>"
                + "<p><strong>Release decision:</strong> " + esc(data.overallReleaseDecision()) + "</p>";
    }

    private String environmentTable(TokenValidationReportData data) {
        return table(Map.of(
                "Execution date/time", data.executionDateTime(),
                "Environment", data.environment(),
                "Old WebFlux base URL", data.oldWebFluxBaseUrl(),
                "New WebMVC base URL", data.newWebMvcBaseUrl(),
                "Branch name", data.branchName(),
                "Commit ID", data.commitId()));
    }

    private String scope() {
        return "<ul><li>Functional token verification regression</li><li>Security negative validation</li><li>WebFlux vs WebMVC contract parity</li><li>Virtual-thread and concurrency checks</li><li>Performance smoke</li><li>Observability validation</li><li>Integration validation placeholders for downstream consumers</li></ul>";
    }

    private String executionSummary(TokenValidationReportData data) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("Total tests", String.valueOf(data.totalTests()));
        values.put("Passed", String.valueOf(data.passed()));
        values.put("Failed", String.valueOf(data.failed()));
        values.put("Skipped", String.valueOf(data.skipped()));
        values.put("Pass percentage", String.format("%.2f%%", data.passPercentage()));
        values.put("P95 latency", data.p95Latency() + " ms");
        values.put("P99 latency", data.p99Latency() + " ms");
        values.put("Error rate", String.format("%.4f", data.errorRate()));
        values.put("5xx count", String.valueOf(data.fiveXxCount()));
        values.put("Trace validation status", data.traceValidationStatus());
        values.put("Token leakage validation status", data.tokenLeakageValidationStatus());
        return table(values);
    }

    private String categorySection(String title, TokenValidationReportData data, String category) {
        List<TokenValidationTestResult> results = data.results().stream()
                .filter(result -> category.equals(result.category()))
                .toList();
        return section(title, resultsTable(results));
    }

    private String defectSummary(TokenValidationReportData data) {
        if (data.bugs().isEmpty()) {
            return "<p>No defects identified in captured token validation scenarios.</p>";
        }
        return "<p>" + data.bugs().size() + " defect(s) generated. See <a href=\"bug-report.html\">bug-report.html</a>.</p>"
                + "<ul>" + data.bugs().stream()
                .map(bug -> "<li><strong>" + esc(bug.severity()) + " / " + esc(bug.priority()) + ":</strong> " + esc(bug.title()) + "</li>")
                .collect(Collectors.joining()) + "</ul>";
    }

    private String riskAssessment(TokenValidationReportData data) {
        if (data.failed() > 0) {
            return "<p class=\"risk-high\">High risk: one or more token validation gates failed. Release should be blocked until triaged.</p>";
        }
        if (data.skipped() > 0) {
            return "<p class=\"risk-medium\">Medium risk: scenarios were skipped because backend/devops inputs or endpoints are not enabled.</p>";
        }
        return "<p class=\"risk-low\">Low risk: all captured token validation gates passed.</p>";
    }

    private String signOffChecklist(TokenValidationReportData data) {
        Map<String, String> checks = new LinkedHashMap<>();
        checks.put("100% critical functional scenarios passed", status(data, "Functional Regression"));
        checks.put("No contract mismatch with old implementation", status(data, "Contract Parity"));
        checks.put("No security bypass", status(data, "Security Validation"));
        checks.put("P95/P99 latency within SLA", status(data, "Performance Smoke"));
        checks.put("Error rate under threshold", data.errorRate() <= config.errorRateThreshold() ? "PASS" : "FAIL");
        checks.put("No trace/logging regression", status(data, "Observability Validation"));
        checks.put("No dependent service auth failure", status(data, "Integration Validation"));
        return table(checks);
    }

    private String resultsTable(List<TokenValidationTestResult> results) {
        if (results.isEmpty()) {
            return "<p>No scenarios executed for this category.</p>";
        }
        return "<table><thead><tr><th>Scenario</th><th>Status</th><th>Duration</th><th>Detail</th></tr></thead><tbody>"
                + results.stream()
                .map(result -> "<tr><td>" + esc(result.displayName()) + "</td><td class=\"" + result.status().toLowerCase() + "\">"
                        + esc(result.status()) + "</td><td>" + result.durationMs() + " ms</td><td>"
                        + esc(result.errorMessage()) + "</td></tr>")
                .collect(Collectors.joining())
                + "</tbody></table>";
    }

    private String table(Map<String, String> values) {
        return "<table><tbody>" + values.entrySet().stream()
                .map(entry -> "<tr><th>" + esc(entry.getKey()) + "</th><td>" + esc(entry.getValue()) + "</td></tr>")
                .collect(Collectors.joining())
                + "</tbody></table>";
    }

    private String section(String title, String body) {
        return "<section class=\"card\"><h2>" + esc(title) + "</h2>" + body + "</section>";
    }

    private String apiDetails(TokenValidationApiEvidence api) {
        if (api == null) {
            return "<p>No API details captured for this scenario.</p>";
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put("Method", api.method());
        values.put("Endpoint", api.endpoint());
        values.put("Request headers, sanitized", String.valueOf(api.requestHeaders()));
        values.put("Request body, sanitized", api.requestBody());
        values.put("Response status", String.valueOf(api.responseStatus()));
        values.put("Response body", api.responseBody());
        values.put("Response headers", String.valueOf(api.responseHeaders()));
        values.put("Trace ID", api.traceId());
        return table(values);
    }

    private int count(List<TokenValidationTestResult> results, String status) {
        return (int) results.stream().filter(result -> status.equals(result.status())).count();
    }

    private String summarizeCategory(List<TokenValidationTestResult> results, String category, String empty) {
        List<TokenValidationTestResult> categoryResults = results.stream()
                .filter(result -> category.equals(result.category()))
                .toList();
        if (categoryResults.isEmpty()) {
            return empty;
        }
        return categoryResults.stream().anyMatch(result -> "FAILED".equals(result.status())) ? "FAILED" : "PASSED_OR_SKIPPED";
    }

    private String status(TokenValidationReportData data, String category) {
        TokenValidationReportData.CategorySummary summary = data.categorySummaries().get(category);
        if (summary == null || summary.total() == 0) {
            return "NOT_EXECUTED";
        }
        return summary.failed() == 0 ? "PASS" : "FAIL";
    }

    private String styles() {
        return """
                <style>
                :root{font-family:Inter,Arial,sans-serif;color:#172033;background:#f5f7fb}body{margin:0;padding:28px}main{max-width:1180px;margin:0 auto}h1{font-size:32px}h2{font-size:20px;margin-top:0}.card{background:#fff;border:1px solid #dfe5ef;border-radius:8px;padding:20px;margin:16px 0;box-shadow:0 8px 24px rgba(20,32,54,.06)}table{width:100%;border-collapse:collapse}th,td{text-align:left;border-bottom:1px solid #edf1f7;padding:10px;vertical-align:top}th{width:260px;color:#536078}.passed{color:#087443;font-weight:700}.failed{color:#b42318;font-weight:700}.skipped{color:#8a5a00;font-weight:700}.risk-high{color:#b42318;font-weight:700}.risk-medium{color:#8a5a00;font-weight:700}.risk-low{color:#087443;font-weight:700}.bug h2{color:#b42318}a{color:#155eef}
                </style>
                """;
    }

    private String esc(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String stackTrace(Throwable cause) {
        if (cause == null) {
            return "";
        }
        StringWriter writer = new StringWriter();
        cause.printStackTrace(new PrintWriter(writer));
        String value = writer.toString();
        return value.length() > 4000 ? value.substring(0, 4000) + "...[truncated]" : value;
    }
}
