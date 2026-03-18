package com.sportstech.api.addon.healing.report;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * JUnit 5 Extension to print a final executive summary.
 */
public class ExecutiveSummaryGenerator implements AfterAllCallback {

    @Override
    public void afterAll(ExtensionContext context) throws Exception {
        // Generates metrics across the run
        AllureHealingReporter.logSummaryStats();
    }
}
