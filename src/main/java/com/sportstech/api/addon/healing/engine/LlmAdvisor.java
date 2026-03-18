package com.sportstech.api.addon.healing.engine;

/**
 * Interface for generating healing suggestions via Large Language Models.
 */
public interface LlmAdvisor {

    /**
     * Attempts to find the correct JSON path or expected value based on the LLM's
     * understanding
     * of the original contract and the new drifted payload.
     * 
     * @param context Details of the failure, trimmed payload, and original path.
     * @return HealingSuggestion with confidence score and the new suggested JSON
     *         path.
     */
    HealingSuggestion suggest(HealingContext context);

}
