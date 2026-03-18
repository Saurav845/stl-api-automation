package com.sportstech.api.addon.healing.engine;

import java.util.Random;

/**
 * A dummy implementation of LlmAdvisor to demonstrate capability without
 * needing API keys.
 * In a real scenario, this would call OpenAI/Anthropic APIs.
 */
public class DummyLlmAdvisor implements LlmAdvisor {

    @Override
    public HealingSuggestion suggest(HealingContext context) {
        System.out.println("\n[LLM-ADVISOR] Synthesizing context...");
        System.out
                .println("[LLM-ADVISOR] Analyzing drift for original path: '" + context.getOriginalJsonPath() + "'\n");

        try {
            // Simulate API latency
            Thread.sleep(800);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Extremely naive mock check for the demo
        if ("userId".equals(context.getOriginalJsonPath()) && context.getResponseBody().contains("\"user_id\"")) {
            return HealingSuggestion.builder()
                    .suggestedJsonPath("user_id")
                    .confidenceScore(0.92)
                    .justification(
                            "LLM Analysis: The schema adopted snake_case naming conventions for user_id instead of Camel Case userId.")
                    .requiresLlmFallback(false)
                    .build();
        }

        // Just guess something mildly plausible if we have no clue
        return HealingSuggestion.builder()
                .suggestedJsonPath("data." + context.getOriginalJsonPath())
                .confidenceScore(0.86)
                .justification(
                        "LLM Analysis: The field appears to have been grouped under a common 'data' parent object.")
                .requiresLlmFallback(false)
                .build();
    }
}
