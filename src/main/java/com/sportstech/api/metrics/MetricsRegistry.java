package com.sportstech.api.metrics;

import io.prometheus.client.CollectorRegistry;
import io.prometheus.client.Counter;
import io.prometheus.client.Gauge;
import io.prometheus.client.Histogram;
import io.prometheus.client.hotspot.DefaultExports;

/**
 * Central Prometheus registry.
 *
 * <p>All metrics are registered once as static fields on first class-load.
 * Every RestAssured filter and JUnit 5 extension reads from here — no
 * per-instance state, no concurrency issues.
 *
 * <p>Labels captured:
 * <ul>
 *   <li>method       – HTTP verb (GET / POST / PUT / DELETE …)</li>
 *   <li>uri_pattern  – path with IDs normalised to {id} / {uuid}</li>
 *   <li>http_status  – response status code (200, 400, 500 …)</li>
 *   <li>environment  – staging / dev / prod (from ConfigLoader)</li>
 *   <li>result       – PASSED / FAILED / SKIPPED / ABORTED</li>
 *   <li>sla_mode     – HARD / SOFT</li>
 * </ul>
 */
public final class MetricsRegistry {

    // ── Shared registry (default = used by the Prometheus HTTP server) ───────
    private static final CollectorRegistry REGISTRY = CollectorRegistry.defaultRegistry;

    // ── API response-time histogram ──────────────────────────────────────────
    /**
     * Histogram of API response times in milliseconds.
     * Buckets are tuned to the SLA tiers in this project (300 ms default SLA).
     */
    public static final Histogram API_LATENCY_MS = Histogram.build()
            .name("api_response_time_ms")
            .help("API response time in milliseconds")
            .labelNames("method", "uri_pattern", "http_status", "environment")
            .buckets(50, 100, 200, 300, 500, 1_000, 2_000, 5_000, 10_000, 30_000)
            .register(REGISTRY);

    // ── Test result counter ──────────────────────────────────────────────────
    /**
     * Cumulative test result counts.  The {@code result} label carries
     * PASSED | FAILED | SKIPPED | ABORTED.
     *
     * <p>Only low-cardinality labels are used here.  {@code error_message} and
     * {@code success_message} were intentionally removed: free-form strings as
     * label values create one new Prometheus time-series per unique string,
     * causing cardinality explosion that degrades query performance and inflates
     * storage.  Those details are logged via SLF4J instead.
     */
    public static final Counter TEST_RESULT = Counter.build()
            .name("test_result_total")
            .help("Total test executions by result, environment, and HTTP status code")
            .labelNames("test_class", "test_name", "result", "environment", "status_code")
            .register(REGISTRY);

    // ── SLA breach counter ───────────────────────────────────────────────────
    /**
     * Incremented whenever an API call exceeds the configured SLA threshold.
     * Distinguishes hard (test-failing) from soft (warning-only) breaches via
     * the {@code sla_mode} label.
     */
    public static final Counter SLA_BREACH = Counter.build()
            .name("api_sla_breach_total")
            .help("Number of API calls that exceeded the SLA threshold")
            .labelNames("method", "uri_pattern", "environment", "sla_mode")
            .register(REGISTRY);

    // ── In-progress test gauge ───────────────────────────────────────────────
    /** Number of test methods currently executing (incremented on entry, decremented on exit). */
    public static final Gauge TESTS_IN_PROGRESS = Gauge.build()
            .name("tests_in_progress")
            .help("Number of test methods currently executing")
            .register(REGISTRY);

    static {
        // Automatically export JVM / GC / thread / memory metrics
        DefaultExports.initialize();
    }

    private MetricsRegistry() {}

    public static CollectorRegistry getRegistry() {
        return REGISTRY;
    }
}
