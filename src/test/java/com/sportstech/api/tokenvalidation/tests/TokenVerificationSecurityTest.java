package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.assertion.TokenVerificationAssertions;
import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import com.sportstech.api.tokenvalidation.factory.JwtTamperer;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.TraceIdUtils;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Token Verification Migration")
@Feature("Security Negative Validation")
@Tag("token-security")
@Tag("token-regression")
class TokenVerificationSecurityTest extends TokenValidationTestBase {

    private final TokenVerificationClient client = TokenVerificationClient.newWebMvc();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireNewServiceConfigured();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Token verification rejects JWT none algorithm")
    void shouldRejectNoneAlgorithmJwt() {
        String token = tokenFactory.noneAlgorithmToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Token verification rejects algorithm confusion attack")
    void shouldRejectAlgorithmConfusionAttack() {
        String token = tokenFactory.algorithmConfusionToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects invalid kid")
    void shouldRejectInvalidKidToken() {
        String token = tokenFactory.invalidKidToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects Authorization header injection")
    void shouldRejectAuthorizationHeaderInjection() {
        String token = tokenFactory.validToken();
        try {
            Response response = client.verifyWithAuthorization(
                    JwtTamperer.headerInjectionValue(token), TraceIdUtils.newTraceId());
            TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().toLowerCase().contains("header"),
                    "Client-side header validation rejected the injection before it reached the service");
        }
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Token verification rejects role escalation attempt")
    void shouldRejectRoleEscalationAttempt() {
        String token = tokenFactory.roleEscalationToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects scope manipulation")
    void shouldRejectScopeManipulation() {
        String token = tokenFactory.scopeManipulationToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Token verification handles large token payload safely")
    void shouldRejectLargeTokenPayloadSafely() {
        String token = tokenFactory.largePayloadToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertNoServerError(response);
        TokenVerificationAssertions.assertNoSensitiveTokenLeakage(response, token);
        assertTrue(response.statusCode() == 400 || response.statusCode() == 401 || response.statusCode() == 413,
                "Large payload should be rejected with 400/401/413, actual=" + response.statusCode());
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Token verification rejects special characters in Authorization header")
    void shouldRejectSpecialCharactersInAuthorizationHeader() {
        try {
            Response response = client.verifyWithAuthorization(
                    JwtTamperer.specialCharacterAuthorizationValue(), TraceIdUtils.newTraceId());
            TokenVerificationAssertions.assertNoServerError(response);
            assertTrue(response.statusCode() == 400 || response.statusCode() == 401,
                    "Special characters should be rejected with 400/401, actual=" + response.statusCode());
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().toLowerCase().contains("header"),
                    "Client-side header validation rejected unsafe characters before they reached the service");
        }
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification response does not leak sensitive token")
    void shouldNotLeakFullTokenInResponseBody() {
        String token = tokenFactory.invalidSignatureToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertNoSensitiveTokenLeakage(response, token);
    }
}
