package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.config.ConfigLoader;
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
public class AuthTests {

        private final AuthClient authClient = new AuthClient();
        private final int P95_THRESHOLD = Integer.parseInt(ConfigLoader.getInstance().getProperty("p95.threshold.ms"));

        @Test
        @Tag("contract")
        @Severity(SeverityLevel.CRITICAL)
        @Description("Verify that the Login API response matches the defined JSON schema.")
        @DisplayName("Verify Login API Contract")
        void testLoginContract() {
                String email = ConfigLoader.getInstance().getProperty("test.user.email");
                String password = ConfigLoader.getInstance().getProperty("test.user.password");

                LoginRequest body = LoginRequest.builder()
                                .email(email)
                                .password(password)
                                .signUpType("EMAIL")
                                .authMethod("PASSWORD")
                                .build();

                authClient.login(body)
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
                List<Long> latencies = new ArrayList<>();
                String email = ConfigLoader.getInstance().getProperty("test.user.email");
                String password = ConfigLoader.getInstance().getProperty("test.user.password");

                LoginRequest body = LoginRequest.builder()
                                .email(email)
                                .password(password)
                                .signUpType("EMAIL")
                                .authMethod("PASSWORD")
                                .build();

                // Warm up / Iterative calls
                for (int i = 0; i < 20; i++) {
                        latencies.add(authClient.login(body).time());
                }

                long p95 = LatencyMonitor.calculateP95(latencies);

                // Add result to Allure Report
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
                String email = ConfigLoader.getInstance().getProperty("test.user.email");

                LoginRequest body = LoginRequest.builder()
                                .email(email)
                                .password("Test@321")
                                .signUpType("EMAIL")
                                .authMethod("PASSWORD")
                                .build();

                authClient.login(body)
                                .then()
                                .statusCode(anyOf(is(400), is(401))) // Correctly handles both common error codes
                                .body("message", notNullValue());
        }
}