package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.ConcurrentTokenVerificationRunner;
import io.qameta.allure.*;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Token Verification Migration")
@Feature("Performance Smoke Validation")
@Tag("token-performance-smoke")
class TokenVerificationPerformanceSmokeTest extends TokenValidationTestBase {

    private final TokenVerificationClient client = TokenVerificationClient.newWebMvc();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireNewServiceConfigured();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification meets latency SLA for 100 concurrent requests")
    void shouldMeetLatencySlaForOneHundredConcurrentRequests() {
        assertPerformanceSmoke(100);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification meets latency SLA for 500 concurrent requests")
    void shouldMeetLatencySlaForFiveHundredConcurrentRequests() {
        assertPerformanceSmoke(500);
    }

    private void assertPerformanceSmoke(int concurrency) {
        ConcurrentTokenVerificationRunner.Result result =
                new ConcurrentTokenVerificationRunner(client)
                        .runValidTokenLoad(tokenFactory.validToken(), concurrency);

        Allure.addAttachment(concurrency + " request performance smoke", "text/plain", result.summary(), ".txt");

        assertEquals(0, result.serverErrors(), result.summary());
        assertTrue(result.errorRate() <= tokenConfig.errorRateThreshold(),
                "Error rate exceeded threshold. " + result.summary());
        assertTrue(result.p95Ms() <= tokenConfig.p95ThresholdMs(),
                "P95 exceeded threshold " + tokenConfig.p95ThresholdMs() + "ms. " + result.summary());
        assertTrue(result.p99Ms() <= tokenConfig.p99ThresholdMs(),
                "P99 exceeded threshold " + tokenConfig.p99ThresholdMs() + "ms. " + result.summary());
    }
}
