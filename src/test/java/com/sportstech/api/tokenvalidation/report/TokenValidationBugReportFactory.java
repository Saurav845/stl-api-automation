package com.sportstech.api.tokenvalidation.report;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TokenValidationBugReportFactory {

    private TokenValidationBugReportFactory() {
    }

    public static TokenValidationBugReport from(TokenValidationTestResult result,
                                                String environment,
                                                String commitId,
                                                String endpoint) {
        String severity = severity(result);
        String priority = priority(severity);
        String category = result.category();
        TokenValidationApiEvidence api = result.evidence();
        String actual = result.errorMessage() == null || result.errorMessage().isBlank()
                ? "Scenario failed. Review attached API evidence and stack trace."
                : result.errorMessage();

        List<String> evidence = new ArrayList<>();
        evidence.add("Test name: " + result.className() + "." + result.methodName());
        evidence.add("Assertion failure: " + actual);
        if (api != null && api.traceId() != null && !api.traceId().isBlank()) {
            evidence.add("Trace ID: " + api.traceId());
        }
        evidence.add("Report link: target/token-validation-report/index.html");
        evidence.add("Dashboard link: FitBot dashboard when dashboard.enabled=true");
        if (result.stackTrace() != null && !result.stackTrace().isBlank()) {
            evidence.add("Stack trace: " + result.stackTrace());
        }

        return new TokenValidationBugReport(
                "[Token Verification Migration] " + shortSummary(result),
                severity,
                priority,
                environment,
                "token-verification-service",
                commitId,
                result.displayName(),
                List.of(
                        "Generate/use token type: " + inferTokenType(result),
                        "Call token verification endpoint: " + endpoint,
                        "Pass required headers with sensitive values masked",
                        "Observe response"),
                expectedResult(result),
                actual,
                api,
                impact(result),
                rca(result),
                evidence
        );
    }

    private static String shortSummary(TokenValidationTestResult result) {
        if (result.errorMessage() != null && !result.errorMessage().isBlank()) {
            String flattened = result.errorMessage().replaceAll("\\s+", " ").trim();
            return flattened.length() > 90 ? flattened.substring(0, 87) + "..." : flattened;
        }
        return result.displayName();
    }

    private static String severity(TokenValidationTestResult result) {
        String text = combined(result);
        if (text.contains("none algorithm")
                || text.contains("algorithm confusion")
                || text.contains("role escalation")
                || text.contains("scope manipulation")
                || text.contains("token leakage")
                || text.contains("full jwt")
                || text.contains("invalid/expired tokens accepted")
                || text.contains("valid token")
                || text.contains("5xx")
                || text.contains("server error")) {
            return "Critical";
        }
        if (text.contains("contract")
                || text.contains("trace")
                || text.contains("p95")
                || text.contains("p99")
                || text.contains("latency")
                || text.contains("dependent service")) {
            return "High";
        }
        if (text.contains("metrics")
                || text.contains("header")
                || text.contains("message")
                || text.contains("observability")) {
            return "Medium";
        }
        return "Low";
    }

    private static String priority(String severity) {
        return switch (severity) {
            case "Critical" -> "P0";
            case "High" -> "P1";
            case "Medium" -> "P2";
            default -> "P3";
        };
    }

    private static String expectedResult(TokenValidationTestResult result) {
        String text = combined(result);
        if (text.contains("valid jwt") || text.contains("valid token")) {
            return "Valid JWT should be accepted with the expected 2xx response and compatible contract.";
        }
        if (text.contains("performance") || text.contains("latency") || text.contains("concurrent")) {
            return "Service should remain below latency/error-rate thresholds with zero 5xx spikes.";
        }
        if (text.contains("trace") || text.contains("metrics") || text.contains("observability")) {
            return "Trace, span, metrics, and token redaction behavior should match observability requirements.";
        }
        return "Token verification behavior should match migration requirements without security, contract, or stability regression.";
    }

    private static String impact(TokenValidationTestResult result) {
        return switch (result.category()) {
            case "Security Validation" ->
                    "Potential authentication or authorization bypass in a production-critical token verification path.";
            case "Contract Parity" ->
                    "Existing consumers may break because WebMVC behavior diverges from the WebFlux contract.";
            case "Performance Smoke" ->
                    "Authentication checks may become a bottleneck or unstable under normal traffic bursts.";
            case "Observability Validation" ->
                    "Production incidents may become harder to trace or may expose sensitive token material.";
            default ->
                    "Token verification migration confidence is reduced and release sign-off may be blocked.";
        };
    }

    private static String rca(TokenValidationTestResult result) {
        return switch (result.category()) {
            case "Functional Regression" -> "Functional mismatch between expected JWT validation rules and migrated WebMVC behavior.";
            case "Contract Parity" -> "Contract mismatch caused by changed status code, error body, response header, or trace handling.";
            case "Security Validation" -> "Security bypass or JWT validation hardening gap in algorithm, kid, claim, role, or scope handling.";
            case "Performance Smoke" -> "Performance degradation from blocking call, virtual-thread configuration, downstream dependency, or timeout behavior.";
            case "Observability Validation" -> "Observability regression in trace propagation, metrics exposure, or sensitive-data sanitization.";
            case "Virtual Thread / Concurrency" -> "Virtual-thread/concurrency issue, request timeout behavior, or random 5xx under parallel execution.";
            default -> "Failure requires triage across token verification service, gateway, and downstream dependency behavior.";
        };
    }

    private static String inferTokenType(TokenValidationTestResult result) {
        String text = combined(result);
        if (text.contains("expired")) return "expired JWT";
        if (text.contains("invalid signature")) return "invalid-signature JWT";
        if (text.contains("malformed")) return "malformed token";
        if (text.contains("issuer")) return "wrong issuer JWT";
        if (text.contains("audience")) return "wrong audience JWT";
        if (text.contains("none algorithm")) return "JWT with none algorithm";
        if (text.contains("kid")) return "JWT with invalid kid";
        if (text.contains("role")) return "role escalation JWT";
        if (text.contains("scope")) return "scope manipulation JWT";
        if (text.contains("future")) return "future iat JWT";
        if (text.contains("missing")) return "JWT missing mandatory claims";
        return "scenario-specific token";
    }

    private static String combined(TokenValidationTestResult result) {
        return (result.className() + " " + result.methodName() + " " + result.displayName() + " " + result.errorMessage())
                .toLowerCase(Locale.ROOT);
    }
}
