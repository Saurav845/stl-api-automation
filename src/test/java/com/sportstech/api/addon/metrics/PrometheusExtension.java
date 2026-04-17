package com.sportstech.api.addon.metrics;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.metrics.MetricsRegistry;
import com.sportstech.api.metrics.PrometheusServer;
import org.junit.jupiter.api.extension.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * JUnit 5 Extension — the direct equivalent of a TestNG {@code ITestListener}.
 *
 * <p>Registered globally via the SPI file
 * {@code META-INF/services/org.junit.jupiter.api.extension.Extension}
 * so no {@code @ExtendWith} annotation is needed in any test class.
 *
 * <h3>Lifecycle hooks implemented</h3>
 * <table border="1">
 *   <tr><th>JUnit 5</th><th>TestNG equivalent</th><th>Purpose</th></tr>
 *   <tr><td>BeforeAllCallback</td><td>onStart(ISuite)</td><td>Start Prometheus server once</td></tr>
 *   <tr><td>InvocationInterceptor</td><td>onTestStart / onTestFinish</td><td>tests_in_progress gauge</td></tr>
 *   <tr><td>TestWatcher.testSuccessful</td><td>onTestSuccess</td><td>PASSED counter</td></tr>
 *   <tr><td>TestWatcher.testFailed</td><td>onTestFailure</td><td>FAILED counter + stack trace log</td></tr>
 *   <tr><td>TestWatcher.testDisabled</td><td>onTestSkipped</td><td>SKIPPED counter</td></tr>
 *   <tr><td>TestWatcher.testAborted</td><td>onTestFailedWithTimeout</td><td>ABORTED counter</td></tr>
 * </table>
 *
 * <h3>Metrics emitted</h3>
 * <ul>
 *   <li>{@code test_result_total{test_class, test_name, result, environment}}</li>
 *   <li>{@code tests_in_progress}</li>
 * </ul>
 */
public class PrometheusExtension implements TestWatcher, BeforeAllCallback, InvocationInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PrometheusExtension.class);

    private static final AtomicInteger passCount = new AtomicInteger(0);
    private static final AtomicInteger failCount = new AtomicInteger(0);

    /** Guards Prometheus server start across parallel Surefire forks. */
    private static volatile boolean serverStarted = false;

    // ── BeforeAllCallback — start Prometheus server once per JVM ─────────────

    @Override
    public void beforeAll(ExtensionContext context) {
        if (!serverStarted) {
            synchronized (PrometheusExtension.class) {
                if (!serverStarted) {
                    int port = Integer.parseInt(
                            ConfigLoader.getInstance().getProperty("prometheus.port", "9091"));
                    PrometheusServer.start(port);
                    serverStarted = true;
                }
            }
        }
    }

    // ── InvocationInterceptor — tests_in_progress gauge ──────────────────────

    @Override
    public void interceptTestMethod(Invocation<Void> invocation,
                                    ReflectiveInvocationContext<Method> invocationContext,
                                    ExtensionContext extensionContext) throws Throwable {
        MetricsRegistry.TESTS_IN_PROGRESS.inc();
        try {
            invocation.proceed();
        } finally {
            MetricsRegistry.TESTS_IN_PROGRESS.dec();
        }
    }

    // ── TestWatcher — result counters ─────────────────────────────────────────

    @Override
    public void testSuccessful(ExtensionContext context) {
        int count = passCount.incrementAndGet();
        record(context, "PASSED", "200");

        String testClass = className(context);
        String testName  = context.getTestMethod().map(Method::getName).orElse(context.getDisplayName());
        log.info("[PASSED #{}] {}.{}", count, testClass, testName);
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        int count = failCount.incrementAndGet();
        String[] errorDetails = extractErrorDetails(cause);
        String statusCode  = errorDetails[0];
        String errorMessage = errorDetails[1];

        record(context, "FAILED", statusCode);

        String testClass = className(context);
        String testName  = context.getTestMethod().map(Method::getName).orElse(context.getDisplayName());
        // Full details go to SLF4J (structured, searchable) rather than Prometheus labels
        log.error("[FAILED #{}] {}.{} | status={} | error={}", count, testClass, testName, statusCode, errorMessage, cause);
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        record(context, "ABORTED", "N/A");
        log.warn("TEST ABORTED: {}.{} — {}",
                className(context), context.getDisplayName(), cause.getMessage());
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        record(context, "SKIPPED", "N/A");
        log.info("TEST SKIPPED: {}.{} — {}",
                className(context), context.getDisplayName(),
                reason.orElse("no reason given"));
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private void record(ExtensionContext ctx, String result, String statusCode) {
        String env       = ConfigLoader.getInstance().getEnv();
        String testClass = className(ctx);
        String testName  = ctx.getTestMethod().map(Method::getName).orElse(ctx.getDisplayName());
        MetricsRegistry.TEST_RESULT.labels(testClass, testName, result, env, statusCode).inc();
        log.debug("Prometheus ← {} {} → {} [status={}]", testClass, testName, result, statusCode);
    }

    private static String className(ExtensionContext ctx) {
        return ctx.getTestClass().map(Class::getSimpleName).orElse("Unknown");
    }

    private String[] extractErrorDetails(Throwable cause) {
        String msg = cause.getMessage();
        if (msg == null) msg = cause.getClass().getSimpleName();

        String statusCode = "UNKNOWN";

        // Regex mappings for common exception formats
        java.util.regex.Matcher m1 = java.util.regex.Pattern.compile("Error Code: (\\d+)").matcher(msg);
        if (m1.find()) statusCode = m1.group(1);

        if (statusCode.equals("UNKNOWN")) {
            java.util.regex.Matcher m2 = java.util.regex.Pattern.compile("(?s)but was.*?<(\\d+)>").matcher(msg);
            if (m2.find()) statusCode = m2.group(1);
        }

        if (statusCode.equals("UNKNOWN")) {
            java.util.regex.Matcher m3 = java.util.regex.Pattern.compile("\"status\"\\s*:\\s*(\\d+)").matcher(msg);
            if (m3.find()) statusCode = m3.group(1);
        }

        if (statusCode.equals("UNKNOWN")) {
            java.util.regex.Matcher m4 = java.util.regex.Pattern.compile("\\[(\\d+)\\] during \\[").matcher(msg);
            if (m4.find()) statusCode = m4.group(1);
        }

        // Clean up message and truncate to prevent Prometheus cardinality bloat
        // Replaces all true newline and carriage return characters with a space
        msg = msg.replaceAll("\\r?\\n", " ").trim();
        if (msg.length() > 200) {
            msg = msg.substring(0, 197) + "...";
        }

        return new String[]{statusCode, msg};
    }
}
