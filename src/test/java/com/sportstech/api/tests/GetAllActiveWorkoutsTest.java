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
@Feature("Active Workouts")
public class GetAllActiveWorkoutsTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can successfully get all active workouts")
    @Description("Verifies the API that returns a list of all active workouts with specific query params.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    @Tag("get_active_workouts")
    public void testGetAllActiveWorkouts() {
        String search = "published=in=(true,false);type=in=(NORMAL,LANDSCAPE,GYM);status==ACTIVE";

        Response response = workoutClient.getAllActiveWorkouts(0, 10, search, "createdDate,desc", token);

        assertEquals(200, response.statusCode(),
                "Get All Active Workouts failed — " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"), "Status code in response body should be 200");
        assertNotNull(response.jsonPath().getList("data.content"), "Content list should not be null");
    }
}
