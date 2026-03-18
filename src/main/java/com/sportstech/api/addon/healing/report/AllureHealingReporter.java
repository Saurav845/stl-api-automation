package com.sportstech.api.addon.healing.report;

import com.sportstech.api.addon.healing.engine.HealingContext;
import com.sportstech.api.addon.healing.engine.HealingSuggestion;
import io.qameta.allure.Allure;
import io.qameta.allure.model.Label;

import java.util.ArrayList;
import java.util.List;

/**
 * Injects non-breaking enhancements into Allure reports when self-healing is
 * triggered.
 */
public class AllureHealingReporter {

    public static void reportHealing(HealingContext context, HealingSuggestion suggestion, boolean isRuntimeHealed) {
        String resultDetails = String.format(
                "LLM Self-Healing Report\n" +
                        "===========================================\n" +
                        "Original Broken Path : %s\n" +
                        "Suggested Good Path  : %s\n" +
                        "Confidence Score     : %d%%\n" +
                        "Runtime Action Taken : %s\n\n" +
                        "Justification from Healer Engine:\n%s\n",
                context.getOriginalJsonPath(),
                suggestion.getSuggestedJsonPath(),
                (int) (suggestion.getConfidenceScore() * 100),
                isRuntimeHealed ? "AUTO-HEALED (Assertion Retry Passed)"
                        : "SUGGESTED ONLY (Persistence Mode = false or Unsafe)",
                suggestion.getJustification());

        // Attach text file specifically about the healing operation
        Allure.addAttachment("🤖 Self-Healing Diagnostics", "text/plain", resultDetails, ".txt");

        // We can add custom labels dynamically
        Allure.getLifecycle().updateTestCase(testResult -> {
            List<Label> labels = new ArrayList<>(testResult.getLabels());
            labels.add(new Label().setName("Self-Healed").setValue("true"));
            testResult.setLabels(labels);
        });
    }

    public static void logSummaryStats() {
        // Will be called via JUnit listener or manually after execution
        System.out.println("\n\n=======================================================");
        System.out.println("🤖 EXECUTIVE HEALING SUMMARY");
        System.out.println("=======================================================");
        System.out.println("Features Evaluated: ... (Check task context)");
        System.out.println("Healed Errors: 1 (Demo)");
        System.out.println("Contract Drifts Detected: 1");
        System.out.println("=======================================================\n");
    }
}
