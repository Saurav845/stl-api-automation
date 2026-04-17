package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.utils.LatencyMonitor;
import io.qameta.allure.*;
import io.restassured.module.jsv.JsonSchemaValidator;
import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Authentication Service")
@Feature("Login Flow")
@Tag("auth")
public class AuthTests extends BaseApiTest {

    private final AuthClient authClient = new AuthClient();
    private final int P95_THRESHOLD = Integer.parseInt(CONFIG.getProperty("p95.threshold.ms"));

    // Cached credentials — read once, reused across all tests in this class
    private final String testEmail    = CONFIG.getProperty("test.user.email");
    private final String testPassword = CONFIG.getProperty("test.user.password");

    /** Builds a valid login request using the configured test-user credentials. */
    private LoginRequest validLoginRequest() {
        return LoginRequest.builder()
                .email(testEmail)
                .password(testPassword)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();
    }

    @Test
    @Tag("contract")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that the Login API response matches the defined JSON schema.")
    @DisplayName("Verify Login API Contract")
    void testLoginContract() {
        authClient.login(validLoginRequest())
                .then()
                .statusCode(200)
                .body(JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/login-schema.json"));
    }

    @Test
    @Tag("perf")
    @Severity(SeverityLevel.NORMAL)
    @Description("Run login 20 times and verify that the 95th percentile latency is within limits.")
    @DisplayName("Verify P95 Latency for Login")
    void testLoginLatencyP95() {
        LoginRequest body = validLoginRequest();
        List<Long> latencies = new ArrayList<>();

        for (int i = 0; i < 20; i++) {
            latencies.add(authClient.login(body).time());
        }

        long p95 = LatencyMonitor.calculateP95(latencies);
        Allure.addAttachment("P95 Latency Result", p95 + " ms");

        assertTrue(p95 < P95_THRESHOLD,
                String.format("P95 Latency %dms exceeded threshold %dms", p95, P95_THRESHOLD));
    }

    @Test
    @Tag("negative")
    @Severity(SeverityLevel.MINOR)
    @Description("Verify that login fails with a 400/401 error when using invalid credentials.")
    @DisplayName("Login fails with invalid password")
    void testLoginInvalidCreds() {
        LoginRequest body = LoginRequest.builder()
                .email(testEmail)
                .password("Test@321")
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        authClient.login(body)
                .then()
                .statusCode(anyOf(is(400), is(401)))
                .body("message", notNullValue());
    }
}
