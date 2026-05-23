package com.sportstech.api.tokenvalidation.assertion;

import com.sportstech.api.tokenvalidation.utils.TokenLogSanitizer;
import io.restassured.response.Response;

import static org.junit.jupiter.api.Assertions.*;

public final class TokenVerificationAssertions {

    private TokenVerificationAssertions() {
    }

    public static void assertAccepted(Response response, int expectedStatus) {
        assertEquals(expectedStatus, response.statusCode(), response.body().asString());
        assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
                "Valid token verification should return a 2xx status");
        assertNoSensitiveTokenLeakage(response, null);
    }

    public static void assertRejected(Response response, int expectedStatus, String token) {
        assertEquals(expectedStatus, response.statusCode(), response.body().asString());
        assertTrue(response.statusCode() == 400 || response.statusCode() == 401 || response.statusCode() == 403,
                "Rejected token should fail with 400/401/403, actual=" + response.statusCode());
        assertNoServerError(response);
        assertNoSensitiveTokenLeakage(response, token);
    }

    public static void assertAuthorizationRejected(Response response, int authFailureStatus, String token) {
        assertTrue(response.statusCode() == 400 || response.statusCode() == authFailureStatus,
                "Authorization failure should return 400 or " + authFailureStatus
                        + ", actual=" + response.statusCode() + ", body=" + response.body().asString());
        assertNoServerError(response);
        assertNoSensitiveTokenLeakage(response, token);
    }

    public static void assertAuthorizationDenied(Response response, int authzFailureStatus, String token) {
        assertTrue(response.statusCode() == 401 || response.statusCode() == authzFailureStatus,
                "Authorization denial should return 401 or " + authzFailureStatus
                        + ", actual=" + response.statusCode() + ", body=" + response.body().asString());
        assertNoServerError(response);
        assertNoSensitiveTokenLeakage(response, token);
    }

    public static void assertNoServerError(Response response) {
        assertTrue(response.statusCode() < 500,
                "Token verification must not produce 5xx. Status=" + response.statusCode()
                        + ", body=" + TokenLogSanitizer.redact(response.body().asString()));
    }

    public static void assertNoSensitiveTokenLeakage(Response response, String token) {
        String body = response.body().asString();
        if (token != null && !token.isBlank()) {
            assertFalse(body.contains(token), "Response body must not contain the full JWT");
        }
        assertEquals(TokenLogSanitizer.redact(body), body,
                "Response body appears to contain a JWT-like value");
    }
}
