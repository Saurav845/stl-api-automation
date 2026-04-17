package com.sportstech.api.sla;

import com.sportstech.api.config.ConfigLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for SLA thresholds and validation mode.
 *
 * <h3>Config keys (add to your env .properties file)</h3>
 * <pre>
 * # Global default — overridden by endpoint-specific entries below
 * sla.default.threshold.ms=300
 *
 * # hard = AssertionError (test fails); soft = warning only
 * sla.mode=HARD
 *
 * # Comma-separated list of URI sub-paths that need custom thresholds
 * sla.endpoint.overrides=/auth-svc/api/mobile/account/login/customer,/workout-beacon-svc
 *
 * # One key per path listed above:
 * sla.endpoint./auth-svc/api/mobile/account/login/customer.threshold.ms=12000
 * sla.endpoint./workout-beacon-svc.threshold.ms=2000
 * </pre>
 *
 * <h3>Backward compatibility</h3>
 * The existing {@code perf.default.threshold.ms} and {@code perf.login.threshold.ms}
 * keys are still honoured as fallbacks so no existing .properties files need changing.
 */
public final class SlaConfig {

    private static final Logger log = LoggerFactory.getLogger(SlaConfig.class);

    /** Singleton — loaded once, immutable after construction. */
    private static final SlaConfig INSTANCE = new SlaConfig();

    private final long    defaultThresholdMs;
    private final SlaMode configuredMode;

    /**
     * Ordered map: URI sub-string → threshold.
     * Checked in insertion order; first match wins.
     */
    private final Map<String, Long> endpointOverrides = new LinkedHashMap<>();

    private SlaConfig() {
        ConfigLoader cfg = ConfigLoader.getInstance();

        // sla.default.threshold.ms → perf.default.threshold.ms → 800 ms
        this.defaultThresholdMs = parseLong(cfg,
                "sla.default.threshold.ms",
                cfg.getProperty("perf.default.threshold.ms", "800"));

        // System property -Dsla.mode wins over properties file
        String modeRaw = System.getProperty("sla.mode",
                cfg.getProperty("sla.mode", "HARD")).toUpperCase().trim();
        this.configuredMode = SlaMode.valueOf(modeRaw);

        // ── Pre-populate login override from existing config ──────────────
        String loginMs = cfg.getProperty("perf.login.threshold.ms",
                cfg.getProperty("p95.threshold.ms", "1500"));
        endpointOverrides.put("/auth-svc/api/mobile/account/login/customer",
                Long.parseLong(loginMs));

        // ── Load additional endpoint overrides declared in properties ─────
        loadEndpointOverrides(cfg);

        log.info("SlaConfig — mode={}, default={}ms, overrides={}",
                configuredMode, defaultThresholdMs, endpointOverrides);
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public static SlaConfig getInstance() {
        return INSTANCE;
    }

    /**
     * Returns the SLA threshold in milliseconds for the given full URI.
     * Checks endpoint overrides in declaration order; falls back to default.
     */
    public long thresholdFor(String uri) {
        for (Map.Entry<String, Long> entry : endpointOverrides.entrySet()) {
            if (uri.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return defaultThresholdMs;
    }

    public SlaMode getMode() {
        String override = System.getProperty("sla.mode");
        if (override != null && !override.isBlank()) {
            return SlaMode.valueOf(override.toUpperCase().trim());
        }
        return configuredMode;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Reads endpoint overrides declared as:
     * <pre>
     *   sla.endpoint.overrides=/path1,/path2
     *   sla.endpoint./path1.threshold.ms=500
     *   sla.endpoint./path2.threshold.ms=2000
     * </pre>
     */
    private void loadEndpointOverrides(ConfigLoader cfg) {
        String csv = cfg.getProperty("sla.endpoint.overrides", "");
        if (csv.isBlank()) return;

        for (String path : csv.split(",")) {
            path = path.trim();
            if (path.isEmpty()) continue;
            String key = "sla.endpoint." + path + ".threshold.ms";
            String val = cfg.getProperty(key, "");
            if (!val.isBlank()) {
                endpointOverrides.put(path, Long.parseLong(val.trim()));
            } else {
                log.warn("SlaConfig: override path '{}' listed in sla.endpoint.overrides "
                        + "but key '{}' is missing — using default threshold", path, key);
            }
        }
    }

    private long parseLong(ConfigLoader cfg, String key, String fallback) {
        String val = cfg.getProperty(key, fallback);
        return Long.parseLong(val.trim());
    }
}
