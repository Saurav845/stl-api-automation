package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.ChallengeClient;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Challenge Management")
@Feature("Active Challenges")
public class GetActiveChallengesTest extends BaseApiTest {

    private ChallengeClient challengeClient;

    @BeforeAll
    public void setup() {
        challengeClient = new ChallengeClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can retrieve a list of active challenges and validate goals")
    @Description("Verifies the GET /api/mobile/stl-challenge endpoint.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @Tag("challenges")
    public void testGetActiveChallenges() {
        Response response = challengeClient.getActiveChallenges(token);

        assertEquals(200, response.statusCode(),
                "Get Active Challenges failed — " + response.body().asString());

        List<Map<String, Object>> challenges = response.jsonPath().getList("data.content");
        assertNotNull(challenges, "Challenges list should not be null");

        for (Map<String, Object> challenge : challenges) {
            assertNotNull(challenge.get("id"), "Challenge ID should not be null");
            assertNotNull(challenge.get("name"), "Challenge name should not be null");
        }
    }
}
