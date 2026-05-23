package com.sportstech.api.tokenvalidation.report;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public final class TokenValidationExecutionContext {

    private static final ThreadLocal<String> CURRENT_TEST_ID = new ThreadLocal<>();
    private static final ConcurrentHashMap<String, TokenValidationApiEvidence> EVIDENCE_BY_TEST_ID = new ConcurrentHashMap<>();
    private static final AtomicReference<TokenValidationApiEvidence> LAST_EVIDENCE = new AtomicReference<>();

    private TokenValidationExecutionContext() {
    }

    public static void startTest(String testId) {
        CURRENT_TEST_ID.set(testId);
    }

    public static void finishTest() {
        CURRENT_TEST_ID.remove();
    }

    public static void recordEvidence(TokenValidationApiEvidence evidence) {
        if (evidence == null) {
            return;
        }
        LAST_EVIDENCE.set(evidence);
        String testId = CURRENT_TEST_ID.get();
        if (testId != null && !testId.isBlank()) {
            EVIDENCE_BY_TEST_ID.put(testId, evidence);
        }
    }

    public static Optional<TokenValidationApiEvidence> evidenceFor(String testId) {
        TokenValidationApiEvidence evidence = EVIDENCE_BY_TEST_ID.get(testId);
        return Optional.ofNullable(evidence != null ? evidence : LAST_EVIDENCE.get());
    }
}
