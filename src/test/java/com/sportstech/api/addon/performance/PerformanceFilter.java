package com.sportstech.api.addon.performance;

import com.sportstech.api.addon.dashboard.FitbotDashboardManager;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.metrics.MetricsRegistry;
import com.sportstech.api.sla.SlaConfig;
import com.sportstech.api.sla.SlaMode;
import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * RestAssured {@link Filter} that runs on every HTTP call made through
 * RestAssured (registered globally by {@link GlobalPerformanceExtension}).
 *
 * <h3>What it captures</h3>
 * <ul>
 *   <li>HTTP method, URI, status code, response time</li>
 *   <li>SLA threshold (per-endpoint or global default)</li>
 *   <li>SLA mode (HARD = fail test / SOFT = warn)</li>
 * </ul>
 *
 * <h3>What it does</h3>
 * <ol>
 *   <li>Records latency in the {@code api_response_time_ms} Prometheus histogram.</li>
 *   <li>Attaches a human-readable performance summary to the Allure report.</li>
 *   <li>On SLA breach: increments {@code api_sla_breach_total} and either
 *       throws {@link AssertionError} (HARD) or logs a warning (SOFT).</li>
 * </ol>
 *
 * <p><b>No changes needed in any test class.</b> This filter is injected
 * once via {@link GlobalPerformanceExtension}.
 */
public class PerformanceFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(PerformanceFilter.class);

    private final SlaConfig slaConfig;
    private final String    environment;

    public PerformanceFilter() {
        this.slaConfig   = SlaConfig.getInstance();
        this.environment = ConfigLoader.getInstance().getEnv();
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {

        long start    = System.currentTimeMillis();
        Response resp = ctx.next(requestSpec, responseSpec);
        resp.getBody().asByteArray();                 // consume body to get accurate total time
        long totalMs  = System.currentTimeMillis() - start;

        String method     = requestSpec.getMethod();
        String uri        = requestSpec.getURI();
        String status     = String.valueOf(resp.statusCode());
        String uriPattern = normalise(uri);
        long   threshold  = slaConfig.thresholdFor(uri);

        // ── 1. Prometheus histogram ───────────────────────────────────────
        MetricsRegistry.API_LATENCY_MS
                .labels(method, uriPattern, status, environment)
                .observe(totalMs);

        // ── 2. Allure attachment ──────────────────────────────────────────
        String attachment = String.format(
                "Endpoint      : %s %s%n"
                + "Status        : %s%n"
                + "Response Time : %d ms%n"
                + "SLA Threshold : %d ms%n"
                + "SLA Mode      : %s%n"
                + "Environment   : %s",
                method, uri, status, totalMs, threshold, slaConfig.getMode(), environment);
        Allure.addAttachment("Performance Metrics", "text/plain", attachment, ".txt");

        // ── 3. SLA validation ─────────────────────────────────────────────
        if (totalMs > threshold) {
            MetricsRegistry.SLA_BREACH
                    .labels(method, uriPattern, environment, slaConfig.getMode().name())
                    .inc();

            String msg = String.format(
                    "SLA BREACH [%s] %s %s → %d ms (threshold: %d ms)",
                    slaConfig.getMode(), method, uri, totalMs, threshold);

            if (slaConfig.getMode() == SlaMode.HARD) {
                throw new AssertionError(msg);
            } else {
                log.warn(msg);
                Allure.addAttachment("SLA Warning", "text/plain", msg, ".txt");
            }
        }

        FitbotDashboardManager.getInstance().recordApiCall(
                method,
                uriPattern,
                resp.statusCode(),
                totalMs,
                totalMs > threshold,
                threshold
        );

        return resp;
    }

    /**
     * Normalises dynamic URI segments to prevent label-cardinality explosion
     * in Prometheus (each unique label value = one time-series).
     *
     * <ul>
     *   <li>Strips scheme + host: {@code https://api-staging.sportstech.app/…} → {@code /…}</li>
     *   <li>Replaces numeric IDs: {@code /workout/221} → {@code /workout/{id}}</li>
     *   <li>Replaces UUIDs: {@code /session/abc-123-…} → {@code /session/{uuid}}</li>
     * </ul>
     */
    static String normalise(String uri) {
        return uri
                .replaceAll("https?://[^/]+", "")              // strip scheme + host
                .replaceAll("/[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}", "/{uuid}")
                .replaceAll("/\\d+", "/{id}");
    }
}
