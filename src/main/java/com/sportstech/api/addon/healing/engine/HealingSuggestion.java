package com.sportstech.api.addon.healing.engine;

import lombok.Builder;
import lombok.Getter;

/**
 * The output suggestion from a Healing Engine.
 */
@Getter
@Builder
public class HealingSuggestion {
    private final String suggestedJsonPath;
    private final double confidenceScore; // 0.0 to 1.0
    private final String justification;
    private final boolean requiresLlmFallback;
}
