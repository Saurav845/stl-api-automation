package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.EquipmentClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.*;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Engine")
@Feature("Standard Workouts")
@Story("QuickStart Workout Flow")
@Tag("quickstart_workout")
public class QuickStartWorkoutTest extends BaseApiTest {

    private WorkoutClient workoutClient;
    private EquipmentClient equipmentClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        equipmentClient = new EquipmentClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can successfully complete a QuickStart Workout")
    @Description("Verifies the QuickStart workout flow: Start History, Device Info Dump, Beacon Data (20 mins), and History Verification.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testQuickStartWorkout() throws InterruptedException {
        int workoutId = Integer.parseInt(CONFIG.getProperty("test.quickstart.workout.id"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("FS-CC6E57")
                .equipmentSubcategory(StartWorkoutRequest.EquipmentSubcategory.builder()
                        .id(Integer.parseInt(CONFIG.getProperty("test.equipment.subcategory.id")))
                        .build())
                .build();

        Response startResponse = workoutClient.startHistory(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Workout History failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        assertNotNull(sessionId, "Session ID must not be null");

        // Device Info Dump
        DeviceInfoDumpRequest deviceDumpReq = DeviceInfoDumpRequest.builder()
                .deviceUDID("")
                .deviceName("FS-CC6E57")
                .deviceModelName("3146229")
                .deviceSerialNumber("13285226")
                .build();

        Response deviceDumpResponse = equipmentClient.dumpDeviceInfo(deviceDumpReq, token);
        assertEquals(200, deviceDumpResponse.statusCode(),
                "Device Info Dump failed — " + deviceDumpResponse.body().asString());

        // Send Beacon Data (simulate ~15 minutes)
        int durationSec = 900;
        int midPoint = (durationSec / 2 / 5) * 5; // nearest 5s boundary at midpoint (450s)
        for (int i = 0; i <= durationSec; i += 5) {
            boolean isLastPacket = (i == durationSec);
            boolean isMidPacket  = (i == midPoint);
            boolean isZeroPacket = isLastPacket || isMidPacket;

            // For zero packets all data fields are 0; on resume the next iteration
            // derives its values from i as normal, so nothing resets.
            double currentSpeed = isZeroPacket ? 0.0 : 1.0 + ((i / 5) % 8);
            String currentActivity = (!isZeroPacket && currentSpeed > 6.5) ? "RUNNING" : "WALKING";

            BeaconDataRequest.HistoryData historyData = BeaconDataRequest.HistoryData.builder()
                    .rpm(0.0)
                    .distance(isZeroPacket ? 0.0 : i * 1.5)
                    .powerConsumption(0.0)
                    .frequency(0.0)
                    .oscillation(0)
                    .incline(isZeroPacket ? 0.0 : 5.0)
                    .pace(0.0)
                    .resistance(0.0)
                    .vibration(0)
                    .elapsedTime(isZeroPacket ? 0 : i)
                    .totalStrokes(0)
                    .spm(0.0)
                    .speed(currentSpeed)
                    .calories(isZeroPacket ? 0.0 : 0.2 * i)
                    .steps(isZeroPacket ? 0 : i)
                    .bpm(0.0)
                    .build();

            BeaconDataRequest beaconReq = BeaconDataRequest.builder()
                    .activity(currentActivity)
                    .historyData(Collections.singletonList(historyData))
                    .hrmDevice("").hrmConnected(false)
                    .build();

            Response beaconResponse = workoutClient.sendBeaconData(sessionId, beaconReq, token);
            assertEquals(200, beaconResponse.statusCode(),
                    "Send Beacon Data failed at " + i + "s — " + beaconResponse.body().asString());

            Thread.sleep(1000);
        }

        // Finish Workout
        Response finishResponse = workoutClient.finishHistoryWorkout(sessionId, token);
        assertEquals(200, finishResponse.statusCode(),
                "Finish Workout failed — " + finishResponse.body().asString());
        assertEquals("workout finished", finishResponse.jsonPath().getString("data"),
                "Unexpected finish response body");

        // Verify History via Global History API (Mobile App Profile simulation)
        long currentTimeMillis = System.currentTimeMillis();
        long sixMonthsAgoMillis = currentTimeMillis - (180L * 24L * 60L * 60L * 1000L);
        long toSeconds = currentTimeMillis / 1000;
        long fromSeconds = sixMonthsAgoMillis / 1000;

        Response allHistoryResponse = workoutClient.getAllWorkoutHistory(fromSeconds, toSeconds, 0, 25, "id,DESC", token);
        assertEquals(200, allHistoryResponse.statusCode(), "Failed to fetch all workout history: " + allHistoryResponse.body().asString());

        // Parse global history to find matching sessionId
        java.util.List<java.util.LinkedHashMap<String, Object>> contentList = allHistoryResponse.jsonPath().getList("data.history.content");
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
