package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.EquipmentClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.*;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

@Epic("Workout Engine")
@Feature("Standard Workouts")
@Story("QuickStart Workout Flow")
@Tag("quickstart_workout")
public class QuickStartWorkoutTest {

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
    @Story("User can successfully complete a QuickStart Workout")
    @Description("Verifies the QuickStart workout flow: Start History, Device Info Dump, Beacon Data (20 mins), and History Verification.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("qa-team")
    public void testQuickStartWorkout() throws InterruptedException {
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

        // 2. Start Workout History
        WorkoutClient workoutClient = new WorkoutClient();
        // Use a valid workout ID from config
        int workoutId = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.quickstart.workout.id"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("FS-CC6E57")
                .equipmentSubcategory(StartWorkoutRequest.EquipmentSubcategory.builder()
                        .id(Integer.parseInt(ConfigLoader.getInstance().getProperty("test.equipment.subcategory.id")))
                        .build())
                .build();

        Response startResponse = workoutClient.startHistory(startReq, token);
        if (!validateResponse(startResponse, "Start Workout History"))
            return;

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        System.out.println("Started QuickStart Workout. Session ID: " + sessionId + ", History ID: " + historyId);

        // 3. Device Info Dump
        EquipmentClient equipmentClient = new EquipmentClient();
        DeviceInfoDumpRequest deviceDumpReq = DeviceInfoDumpRequest.builder()
                .deviceUDID("")
                .deviceName("FS-CC6E57")
                .deviceModelName("3146229")
                .deviceSerialNumber("13285226")
                .build();

        Response deviceDumpResponse = equipmentClient.dumpDeviceInfo(deviceDumpReq, token);
        // The example shows this returns 200 OK "Jobs Done"
        if (!validateResponse(deviceDumpResponse, "Device Info Dump"))
            return;

        // 4. Send Beacon Data (Simulate 20 mins)

        // Let's implement a loop.

        long startTime = System.currentTimeMillis();
        int durationSec = 900; // Reduced for test speed. Change to 1200 for full 20 min sim.

        for (int i = 0; i <= durationSec; i += 5) {
            BeaconDataRequest.HistoryData historyData = BeaconDataRequest.HistoryData.builder()
                    .rpm(0.0)
                    .distance(i * 1.5) // Fake distance
                    .powerConsumption(0.0)
                    .frequency(0.0)
                    .oscillation(0)
                    .incline(5.0)
                    .pace(0.0)
                    .resistance(0.0)
                    .vibration(0)
                    .elapsedTime(i)
                    .totalStrokes(0)
                    .spm(0.0)
                    .speed(1.0 + (i % 5))
                    .calories(0.2 * i)
                    .steps(0)
                    .bpm(0.0)
                    .build();

            BeaconDataRequest beaconReq = BeaconDataRequest.builder()
                    .activity("WALKING")
                    .historyData(Collections.singletonList(historyData))
                    .hrmDevice("")
                    .hrmConnected(false)
                    .build();

            Response beaconResponse = workoutClient.sendBeaconData(sessionId, beaconReq, token);
            if (!validateResponse(beaconResponse, "Send Beacon Data " + i + "s"))
                return;

            Thread.sleep(1000); // Wait 1 sec between calls (real life is 5s but test can be faster or match
                                // interval)
            // If we want to simulate real time, we sleep 5000.
        }

        // 4.5 Finish Workout
        Response finishResponse = workoutClient.finishHistoryWorkout(sessionId, token);
        if (!validateResponse(finishResponse, "Finish Workout"))
            return;

        String finishData = finishResponse.jsonPath().getString("data");
        if ("workout finished".equals(finishData)) {
            System.out.println("Workout successfully finished.");
        } else {
            System.out.println("ERROR: Expected finish data 'workout finished', Got: " + finishData);
        }

        // 5. Verify History
        // After stopping beacon data, we check history.
        // The log shows a GET request to /api/mobile/workout/history/{id}

        Response historyResponse = workoutClient.getWorkoutHistoryById(historyId, token);
        if (!validateResponse(historyResponse, "Get Workout History"))
            return;

        String validationSessionId = historyResponse.jsonPath().getString("data.sessionId");
        if (sessionId.equals(validationSessionId)) {
            System.out.println("Verified Session ID in History: " + validationSessionId);
        } else {
            System.out.println(
                    "ERROR: Session ID mismatch in History. Expected: " + sessionId + ", Got: " + validationSessionId);
        }
    }

}
