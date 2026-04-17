package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Workout Management")
@Feature("Workout History")
public class GetWorkoutHistoryTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can retrieve all their workout history")
    @Description("Verifies the GET workout history API returns successfully")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @Tag("workout_history")
    public void testGetAllWorkoutHistory() {
        long from = 1774204200L;
        long to = 1774338864L;
        int page = 0;
        int size = 25;
        String sort = "id,DESC";

        Response response = workoutClient.getAllWorkoutHistory(from, to, page, size, sort, token);

        assertEquals(200, response.statusCode(), "API should return 200 OK");
        
        String msg = response.jsonPath().getString("message");
        assertEquals("Successful", msg, "Message should be Successful");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");
        assertNotNull(response.jsonPath().get("data.history.content"), "Content array should not be null");
    }
}
