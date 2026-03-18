package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.config.ConfigLoader;

import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.List;

import static io.restassured.RestAssured.given;

@Epic("Integration Tests")
@Feature("Smove Workout Backward Compatibility")
@Tag("smove_flow")
public class SmoveWorkoutBackwardCompatibilityTest {

    private static final String BASE_URL_MGMT = ConfigLoader.getInstance().getProperty("workout.base.url");
    private static final String BASE_URL_BEACON = ConfigLoader.getInstance().getProperty("workout.beacon.base.url");

    // Common Headers for STLIOS
    private Map<String, String> getStliosHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("identifier", "Asia/Kolkata");
        headers.put("x-api-key", "Dx6hs8uhnaxXDz8V5j2h7DxsgkD9EFt6Zj4ZUA2ymn3rXyg6kJbYw7drvjV2");
        headers.put("x-device-type", "iphone");
        headers.put("Content-Type", "application/json");
        headers.put("abbreviation", "GMT+5:30");
        headers.put("x-stl-client", "STLIOS");
        headers.put("x-stl-appversion", "4.3.3 (696)");
        headers.put("x-stl-devicemodel", "iPhone 14");
        headers.put("x-stl-osversion", "26.2");
        headers.put("Accept-Language", "en");
        headers.put("x-stl-os", "iOS");
        headers.put("Accept", "application/json");
        headers.put("x-device-model", "26.2");
        headers.put("offset", "19800");
        headers.put("x-app-version", "4.3.3 (696)");
        if (token != null) {
            headers.put("Authorization", "Bearer " + token);
        }
        return headers;
    }

    private boolean validateResponse(Response response, String apiName) {
        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);
        if (statusCode != 200) {
            String errorBody = response.getBody().asString();
            System.out.println("ERROR: " + apiName + " failed. Body: " + errorBody);
            throw new AssertionError(apiName + " failed with status " + statusCode + ". Body: " + errorBody);
        }
        return true;
    }

    @Test
    @Story("Smove Workout Flow - STLIOS")
    @Description("Verifies backward compatibility for Smove workout flow using STLIOS client headers.")
    public void testSmoveWorkoutFlow_STLIOS() {
        // 1. Login
        AuthClient authClient = new AuthClient();

        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest myLoginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        Response loginResponse = authClient.login(myLoginReq);
        if (!validateResponse(loginResponse, "Login"))
            return;
        String token = loginResponse.jsonPath().getString("data.token");

        Map<String, String> headers = getStliosHeaders(token);

        // 2. Start Workout
        Response startResponse = given()
                .headers(headers)
                .contentType(io.restassured.http.ContentType.JSON)
                .body("{\"workout\": {\"id\": 241}, \"connectedEquipmentModel\": \"FS-7F8A77\"}")
                .post(BASE_URL_MGMT + "/api/mobile/smove/workout/start");

        if (!validateResponse(startResponse, "Start Workout"))
            return;

        int workoutHistoryId = startResponse.jsonPath().getInt("data.id");
        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        System.out.println("Smove Workout Started - ID: " + workoutHistoryId + ", SessionID: " + sessionId);

        // 3. Send Session Data - 15 Minutes Simulation
        // 15 minutes = 900 seconds. Interval = 5 seconds.
        int durationSeconds = 900;
        int interval = 5;

        double currentDistance = 0.0;
        double currentCalories = 0.0;
        double currentPower = 0.0;
        double currentSpeed = 1.0;
        double currentBpm = 80.0;
        int currentSteps = 0;
        int incline = 0;

        for (int elapsedTime = 0; elapsedTime <= durationSeconds; elapsedTime += interval) {

            // Increment metrics
            currentDistance += 0.005; // ~0.005 km per 5 sec
            currentCalories += 0.5; // ~0.5 cal per 5 sec
            currentPower += 0.1; // Increasing power
            currentSpeed += 0.05; // Increasing speed
            currentBpm += 0.2; // Increasing heart rate
            currentSteps += 5; // Increasing steps
            incline += 1; // Increasing incline

            Map<String, Object> dataPacket = Map.of(
                    "distance", currentDistance,
                    "powerConsumption", currentPower,
                    "calories", currentCalories,
                    "incline", incline,
                    "finish", false,
                    "speed", currentSpeed,
                    "elapsedTime", elapsedTime,
                    "bpm", currentBpm,
                    "steps", currentSteps);

            Map<String, Object> bodyMap = Map.of(
                    "moveHistoryData", List.of(dataPacket),
                    "hrmConnected", false,
                    "activity", "WALKING");

            Response sessionResponse = given()
                    .headers(headers)
                    .contentType(io.restassured.http.ContentType.JSON)
                    .body(bodyMap)
                    .post(BASE_URL_BEACON + "/api/smove/v1/workout/data/" + sessionId);

            if (!validateResponse(sessionResponse, "Send Session Data (" + elapsedTime + "s)"))
                return;

            try {
                Thread.sleep(50); // Speed up execution (50ms per 5s interval -> ~9s total)
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        // Send Finish Packet with 0 values
        Map<String, Object> finishDataPacket = Map.of(
                "distance", 0.0,
                "powerConsumption", 0.0,
                "calories", 0.0,
                "incline", 0,
                "finish", true,
                "speed", 0.0,
                "elapsedTime", durationSeconds,
                "bpm", 0.0,
                "steps", 0);

        Map<String, Object> finishBodyMap = Map.of(
                "moveHistoryData", List.of(finishDataPacket),
                "hrmConnected", false,
                "activity", "WALKING");

        Response finishSessionResponse = given()
                .headers(headers)
                .contentType(io.restassured.http.ContentType.JSON)
                .body(finishBodyMap)
                .post(BASE_URL_BEACON + "/api/smove/v1/workout/data/" + sessionId);

        if (!validateResponse(finishSessionResponse, "Send Finish Session Data"))
            return;

        // 4. Finish Workout (Implicitly via Finish API or just getting history?)
        // The prompt says "then on clicking finish below API is triggered" -> GET
        // history/id?
        // Wait, normally GET history doesn't finish it.
        // But the prompt listing shows:
        // 1. Session Data
        // 2. GET .../workout/history/37245 (Response: "finished": false)
        // 3. POST .../workout/finish/sessionId
        // 4. PATCH .../quit-feedback
        // 5. GET .../workout/summary

        // Step 4a: Get History (Before Finish)
        Response historyResponse = given()
                .headers(headers)
                .get(BASE_URL_MGMT + "/api/mobile/workout/history/" + workoutHistoryId);

        if (!validateResponse(historyResponse, "Get History (Active)"))
            return;
        // Verify it is active?
        // boolean finished = historyResponse.jsonPath().getBoolean("data.finished"); //
        // false

        // Step 4b: Finish Workout
        Response finishResponse = given()
                .headers(headers)
                .post(BASE_URL_MGMT + "/api/mobile/smove/workout/finish/" + sessionId);

        if (!validateResponse(finishResponse, "Finish Workout"))
            return;

        // 5. Quit Feedback
        Map<String, String> feedbackBody = Map.of(
                "quitFeedbackReason", "",
                "quitFeedback", "NOT_INTERESTED");
        Response feedbackResponse = given()
                .headers(headers)
                .body(feedbackBody)
                .patch(BASE_URL_MGMT + "/api/mobile/smove/workout-history/" + workoutHistoryId + "/quit-feedback");

        if (!validateResponse(feedbackResponse, "Quit Feedback"))
            return;

        // 6. Get Workout Summary
        Response summaryResponse = given()
                .headers(headers)
                .get(BASE_URL_MGMT + "/api/mobile/smove/workout/summary/" + workoutHistoryId);

        if (!validateResponse(summaryResponse, "Get Summary"))
            return;

        System.out.println("Smove Workout Flow Verified Successfully!");
    }
}
