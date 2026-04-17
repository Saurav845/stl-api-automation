package com.sportstech.api.addon.dashboard;

public record FitbotDashboardActivity(
        String testName,
        String status,
        long durationMillis,
        long timestampEpochMillis,
        String detail
) {
}
