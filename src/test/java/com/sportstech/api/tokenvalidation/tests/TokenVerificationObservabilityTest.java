package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.assertion.ObservabilityAssertions;
import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.TraceIdUtils;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Epic("Token Verification Migration")
@Feature("Observability Validation")
@Tag("token-observability")
@Tag("token-regression")
class TokenVerificationObservabilityTest extends TokenValidationTestBase {

    private final TokenVerificationClient client = TokenVerificationClient.newWebMvc();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireObservabilityConfigured();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification generates trace id when absent")
    void shouldGenerateTraceIdWhenAbsent() {
        Response response = client.verifyBearerToken(tokenFactory.validToken(), null);

        ObservabilityAssertions.assertTraceGenerated(response, tokenConfig.traceHeaderName());
        ObservabilityAssertions.assertSpanBehaviorIfPresent(response, tokenConfig.spanHeaderName());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification preserves supplied trace id")
    void shouldPreserveSuppliedTraceId() {
        String traceId = TraceIdUtils.newTraceId();
        Response response = client.verifyBearerToken(tokenFactory.validToken(), traceId);

        ObservabilityAssertions.assertTracePreserved(response, tokenConfig.traceHeaderName(), traceId);
        ObservabilityAssertions.assertSpanBehaviorIfPresent(response, tokenConfig.spanHeaderName());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification response does not expose full JWT")
    void shouldNotExposeFullJwtInObservableResponse() {
        String token = tokenFactory.invalidSignatureToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        ObservabilityAssertions.assertNoTokenLeakage(response, token);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Token verification metrics expose success failure or latency counters")
    void shouldExposeTokenVerificationMetricsWhenAvailable() {
        assumeTrue(tokenConfig.metricsEnabled(), "Metrics endpoint validation is disabled for this environment.");
        Response response = client.metrics();

        assumeTrue(response.statusCode() != 404, "Metrics endpoint is not exposed in this environment.");
        response.then().statusCode(200);
        ObservabilityAssertions.assertMetricsContainTokenOrHttpServerCounters(response);
    }
}
