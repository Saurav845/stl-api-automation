package com.sportstech.api.addon.healing.engine;

import com.sportstech.api.addon.healing.config.HealingConfig;
import com.sportstech.api.addon.healing.security.PayloadSanitizer;
import io.restassured.path.json.JsonPath;

/**
 * Orchestrator combining classifiers, deterministic checks, LLM queries, and
 * safety validations.
 */
public class HealingEngine {

    private final DeterministicHealer deterministicHealer;
    private final LlmAdvisor llmAdvisor;
    private final HealingConfig config;

    public HealingEngine(LlmAdvisor llmAdvisor) {
        this.deterministicHealer = new DeterministicHealer();
        this.llmAdvisor = llmAdvisor;
        this.config = HealingConfig.getInstance();
    }

    /**
     * Dispatches the failure context through the healing pipeline.
     */
    public HealingSuggestion dispatch(HealingContext rawContext) {
        if (!config.isHealingEnabled()) {
            return null;
        }

        System.out.println("\n[HEALING ADD-ON] Engaged. Attempting to heal JSON path drift on: "
                + rawContext.getOriginalJsonPath());

        // 1. Sanitize payload
        String safePayload = PayloadSanitizer.sanitize(rawContext.getResponseBody());

        HealingContext safeContext = HealingContext.builder()
                .failingClassName(rawContext.getFailingClassName())
                .originalJsonPath(rawContext.getOriginalJsonPath())
                .responseBody(safePayload) // Use sanitized body!
                .errorMessage(rawContext.getErrorMessage())
                .statusCode(rawContext.getStatusCode())
                .expectedValue(rawContext.getExpectedValue())
                .build();

        // 2. Try Deterministic first (extremely cheap)
        HealingSuggestion suggestion = deterministicHealer.tryHeal(safeContext);

        if (suggestion.isRequiresLlmFallback()) {
            System.out.println("[HEALING ADD-ON] Deterministic heuristic failed. Requesting LLM fallback...");
            // 3. Fallback to LLM Strategy (expensive)
            if (llmAdvisor != null) {
                try {
                    suggestion = llmAdvisor.suggest(safeContext);
                } catch (Exception e) {
                    System.err.println("[HEALING ADD-ON] Failed to get LLM prediction: " + e.getMessage());
                    return null;
                }
            } else {
                return null;
            }
        }

        // 4. Validate Safety
        if (suggestion != null && suggestion.getSuggestedJsonPath() != null) {
            if (suggestion.getConfidenceScore() >= config.getConfidenceThreshold()) {
                boolean isValid = validateLocally(rawContext.getResponseBody(), suggestion.getSuggestedJsonPath());
                if (isValid) {
                    System.out.println("[HEALING ADD-ON] ✅ Healing Validated locally! " +
                            "Old: '" + rawContext.getOriginalJsonPath() + "' -> New: '"
                            + suggestion.getSuggestedJsonPath() + "' ("
                            + (int) (suggestion.getConfidenceScore() * 100) + "% confidence)");
                    return suggestion;
                } else {
                    System.err.println("[HEALING ADD-ON] ❌ Suggested path '" + suggestion.getSuggestedJsonPath()
                            + "' failed local safety validation.");
                }
            } else {
                System.err.println("[HEALING ADD-ON] ⚠️ Rejected suggestion due to low confidence ("
                        + suggestion.getConfidenceScore() + ").");
            }
        }

        return null; // Failed to heal
    }

    /**
     * Local Safety Check: Ensures the LLM's suggested path actually extracts a
     * non-null value
     * from the REAL, unsanitized response payload.
     */
    private boolean validateLocally(String rawPayload, String suggestedPath) {
        try {
            JsonPath tempPath = new JsonPath(rawPayload);
            Object extracted = tempPath.get(suggestedPath);
            return extracted != null;
        } catch (Exception e) {
            return false;
        }
    }
}
