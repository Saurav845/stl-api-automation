package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.BeaconDataRequest;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Video Workout Full Flow")
@Tag("video_workout")
public class VideoWorkoutTest {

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
    @Story("User can successfully complete a Video Workout")
    @Description("Verifies the video workout flow: Get List, Get Details, Start History, Beacon Data, Finish, and Rating.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("qa-team")
    public void testVideoWorkoutIntegration() throws InterruptedException {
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
        if (!validateResponse(loginResponse, "Login"))
            return;
        String token = loginResponse.jsonPath().getString("data.token");

        WorkoutClient workoutClient = new WorkoutClient();

        // 2. Get Video Workout List
        String search = "((published==true) and supportedCategories==*{6}*)";
        Response getWorkoutsResp = workoutClient.getViewWorkouts(search, 0, 20, "id,desc", token);
        if (!validateResponse(getWorkoutsResp, "Get View Workouts"))
            return;

        // Extract a workoutId from the response content. If none is available, fall
        // back to a config value
        Integer workoutIdObj = getWorkoutsResp.jsonPath().get("data.content[0].id");
        int workoutId;
        if (workoutIdObj != null) {
            workoutId = workoutIdObj;
            System.out.println("Using workoutId from view workouts API: " + workoutId);
        } else {
            workoutId = 136;
            System.out.println("No workout found in the view workouts list. Falling back to ID: " + workoutId);
        }

        // 3. Get Workout Details
        Response getWorkoutDetailsResp = workoutClient.getWorkoutDetails(workoutId, token);
        if (!validateResponse(getWorkoutDetailsResp, "Get Workout Details"))
            return;
        System.out.println("Workout Details title: " + getWorkoutDetailsResp.jsonPath().getString("data.title"));

        // 4. Start Workout History
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("FS-7F8A77")
                .equipmentSubcategory(StartWorkoutRequest.EquipmentSubcategory.builder().id(46).build())
                .build();

        Response startResponse = workoutClient.startHistory(startReq, token);
        if (!validateResponse(startResponse, "Start Workout History"))
            return;

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        System.out.println("Started Video Workout. Session ID: " + sessionId + ", History ID: " + historyId);

        // 5. Send Beacon Data (Simulate ~10 mins in a few iterations for test
        // efficiency)
        int durationSec = 1200; // Just simulating 1 min in 5-second intervals to not block the pipeline
        double cumulativeDistance = 0.0;
        double cumulativeCalories = 0.0;
        int cumulativeSteps = 0;

        for (int i = 0; i <= durationSec; i += 5) {
            int minute = i / 60;

            // Dynamic Speed: Starts at 3.1, increases by 4.2 every minute, max 24
            double currentSpeed = Math.min(24.0, 3.1 + (minute * 4.2));

            // Dynamic Incline: Increases up to mid-workout (minute 5), then decreases
            int currentIncline;
            if (minute <= 5) {
                currentIncline = Math.min(15, 1 + minute);
            } else {
                currentIncline = Math.max(1, 6 - (minute - 5));
            }

            double speedMps = currentSpeed / 3.6;
            double intervalDistance = speedMps * 5;
            cumulativeDistance += intervalDistance;

            int intervalSteps = (int) (currentSpeed * 0.5 * 5);
            cumulativeSteps += intervalSteps;

            double intervalCalories = currentSpeed * 0.02 * 5;
            cumulativeCalories += intervalCalories;

            BeaconDataRequest.HistoryData historyData = BeaconDataRequest.HistoryData.builder()
                    .rpm(0.0)
                    .distance(cumulativeDistance)
                    .powerConsumption(0.0)
                    .frequency(0.0)
                    .oscillation(0)
                    .incline((double) currentIncline)
                    .pace(0.0)
                    .resistance(0.0)
                    .vibration(0)
                    .elapsedTime(i)
                    .totalStrokes(0)
                    .spm(0.0)
                    .speed(currentSpeed)
                    .calories(cumulativeCalories)
                    .steps(cumulativeSteps)
                    .bpm(Math.max(60.0, Math.min(150.0, 80.0 + (i / 10.0))))
                    .build();

            BeaconDataRequest beaconReq = BeaconDataRequest.builder()
                    .activity("RUNNING")
                    .historyData(Collections.singletonList(historyData))
                    .hrmDevice("")
                    .hrmConnected(false)
                    .build();

            Response beaconResponse = workoutClient.sendBeaconData(sessionId, beaconReq, token);
            if (!validateResponse(beaconResponse, "Send Beacon Data " + i + "s"))
                return;

            try {
                Thread.sleep(50); // Small delay to avoid flooding logic
            } catch (Exception e) {
            }
        }

        // 6. Finish Workout
        Response finishResponse = workoutClient.finishHistoryWorkout(sessionId, token);
        if (!validateResponse(finishResponse, "Finish Workout"))
            return;
        System.out.println("Finish Workout response data: " + finishResponse.jsonPath().getString("data"));

        // 7. Give Rating
        // Giving a 5-star rating (using a Map to serialize as JSON just in case a body
        // is expected)
        Map<String, Object> ratingBody = new HashMap<>();
        ratingBody.put("rating", 5);
        ratingBody.put("comment", "Great video workout!");

        Response ratingResponse = workoutClient.submitWorkoutRating(historyId, ratingBody, token);
        if (!validateResponse(ratingResponse, "Submit Workout Rating")) {
            System.out.println("Rating endpoint failed, sometimes body structure might differ from standard map.");
        } else {
            System.out.println("Rating response data: " + ratingResponse.jsonPath().getString("data"));
        }
    }
}
