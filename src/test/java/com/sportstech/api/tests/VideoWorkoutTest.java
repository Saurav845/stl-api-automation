package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.BeaconDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Video Workout Full Flow")
@Tag("video_workout")
public class VideoWorkoutTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can successfully complete a Video Workout")
    @Description("Verifies the video workout flow: Get List, Get Details, Start History, Beacon Data, Finish, and Rating.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testVideoWorkoutIntegration() throws InterruptedException {
        // Get Video Workout List
        String search = "((published==true) and supportedCategories==*{6}*)";
        Response getWorkoutsResp = workoutClient.getViewWorkouts(search, 0, 20, "id,desc", token);
        assertEquals(200, getWorkoutsResp.statusCode(),
                "Get View Workouts failed — " + getWorkoutsResp.body().asString());

        Integer workoutIdObj = getWorkoutsResp.jsonPath().get("data.content[0].id");
        int workoutId = workoutIdObj != null ? workoutIdObj : 136;

        // Get Workout Details
        Response getWorkoutDetailsResp = workoutClient.getWorkoutDetails(workoutId, token);
        assertEquals(200, getWorkoutDetailsResp.statusCode(),
                "Get Workout Details failed — " + getWorkoutDetailsResp.body().asString());

        // Start Workout History
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("FS-7F8A77")
                .equipmentSubcategory(StartWorkoutRequest.EquipmentSubcategory.builder().id(46).build())
                .build();

        Response startResponse = workoutClient.startHistory(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Workout History failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        assertNotNull(sessionId, "Session ID must not be null");

        // Send Beacon Data (simulate ~20 minutes)
        int durationSec = 1200;
        double cumulativeDistance = 0.0;
        double cumulativeCalories = 0.0;
        int cumulativeSteps = 0;

        for (int i = 0; i <= durationSec; i += 5) {
            int minute = i / 60;
            double currentSpeed = Math.min(24.0, 3.1 + (minute * 4.2));
            int currentIncline = minute <= 5 ? Math.min(15, 1 + minute) : Math.max(1, 6 - (minute - 5));

            cumulativeDistance += (currentSpeed / 3.6) * 5;
            cumulativeSteps += (int) (currentSpeed * 0.5 * 5);
            cumulativeCalories += currentSpeed * 0.02 * 5;

            BeaconDataRequest.HistoryData historyData = BeaconDataRequest.HistoryData.builder()
                    .rpm(0.0).distance(cumulativeDistance).powerConsumption(0.0).frequency(0.0)
                    .oscillation(0).incline((double) currentIncline).pace(0.0).resistance(0.0)
                    .vibration(0).elapsedTime(i).totalStrokes(0).spm(0.0)
                    .speed(currentSpeed).calories(cumulativeCalories).steps(cumulativeSteps)
                    .bpm(Math.max(60.0, Math.min(150.0, 80.0 + (i / 10.0))))
                    .build();

            String currentActivity = currentSpeed > 6.5 ? "RUNNING" : "WALKING";

            BeaconDataRequest beaconReq = BeaconDataRequest.builder()
                    .activity(currentActivity)
                    .historyData(Collections.singletonList(historyData))
                    .hrmDevice("").hrmConnected(false)
                    .build();

            Response beaconResponse = workoutClient.sendBeaconData(sessionId, beaconReq, token);
            assertEquals(200, beaconResponse.statusCode(),
                    "Send Beacon Data failed at " + i + "s — " + beaconResponse.body().asString());

            try { Thread.sleep(50); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }

        // Finish Workout
        Response finishResponse = workoutClient.finishHistoryWorkout(sessionId, token);
        assertEquals(200, finishResponse.statusCode(),
                "Finish Workout failed — " + finishResponse.body().asString());

        // Submit Rating
        Map<String, Object> ratingBody = Map.of("rating", 5, "comment", "Great video workout!");
        Response ratingResponse = workoutClient.submitWorkoutRating(historyId, ratingBody, token);
        assertEquals(200, ratingResponse.statusCode(),
                "Submit Workout Rating failed — " + ratingResponse.body().asString());

        // Verify Global Workout History (Mobile App Profile simulation)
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
        assertEquals(historyId, foundHistoryId.intValue(), "Global history ID does not match the started history ID.");

        // Fetch detailed history using the extracted ID
        Response historyResponse = workoutClient.getWorkoutHistoryById(foundHistoryId, token);
        assertEquals(200, historyResponse.statusCode(),
                "Get Workout History failed — " + historyResponse.body().asString());
        assertEquals(sessionId, historyResponse.jsonPath().getString("data.sessionId"),
                "Session ID mismatch in history");
    }
}
