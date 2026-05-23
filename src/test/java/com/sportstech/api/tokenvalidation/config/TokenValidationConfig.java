package com.sportstech.api.tokenvalidation.config;

import com.sportstech.api.config.ConfigLoader;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;

public class TokenValidationConfig {

    private static final TokenValidationConfig INSTANCE = new TokenValidationConfig();

    private final ConfigLoader config = ConfigLoader.getInstance();

    private TokenValidationConfig() {
    }

    public static TokenValidationConfig getInstance() {
        return INSTANCE;
    }

    public boolean enabled() {
        return bool("token.validation.enabled", false);
    }

    public boolean contractParityEnabled() {
        return bool("token.validation.contract.parity.enabled", false);
    }

    public boolean observabilityEnabled() {
        return bool("token.validation.observability.enabled", false);
    }

    public boolean metricsEnabled() {
        return bool("token.validation.metrics.enabled", false);
    }

    public boolean virtualThreadCheckEnabled() {
        return bool("token.validation.virtual.thread.check.enabled", false);
    }

    public boolean integrationEnabled() {
        return bool("token.validation.integration.enabled", false);
    }

    public boolean revokedTokenEnabled() {
        return bool("token.validation.revoked.enabled", false);
    }

    public String getEnv() {
        return config.getEnv();
    }

    public boolean includeApiKey() {
        return bool("token.validation.include.api.key", true);
    }

    public String oldWebFluxBaseUrl() {
        return value("token.validation.old.webflux.base.url", "");
    }

    public String newWebMvcBaseUrl() {
        return value("token.validation.new.webmvc.base.url", "");
    }

    public String endpointPath() {
        return path("token.validation.endpoint.path", "");
    }

    public String healthPath() {
        return path("token.validation.health.path", "/actuator/health");
    }

    public String infoPath() {
        return path("token.validation.info.path", "/actuator/info");
    }

    public String metricsPath() {
        return path("token.validation.metrics.path", "/actuator/prometheus");
    }

    public String threadInfoPath() {
        return path("token.validation.thread.info.path", "/internal/test/thread-info");
    }

    public String issuer() {
        return value("token.validation.issuer", "token-validation-test-issuer");
    }

    public String audience() {
        return value("token.validation.audience", "token-validation-test-audience");
    }

    public String signingAlgorithm() {
        return value("token.validation.signing.algorithm", "RS256");
    }

    public String traceHeaderName() {
        return value("token.validation.trace.header.name", "X-Trace-Id");
    }

    public String spanHeaderName() {
        return value("token.validation.span.header.name", "X-Span-Id");
    }

    public String correlationHeaderName() {
        return value("token.validation.correlation.header.name", "X-Correlation-Id");
    }

    public String revokedJti() {
        return value("token.validation.revoked.jti", "revoked-token-validation-test");
    }

    public int expectedValidStatus() {
        return integer("token.validation.expected.valid.status", 200);
    }

    public int expectedAuthFailureStatus() {
        return integer("token.validation.expected.auth.failure.status", 401);
    }

    public int expectedAuthzFailureStatus() {
        return integer("token.validation.expected.authz.failure.status", 403);
    }

    public long p95ThresholdMs() {
        return longOverride("p95.threshold.ms",
                longValue("token.validation.p95.threshold.ms", longValue("p95.threshold.ms", 150)));
    }

    public long p99ThresholdMs() {
        return longOverride("p99.threshold.ms", longValue("token.validation.p99.threshold.ms", 300));
    }

    public double errorRateThreshold() {
        return doubleOverride("error.rate.threshold", doubleValue("token.validation.error.rate.threshold", 0.001));
    }

    public Duration timeout() {
        return Duration.ofMillis(longValue("token.validation.timeout.ms", 5000));
    }

    public Duration connectTimeout() {
        return Duration.ofMillis(longValue("token.validation.connect.timeout.ms", 3000));
    }

    public boolean runnableAgainstNewService() {
        return enabled() && isRealUrl(newWebMvcBaseUrl()) && isRealPath(endpointPath());
    }

    public boolean runnableForContractParity() {
        return runnableAgainstNewService()
                && contractParityEnabled()
                && isRealUrl(oldWebFluxBaseUrl());
    }

    public boolean runnableForObservability() {
        return runnableAgainstNewService() && observabilityEnabled();
    }

    public String describeTarget() {
        return "env=" + config.getEnv()
                + ", oldWebFluxBaseUrl=" + oldWebFluxBaseUrl()
                + ", newWebMvcBaseUrl=" + newWebMvcBaseUrl()
                + ", endpointPath=" + endpointPath();
    }

    private String path(String key, String defaultValue) {
        String raw = value(key, defaultValue);
        if (raw.isBlank()) {
            return raw;
        }
        return raw.startsWith("/") ? raw : "/" + raw;
    }

    private String value(String key, String defaultValue) {
        String sys = System.getProperty(key);
        if (sys != null && !sys.trim().isEmpty()) {
            return sys.trim();
        }
        return config.getProperty(key, defaultValue).trim();
    }

    private boolean bool(String key, boolean defaultValue) {
        return Boolean.parseBoolean(value(key, String.valueOf(defaultValue)));
    }

    private int integer(String key, int defaultValue) {
        return Integer.parseInt(value(key, String.valueOf(defaultValue)));
    }

    private long longValue(String key, long defaultValue) {
        return Long.parseLong(value(key, String.valueOf(defaultValue)));
    }

    private double doubleValue(String key, double defaultValue) {
        return Double.parseDouble(value(key, String.valueOf(defaultValue)));
    }

    private long longOverride(String key, long defaultValue) {
        String sys = System.getProperty(key);
        return sys == null || sys.trim().isEmpty() ? defaultValue : Long.parseLong(sys.trim());
    }

    private double doubleOverride(String key, double defaultValue) {
        String sys = System.getProperty(key);
        return sys == null || sys.trim().isEmpty() ? defaultValue : Double.parseDouble(sys.trim());
    }

    private boolean isRealUrl(String value) {
        if (value == null || value.isBlank() || value.toUpperCase(Locale.ROOT).startsWith("TODO")) {
            return false;
        }
        try {
            URI uri = URI.create(value);
            return uri.getScheme() != null && uri.getHost() != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean isRealPath(String value) {
        return value != null && !value.isBlank() && !value.toUpperCase(Locale.ROOT).startsWith("/TODO");
    }
}
