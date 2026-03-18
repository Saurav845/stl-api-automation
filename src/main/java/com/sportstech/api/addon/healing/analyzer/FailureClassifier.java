package com.sportstech.api.addon.healing.analyzer;

import com.sportstech.api.addon.healing.enums.FailureClassification;
import io.restassured.response.Response;

/**
 * Classifies test failures to determine if self-healing should be attempted.
 * Completely deterministic logic prioritizing speed and safety.
 */
public class FailureClassifier {

    /**
     * Determines the eligibility of a failure for the healing engine.
     * 
     * @param response The API response
     * @param error    The exception that caused the original assertion to fail
     * @param jsonPath The JSON path being evaluating that failed
     * @return The FailureClassification enum indicating next steps
     */
    public FailureClassification classify(Response response, Throwable error, String jsonPath) {
        if (response == null || error == null) {
            return FailureClassification.NOT_ELIGIBLE;
        }

        int statusCode = response.getStatusCode();

        // 1. Safety Gate: Do not heal 5xx or Authorization errors
        if (statusCode >= 500) {
            return FailureClassification.REAL_BUG;
        }
        if (statusCode == 401 || statusCode == 403) {
            return FailureClassification.NOT_ELIGIBLE;
        }

        // 2. Identify potential schema/contract drifts on 2xx
        if (statusCode >= 200 && statusCode < 300) {
            String errorMsg = error.getMessage() != null ? error.getMessage().toLowerCase() : "";

            // Check if it's a JSON Path failure or NullPointerException typically caused by
            // unboxing null fields
            if (errorMsg.contains("jsonpath") || errorMsg.contains("invalid path") ||
                    error instanceof IllegalArgumentException
                    || error.getClass().getName().contains("JsonPathException") ||
                    error instanceof NullPointerException) {

                // If it looks like a missing field during a successful request, it's very
                // likely contract drift
                return FailureClassification.CONTRACT_DRIFT;
            } else if (error instanceof AssertionError) {
                // E.g., expected "John" but got "john_doe", perhaps the data format changed.
                return FailureClassification.TEST_BUG;
            }
        }

        // 3. Known Environment Failures
        if (error.getMessage() != null
                && (error.getMessage().contains("timeout") || error.getMessage().contains("Connection refused"))) {
            return FailureClassification.ENV_FAILURE;
        }

        return FailureClassification.NOT_ELIGIBLE;
    }
}
