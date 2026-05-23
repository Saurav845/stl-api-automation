package com.sportstech.api.tokenvalidation.report;

import com.sportstech.api.addon.dashboard.FitbotDashboardManager;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.extension.*;
import org.opentest4j.TestAbortedException;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TokenValidationReportExtension implements BeforeAllCallback, BeforeTestExecutionCallback,
        AfterTestExecutionCallback, TestWatcher, AfterAllCallback {

    private static final String REPORT_TITLE = "Token Verification Migration Validation Report";
    private static final ConcurrentHashMap<String, Long> START_TIMES = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, TokenValidationTestResult> RESULTS = new ConcurrentHashMap<>();

    @Override
    public void beforeAll(ExtensionContext context) {
        if (!isTokenValidationContext(context)) {
            return;
        }
        System.setProperty("test", System.getProperty("test", "Token Verification Migration Validation"));
        if (FitbotDashboardManager.isEnabled()) {
            FitbotDashboardManager.getInstance().ensureStarted();
        }
    }

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        if (!isTokenValidationContext(context)) {
            return;
        }
        String id = context.getUniqueId();
        START_TIMES.put(id, System.currentTimeMillis());
        TokenValidationExecutionContext.startTest(id);
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (!isTokenValidationContext(context)) {
            return;
        }
        TokenValidationExecutionContext.finishTest();
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        record(context, "PASSED", null);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        record(context, "FAILED", cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        record(context, "SKIPPED", cause);
    }

    @Override
    public void testDisabled(ExtensionContext context, java.util.Optional<String> reason) {
        record(context, "SKIPPED", new TestAbortedException(reason.orElse("Test disabled")));
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (!isTokenValidationContext(context)) {
            return;
        }
        TokenValidationReportData data = new TokenValidationReportGenerator()
                .generate(snapshot(), gitBranch(), gitCommit());
        Allure.addAttachment(REPORT_TITLE, "text/html",
                TokenValidationReportGenerator.HTML_REPORT.toAbsolutePath().toString(), ".txt");
        if (FitbotDashboardManager.isEnabled()) {
            FitbotDashboardManager.getInstance().publishReportLinks(
                    TokenValidationReportGenerator.HTML_REPORT.toString(),
                    TokenValidationReportGenerator.BUG_REPORT.toString());
        }
        System.out.printf("Token validation report generated: %s%n", TokenValidationReportGenerator.HTML_REPORT.toAbsolutePath());
        System.out.printf("Token validation JSON summary generated: %s%n", TokenValidationReportGenerator.JSON_SUMMARY.toAbsolutePath());
        System.out.printf("Token validation bug report generated: %s%n", TokenValidationReportGenerator.BUG_REPORT.toAbsolutePath());
        System.out.printf("Token validation release decision: %s%n", data.overallReleaseDecision());
    }

    private void record(ExtensionContext context, String status, Throwable cause) {
        if (!isTokenValidationContext(context)) {
            return;
        }
        String id = context.getUniqueId();
        long duration = Math.max(0, System.currentTimeMillis() - START_TIMES.getOrDefault(id, System.currentTimeMillis()));
        String className = context.getTestClass().map(Class::getSimpleName).orElse("UnknownClass");
        String methodName = context.getTestMethod().map(Method::getName).orElse(context.getDisplayName());
        TokenValidationApiEvidence evidence = TokenValidationExecutionContext.evidenceFor(id).orElse(null);
        String errorMessage = cause == null ? "" : String.valueOf(cause.getMessage());

        RESULTS.put(id, new TokenValidationTestResult(
                id,
                className,
                methodName,
                context.getDisplayName(),
                Set.copyOf(context.getTags()),
                category(context),
                status,
                duration,
                errorMessage,
                TokenValidationReportGenerator.stackTrace(cause),
                evidence
        ));
    }

    private static List<TokenValidationTestResult> snapshot() {
        return RESULTS.values().stream()
                .sorted(java.util.Comparator
                        .comparing(TokenValidationTestResult::className)
                        .thenComparing(TokenValidationTestResult::methodName))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    private boolean isTokenValidationContext(ExtensionContext context) {
        return context.getTestClass()
                .map(clazz -> clazz.getPackageName().startsWith("com.sportstech.api.tokenvalidation"))
                .orElse(false);
    }

    private String category(ExtensionContext context) {
        Set<String> tags = context.getTags();
        if (tags.contains("token-functional")) return "Functional Regression";
        if (tags.contains("token-security")) return "Security Validation";
        if (tags.contains("token-contract")) return "Contract Parity";
        if (tags.contains("token-performance-smoke")) return "Performance Smoke";
        if (tags.contains("token-observability")) return "Observability Validation";
        if (tags.contains("token-concurrency")) return "Virtual Thread / Concurrency";
        if (tags.contains("token-integration")) return "Integration Validation";
        return "Token Validation";
    }

    private String gitBranch() {
        return command("git", "rev-parse", "--abbrev-ref", "HEAD");
    }

    private String gitCommit() {
        return command("git", "rev-parse", "--short", "HEAD");
    }

    private String command(String... command) {
        try {
            Process process = new ProcessBuilder(command)
                    .directory(new java.io.File(System.getProperty("user.dir")))
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "unknown";
            }
            return new String(process.getInputStream().readAllBytes()).trim();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
