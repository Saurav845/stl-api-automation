package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.config.ConfigLoader;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Integration Tests")
@Feature("Smove Workout Backward Compatibility")
@Tag("smove_flow")
public class SmoveWorkoutBackwardCompatibilityTest extends BaseApiTest {

    private static final String BASE_URL_MGMT   = ConfigLoader.getInstance().getProperty("workout.base.url");
    private static final String BASE_URL_BEACON = ConfigLoader.getInstance().getProperty("workout.beacon.base.url");

    @BeforeAll
    public void setup() {
        loginWithDefaultUser("STLIOS");
    }

    /**
     * Builds the full STLIOS device-specific header map required for backward-compatibility
     * endpoints that validate client headers beyond the standard x-api-key / x-stl-client.
     */
    private Map<String, String> stliosHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("identifier", "Asia/Kolkata");
        headers.put("x-api-key", CONFIG.getProperty("api.key"));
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
        headers.put("Authorization", "Bearer " + token);
        return headers;
    }

    @Test
    @Story("Smove Workout Flow - STLIOS")
    @Description("Verifies backward compatibility for Smove workout flow using STLIOS client headers.")
    public void testSmoveWorkoutFlow_STLIOS() {
        Map<String, String> headers = stliosHeaders();

        // Start Workout
        Response startResponse = given()
                .headers(headers).contentType(ContentType.JSON)
                .body("{\"workout\": {\"id\": 241}, \"connectedEquipmentModel\": \"FS-7F8A77\"}")
                .post(BASE_URL_MGMT + "/api/mobile/smove/workout/start");

        assertEquals(200, startResponse.statusCode(),
                "Start Workout failed — " + startResponse.body().asString());

        int workoutHistoryId = startResponse.jsonPath().getInt("data.id");
        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        assertNotNull(sessionId, "Session ID must not be null");

        // Send Session Data — 15-minute simulation
        int durationSec = 900;
        double currentDistance = 0.0, currentCalories = 0.0, currentPower = 0.0;
        double currentSpeed = 1.0, currentBpm = 80.0;
        int currentSteps = 0, incline = 0;

        for (int elapsed = 0; elapsed <= durationSec; elapsed += 5) {
            currentDistance += 0.005;
            currentCalories += 0.5;
            currentPower += 0.1;
            currentSpeed += 0.05;
            currentBpm += 0.2;
            currentSteps += 5;
            incline += 1;

            Map<String, Object> dataPacket = Map.of(
                    "distance", currentDistance, "powerConsumption", currentPower,
                    "calories", currentCalories, "incline", incline,
                    "finish", false, "speed", currentSpeed,
                    "elapsedTime", elapsed, "bpm", currentBpm, "steps", currentSteps);

            String currentActivity = currentSpeed > 6.5 ? "RUNNING" : "WALKING";

            Response sessionResponse = given()
                    .headers(headers).contentType(ContentType.JSON)
                    .body(Map.of("moveHistoryData", List.of(dataPacket), "hrmConnected", false, "activity", currentActivity))
                    .post(BASE_URL_BEACON + "/api/smove/v1/workout/data/" + sessionId);

            assertEquals(200, sessionResponse.statusCode(),
                    "Send Session Data failed at " + elapsed + "s — " + sessionResponse.body().asString());

            try { Thread.sleep(50); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }

        // Send Finish Packet
        Map<String, Object> finishPacket = Map.of(
                "distance", 0.0, "powerConsumption", 0.0, "calories", 0.0,
                "incline", 0, "finish", true, "speed", 0.0,
                "elapsedTime", durationSec, "bpm", 0.0, "steps", 0);

        Response finishSessionResp = given()
                .headers(headers).contentType(ContentType.JSON)
                .body(Map.of("moveHistoryData", List.of(finishPacket), "hrmConnected", false, "activity", "WALKING"))
                .post(BASE_URL_BEACON + "/api/smove/v1/workout/data/" + sessionId);

        assertEquals(200, finishSessionResp.statusCode(),
                "Send Finish Session Data failed — " + finishSessionResp.body().asString());

        // Get History (active)
        Response historyResponse = given()
                .headers(headers)
                .get(BASE_URL_MGMT + "/api/mobile/workout/history/" + workoutHistoryId);
        assertEquals(200, historyResponse.statusCode(),
                "Get History (Active) failed — " + historyResponse.body().asString());

        // Finish Workout
        Response finishResponse = given()
                .headers(headers)
                .post(BASE_URL_MGMT + "/api/mobile/smove/workout/finish/" + sessionId);
        assertEquals(200, finishResponse.statusCode(),
                "Finish Workout failed — " + finishResponse.body().asString());

        // Quit Feedback
        Response feedbackResponse = given()
                .headers(headers)
                .body(Map.of("quitFeedbackReason", "", "quitFeedback", "NOT_INTERESTED"))
                .patch(BASE_URL_MGMT + "/api/mobile/smove/workout-history/" + workoutHistoryId + "/quit-feedback");
        assertEquals(200, feedbackResponse.statusCode(),
                "Quit Feedback failed — " + feedbackResponse.body().asString());

        // Get Workout Summary
        Response summaryResponse = given()
                .headers(headers)
                .get(BASE_URL_MGMT + "/api/mobile/smove/workout/summary/" + workoutHistoryId);
        assertEquals(200, summaryResponse.statusCode(),
                "Get Summary failed — " + summaryResponse.body().asString());
                
        // Verify Global Workout History (Mobile App Profile simulation)
        com.sportstech.api.clients.WorkoutClient workoutClient = new com.sportstech.api.clients.WorkoutClient();
        long nowSeconds = System.currentTimeMillis() / 1000;
        Response globalHistoryResp = workoutClient.getAllWorkoutHistory(
                nowSeconds - 3600, nowSeconds + 3600, 0, 25, "id,DESC", token);
        assertEquals(200, globalHistoryResp.statusCode(), "Global API should return 200 OK");

        // Parse global history to find matching sessionId
        java.util.List<java.util.LinkedHashMap<String, Object>> contentList = globalHistoryResp.jsonPath().getList("data.history.content");
        Integer foundHistoryId = null;
        for (java.util.LinkedHashMap<String, Object> item : contentList) {
            String itemSessionId = (String) item.get("sessionId");
            if (sessionId.equals(itemSessionId)) {
                foundHistoryId = (Integer) item.get("id");
                break;
            }
        }
        
        assertNotNull(foundHistoryId, "Workout session " + sessionId + " was NOT found in global history API under the user's profile.");
        assertEquals(workoutHistoryId, foundHistoryId.intValue(), "Global history ID does not match the started history ID.");

        // Fetch detailed history using the extracted ID via WorkoutClient
        Response historyResponse2 = workoutClient.getWorkoutHistoryById(foundHistoryId, token);
        assertEquals(200, historyResponse2.statusCode(),
                "Get Workout History failed — " + historyResponse2.body().asString());
        assertEquals(sessionId, historyResponse2.jsonPath().getString("data.sessionId"),
                "Session ID mismatch in history");
    }
}
