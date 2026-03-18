package com.sportstech.api.addon.healing.enums;

/**
 * Defines the classification of a test failure to determine if it is eligible
 * for healing.
 */
public enum FailureClassification {
    /**
     * An actual bug in the system under test (e.g., 5xx error, unexpected value).
     * Not eligible for healing.
     */
    REAL_BUG,

    /**
     * The schema or structure of the response changed, causing the test to fail.
     * High priority for healing.
     */
    CONTRACT_DRIFT,

    /**
     * The test was poorly written or points to an invalid/non-existent field
     * historically.
     * Eligible for healing.
     */
    TEST_BUG,

    /**
     * Environment issue (e.g., timeout, network drop).
     * Not eligible for healing.
     */
    ENV_FAILURE,

    /**
     * General catch-all for errors that shouldn't trigger the healing engine (auth,
     * 400s).
     */
    NOT_ELIGIBLE
}
