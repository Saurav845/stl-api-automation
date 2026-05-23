package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.assertion.TokenVerificationAssertions;
import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.ConcurrentTokenVerificationRunner;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.junit.jupiter.api.Assertions.*;

@Epic("Token Verification Migration")
@Feature("Virtual Thread and WebMVC Migration Validation")
@Tag("token-concurrency")
@Tag("token-regression")
class TokenVerificationConcurrencyTest extends TokenValidationTestBase {

    private final TokenVerificationClient client = TokenVerificationClient.newWebMvc();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireNewServiceConfigured();
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification health endpoint is available")
    void shouldExposeHealthyServiceStatus() {
        Response response = client.health();

        assumeTrue(response.statusCode() != 404, "Health endpoint is not exposed in this environment.");
        TokenVerificationAssertions.assertNoServerError(response);
        assertTrue(response.statusCode() == 200 || response.statusCode() == 204,
                "Health endpoint should return 200/204, actual=" + response.statusCode());
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Token verification actuator info exposes migration configuration when available")
    void shouldExposeInfoEndpointWhenAvailable() {
        Response response = client.info();

        assumeTrue(response.statusCode() != 404, "Info endpoint is not exposed in this environment.");
        TokenVerificationAssertions.assertNoServerError(response);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification request executes on virtual thread when test endpoint is available")
    void shouldExposeVirtualThreadExecutionWhenAvailable() {
        assumeTrue(tokenConfig.virtualThreadCheckEnabled(),
                "Virtual thread endpoint validation is disabled for this environment.");
        Response response = client.threadInfo();

        assumeTrue(response.statusCode() != 404, "Thread info endpoint is not exposed in this environment.");
        response.then().statusCode(200);
        assertTrue(response.body().asString().contains("true"),
                "Thread info response should expose virtual=true when virtual threads are enabled");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification handles 100 parallel valid requests without 5xx")
    void shouldHandleParallelRequestsWithoutServerErrors() {
        ConcurrentTokenVerificationRunner.Result result =
                new ConcurrentTokenVerificationRunner(client)
                        .runValidTokenLoad(tokenFactory.validToken(), 100);

        Allure.addAttachment("100 request concurrency result", "text/plain", result.summary(), ".txt");
        assertEquals(100, result.completedRequests() + result.exceptions(),
                "All submitted requests should complete or report an exception");
        assertEquals(0, result.serverErrors(), result.summary());
        assertEquals(0, result.exceptions(), result.summary());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification timeout behavior is deterministic")
    void shouldReturnDeterministicTimeoutOrAuthResponse() {
        Response response = client.verifyBearerToken(tokenFactory.validToken(),
                "timeout-validation-" + System.nanoTime());

        TokenVerificationAssertions.assertNoServerError(response);
        assertTrue(response.time() <= tokenConfig.timeout().toMillis() + 1000,
                "Request exceeded configured timeout budget. durationMs=" + response.time());
    }
}
