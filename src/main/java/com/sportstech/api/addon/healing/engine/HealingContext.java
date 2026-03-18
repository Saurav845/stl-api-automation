package com.sportstech.api.addon.healing.engine;

import lombok.Builder;
import lombok.Getter;

/**
 * Context encapsulating the failed assertion details to pass to Healers and
 * LLMs.
 */
@Getter
@Builder
public class HealingContext {
    private final String originalJsonPath;
    private final String responseBody;
    private final int statusCode;
    private final String errorMessage;
    private final String failingClassName;
    private final String expectedValue; // Optional: If we know what value the test was hoping for
}
