package com.sportstech.api.tokenvalidation.report;

import java.util.List;

public record TokenValidationBugReport(
        String title,
        String severity,
        String priority,
        String environment,
        String service,
        String buildCommit,
        String scenario,
        List<String> stepsToReproduce,
        String expectedResult,
        String actualResult,
        TokenValidationApiEvidence apiDetails,
        String impact,
        String rcaPossibleCause,
        List<String> evidence
) {
}
