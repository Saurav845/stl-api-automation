package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.assertion.TokenVerificationAssertions;
import com.sportstech.api.tokenvalidation.client.TokenVerificationClient;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.TraceIdUtils;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Epic("Token Verification Migration")
@Feature("Functional API Regression")
@Tag("token-functional")
@Tag("token-regression")
class TokenVerificationFunctionalTest extends TokenValidationTestBase {

    private final TokenVerificationClient client = TokenVerificationClient.newWebMvc();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireNewServiceConfigured();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Token verification accepts a valid JWT")
    void shouldVerifyValidJwtToken() {
        String token = tokenFactory.validToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAccepted(response, tokenConfig.expectedValidStatus());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects an expired JWT")
    void shouldRejectExpiredToken() {
        String token = tokenFactory.expiredToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a JWT with invalid signature")
    void shouldRejectInvalidSignatureToken() {
        String token = tokenFactory.invalidSignatureToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a malformed token")
    void shouldRejectMalformedToken() {
        String token = tokenFactory.malformedToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects missing Authorization header")
    void shouldRejectMissingAuthorizationHeader() {
        Response response = client.verifyWithoutAuthorization(TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), null);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects an empty Bearer token")
    void shouldRejectEmptyBearerToken() {
        Response response = client.verifyWithAuthorization("Bearer ", TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), null);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a revoked or blacklisted token when supported")
    void shouldRejectRevokedTokenWhenSupported() {
        assumeTrue(tokenConfig.revokedTokenEnabled(), "Revocation validation is disabled for this environment.");
        String token = tokenFactory.revokedToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a token with wrong issuer")
    void shouldRejectWrongIssuerToken() {
        String token = tokenFactory.wrongIssuerToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a token with wrong audience")
    void shouldRejectWrongAudienceToken() {
        String token = tokenFactory.wrongAudienceToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects invalid scope or role")
    void shouldRejectInvalidScopeOrRoleToken() {
        String token = tokenFactory.invalidScopeToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationDenied(response, tokenConfig.expectedAuthzFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects tampered claims")
    void shouldRejectTamperedClaimsToken() {
        String token = tokenFactory.tamperedClaimsToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects an unsupported JWT algorithm")
    void shouldRejectUnsupportedAlgorithmToken() {
        String token = tokenFactory.unsupportedAlgorithmToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a future issued-at token")
    void shouldRejectFutureIssuedAtToken() {
        String token = tokenFactory.futureIssuedAtToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Token verification rejects a token missing mandatory claims")
    void shouldRejectTokenMissingMandatoryClaims() {
        String token = tokenFactory.missingMandatoryClaimsToken();
        Response response = client.verifyBearerToken(token, TraceIdUtils.newTraceId());

        TokenVerificationAssertions.assertAuthorizationRejected(response, tokenConfig.expectedAuthFailureStatus(), token);
    }
}
