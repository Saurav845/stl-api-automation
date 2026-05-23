package com.sportstech.api.tokenvalidation.tests;

import com.sportstech.api.tokenvalidation.assertion.ContractAssertions;
import com.sportstech.api.tokenvalidation.client.ContractParityClient;
import com.sportstech.api.tokenvalidation.factory.JwtTokenFactory;
import com.sportstech.api.tokenvalidation.utils.TraceIdUtils;
import io.qameta.allure.*;
import org.junit.jupiter.api.*;

@Epic("Token Verification Migration")
@Feature("WebFlux to WebMVC Contract Parity")
@Tag("token-contract")
@Tag("token-regression")
class TokenVerificationContractParityTest extends TokenValidationTestBase {

    private final ContractParityClient parityClient = new ContractParityClient();
    private final JwtTokenFactory tokenFactory = new JwtTokenFactory();

    @BeforeEach
    void requireConfiguration() {
        requireContractParityConfigured();
    }

    @Test
    @Severity(SeverityLevel.BLOCKER)
    @DisplayName("Old WebFlux and new WebMVC responses match for valid token")
    void shouldMatchValidTokenResponseContract() {
        assertParity(tokenFactory.validToken());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for expired token")
    void shouldMatchExpiredTokenResponseContract() {
        assertParity(tokenFactory.expiredToken());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for invalid signature")
    void shouldMatchInvalidSignatureResponseContract() {
        assertParity(tokenFactory.invalidSignatureToken());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for malformed token")
    void shouldMatchMalformedTokenResponseContract() {
        assertParity(tokenFactory.malformedToken());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for missing Authorization header")
    void shouldMatchMissingAuthorizationResponseContract() {
        String traceId = TraceIdUtils.newTraceId();
        ContractParityClient.ResponsePair pair = parityClient.verifyWithoutAuthorization(traceId);

        ContractAssertions.assertParity(pair.oldWebFluxResponse(), pair.newWebMvcResponse(),
                tokenConfig.traceHeaderName(), tokenConfig.spanHeaderName());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for wrong issuer")
    void shouldMatchWrongIssuerResponseContract() {
        assertParity(tokenFactory.wrongIssuerToken());
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @DisplayName("Old WebFlux and new WebMVC responses match for wrong audience")
    void shouldMatchWrongAudienceResponseContract() {
        assertParity(tokenFactory.wrongAudienceToken());
    }

    private void assertParity(String token) {
        String traceId = TraceIdUtils.newTraceId();
        ContractParityClient.ResponsePair pair = parityClient.verifyBearerToken(token, traceId);

        ContractAssertions.assertParity(pair.oldWebFluxResponse(), pair.newWebMvcResponse(),
                tokenConfig.traceHeaderName(), tokenConfig.spanHeaderName());
    }
}
