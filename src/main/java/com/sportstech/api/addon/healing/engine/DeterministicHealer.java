package com.sportstech.api.addon.healing.engine;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Performs fast, deterministic checks to heal tests before resulting to
 * expensive LLMs.
 */
public class DeterministicHealer {

    /**
     * Tries common transformations to find if a simple contract drift occurred.
     * 
     * @param context The healing context containing original path and payload.
     * @return A valid HealingSuggestion or one that flags requiresLlmFallback=true.
     */
    public HealingSuggestion tryHeal(HealingContext context) {
        String originalPath = context.getOriginalJsonPath();

        if (originalPath == null || originalPath.isEmpty()) {
            return fallback();
        }

        // 1. Try Snake Case to Camel Case drift (and vice versa)
        String camelTarget = snakeToCamel(originalPath);
        if (!camelTarget.equals(originalPath)
                && context.getResponseBody().contains(camelTarget.substring(camelTarget.lastIndexOf(".") + 1))) {
            return HealingSuggestion.builder()
                    .suggestedJsonPath(camelTarget)
                    .confidenceScore(0.95)
                    .justification("Detected snake_case to camelCase drift.")
                    .requiresLlmFallback(false)
                    .build();
        }

        String snakeTarget = camelToSnake(originalPath);
        if (!snakeTarget.equals(originalPath)
                && context.getResponseBody().contains(snakeTarget.substring(snakeTarget.lastIndexOf(".") + 1))) {
            return HealingSuggestion.builder()
                    .suggestedJsonPath(snakeTarget)
                    .confidenceScore(0.95)
                    .justification("Detected camelCase to snake_case drift.")
                    .requiresLlmFallback(false)
                    .build();
        }

        // 2. Data wrapper drifts (e.g. user.name -> data.user.name or data.name)
        if (!originalPath.startsWith("data.") && context.getResponseBody().contains("\"data\":")) {
            String wrappedData = "data." + originalPath;
            return HealingSuggestion.builder()
                    .suggestedJsonPath(wrappedData)
                    .confidenceScore(0.80)
                    .justification("Detected wrapper drift. Added 'data.' prefix.")
                    .requiresLlmFallback(false)
                    .build();
        }

        // If simple regex fails, fall back to LLM.
        return fallback();
    }

    private HealingSuggestion fallback() {
        return HealingSuggestion.builder()
                .suggestedJsonPath(null)
                .confidenceScore(0.0)
                .justification("Deterministic heuristic failed.")
                .requiresLlmFallback(true) // Signals Engine to call LLM
                .build();
    }

    private String camelToSnake(String str) {
        Matcher m = Pattern.compile("(?<=[a-z])[A-Z]").matcher(str);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, "_" + m.group().toLowerCase());
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String snakeToCamel(String str) {
        Matcher m = Pattern.compile("_([a-z])").matcher(str);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, m.group(1).toUpperCase());
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
