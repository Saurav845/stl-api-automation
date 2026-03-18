package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Workout Management")
@Feature("Active Workouts")
public class GetAllActiveWorkoutsTest {

    private boolean validateResponse(Response response, String apiName) {
        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);
        if (statusCode != 200) {
            System.out.println("ERROR: " + apiName + " failed. Body: " + response.getBody().asString());
            return false;
        }
        return true;
    }

    @Test
    @Story("User can successfully get all active workouts")
    @Description("Verifies the API that returns a list of all active workouts with specific query params.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("qa-team")
    @Tag("get_active_workouts")
    public void testGetAllActiveWorkouts() {
        // 1. Login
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
        assertTrue(validateResponse(loginResponse, "Login"), "Login failed");

        String token = loginResponse.jsonPath().getString("data.token");
        assertNotNull(token, "Token should not be null");

        // 2. Get All Active Workouts
        WorkoutClient workoutClient = new WorkoutClient();
        
        int page = 0;
        int size = 10;
        String search = "published=in=(true,false);type=in=(NORMAL,LANDSCAPE,GYM);status==ACTIVE";
        String sort = "createdDate,desc";
        
        Response getWorkoutsResponse = workoutClient.getAllActiveWorkouts(page, size, search, sort, token);
        
        // Assertions
        assertTrue(validateResponse(getWorkoutsResponse, "Get All Active Workouts"), "API call failed");
        assertEquals(200, getWorkoutsResponse.jsonPath().getInt("status"), "Status code should be 200 in response body");
        assertNotNull(getWorkoutsResponse.jsonPath().getList("data.content"), "Content list should not be null");
    }
}
