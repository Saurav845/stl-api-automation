package com.sportstech.api.tests.demo;

import com.sportstech.api.addon.healing.report.ExecutiveSummaryGenerator;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

/**
 * Demonstrates the LLM-assisted self-healing module in action.
 * Run this test with `-Dhealing.enabled=true` system property.
 */
@ExtendWith(ExecutiveSummaryGenerator.class)
public class HealingDemoTest {

    @BeforeAll
    public static void setup() {
        RestAssured.baseURI = "https://jsonplaceholder.typicode.com";
        // Override property programmatically for the sake of Demo (normally loaded via
        // Maven/CI)
        System.setProperty("healing.enabled", "true");
        System.setProperty("healing.persistence-enabled", "false");
    }

    @Test
    public void testMockContractDrift_HealedAutomatically() {
        // Scenario:
        // We call a public API that returns {"userId": 1, "id": 1, ... }
        // BUT we intentionally write an assertion expecting the field to be `user_id`
        // (simulated drift).
        // The healing engine will kick in, detect it's missing, try deterministic
        // matching,
        // and safely rewrite the assertion at runtime to path `userId`.

        System.out.println("--- Starting Demo Test ---");
        System.out.println("Intentional Assertion on broken JSON Path: 'user_id'");

        given()
                .contentType(ContentType.JSON)
                .when()
                .get("/todos/1")
                .then()
                .statusCode(200)
                // DELIBERATE FAILURE: Expecting user_id but the payload actually has userId
                .body("user_id", equalTo(1));

        System.out.println("--- Demo Test Finished Successfully (HEALED) ---");
    }

    @AfterAll
    public static void tearDown() {
        System.clearProperty("healing.enabled");
        System.clearProperty("healing.persistence-enabled");
    }
}
