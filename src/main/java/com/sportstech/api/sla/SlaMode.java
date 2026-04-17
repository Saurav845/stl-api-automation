package com.sportstech.api.sla;

/**
 * Controls how an SLA threshold breach is reported.
 *
 * <ul>
 *   <li>{@link #HARD} — throws {@link AssertionError}, causing the test to fail immediately.
 *       Use this in CI gating pipelines where latency regressions must block the build.</li>
 *   <li>{@link #SOFT} — logs a warning and increments the Prometheus counter but does not
 *       fail the test.  Use this during initial baselining or on noisy staging environments.</li>
 * </ul>
 *
 * <p>Configured via {@code sla.mode=HARD|SOFT} in the environment properties file
 * or overridden per CI run with {@code -Dsla.mode=SOFT}.
 */
public enum SlaMode {
    /** Breach → test fails (AssertionError). */
    HARD,
    /** Breach → warning logged, test continues. */
    SOFT
}
