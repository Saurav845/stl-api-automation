package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.ChallengeClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Challenge Management")
@Feature("Challenge Goals Validation")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class ChallengeGoalsValidationTest {

    private String token;
    private ChallengeClient challengeClient;

    @BeforeAll
    public void setup() {
        AuthClient authClient = new AuthClient();
        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        Response loginResponse = authClient.login(loginReq);
        assertEquals(200, loginResponse.statusCode(), "Login should be successful");

        token = loginResponse.jsonPath().getString("data.token");
        assertNotNull(token, "Token should not be null");

        challengeClient = new ChallengeClient();
    }

    @Test
    @Story("Validate Challenge Goals and Completion Status")
    @Description("Verifies the currentGoalProgress dynamically equals the goal amount and it is COMPLETED from the GET mobile challenges API.")
    @Tag("challenges")
    public void testChallengeGoalsAndStatus() {
        Response response = challengeClient.getActiveChallenges(token);

        assertEquals(200, response.statusCode(), "API should return status code 200");
        assertEquals("Successful", response.jsonPath().getString("message"), "Success message should match");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");

        List<Map<String, Object>> contentList = response.jsonPath().getList("data.content");
        assertNotNull(contentList, "Content list should not be null");
        assertTrue(contentList.size() > 0, "No challenges returned");

        boolean challengeFound = false;

        for (Map<String, Object> challenge : contentList) {
            List<Map<String, Object>> goals = (List<Map<String, Object>>) challenge.get("goals");
            
            // Check if this challenge has goals to validate
            if (goals != null && !goals.isEmpty()) {
                challengeFound = true;
                for (Map<String, Object> goalData : goals) {
                    Integer expectedGoalProgress = (Integer) goalData.get("goal");
                    Integer currentGoalProgress = (Integer) goalData.get("currentGoalProgress");
                    
                    assertNotNull(expectedGoalProgress, "Goal amount should not be null");
                    assertNotNull(currentGoalProgress, "Current goal progress should not be null");

                    // Validate currentGoalProgress dynamically based on the goals for particular challenge
                    assertEquals(expectedGoalProgress, currentGoalProgress, "currentGoalProgress should be equal to the dynamic goal amount (e.g. 2)");

                    // Validate status is COMPLETED (Mapped to 'completed' boolean field inside goals or checking 'status' if applicable)
                    Object isCompletedObj = goalData.get("completed");
                    assertNotNull(isCompletedObj, "Completed field should not be null");
                    assertTrue(Boolean.TRUE.equals(isCompletedObj), "Status should be COMPLETED (completed=true)");
                }
            }
        }
        
        System.out.println("Successfully validated currentGoalProgress and COMPLETION status for challenges.");
    }
}
