package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Engine")
@Feature("Sgym Quickstart")
@Story("SGYM Pro Quickstart Workout Flow")
@Tag("sgym_quickstart")
public class SgymQuickstartWorkoutTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can complete an SGYM Pro Quickstart workout with all training modes")
    @Description("Validates the full SGYM GYM_QUICKSTART flow: quickstart catalog lookup, " +
                 "workout start, beacon data across STANDARD/ECCENTRIC/ISOKINETIC/ELASTIC modes, " +
                 "and history summary assertions.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testSgymQuickstartWorkoutFlow() throws InterruptedException {

        // ── Step 1: Fetch quickstart catalog and extract GYM_QUICKSTART id ──────
        Response quickstartResponse = workoutClient.getQuickstartWorkouts(token);
        assertEquals(200, quickstartResponse.statusCode(),
                "Quickstart catalog fetch failed — " + quickstartResponse.body().asString());

        List<Map<String, Object>> quickstartData = quickstartResponse.jsonPath().getList("data");
        assertFalse(quickstartData.isEmpty(), "Quickstart data must not be empty");

        Map<String, Object> gymEntry = quickstartData.stream()
                .filter(e -> "GYM_QUICKSTART".equals(e.get("type")))
                .findFirst()
                .orElse(null);
        assertNotNull(gymEntry, "GYM_QUICKSTART type must be present in quickstart catalog");

        @SuppressWarnings("unchecked")
        List<String> applicableClients = (List<String>) gymEntry.get("applicableClients");
        assertTrue(applicableClients.contains("SGYM_PRO"),
                "GYM_QUICKSTART must list SGYM_PRO as an applicable client");

        int gymQuickstartId = (Integer) gymEntry.get("id");

        // ── Step 2: Start the quickstart workout ─────────────────────────────────
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .connectedEquipmentModel("SGYMPRO")
                .workout(StartWorkoutRequest.Workout.builder().id(gymQuickstartId).build())
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Quickstart Workout failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        assertNotNull(sessionId, "Session ID must not be null");
        assertNotEquals(0, historyId, "History ID must not be zero");

        // ── Step 3: Send beacon data across all four training modes ──────────────

        // STANDARD — FULL_BODY (sync enabled, rightPullOut/Retract active)
        sendAndAssert(sessionId, standardPacket("FULL_BODY", 0.2,  4,  34.08, 4.5, 4.5, 0.77, true));
        sendAndAssert(sessionId, standardPacket("FULL_BODY", 0.4,  6,  26.32, 4.5, 4.5, 0.60, true));
        sendAndAssert(sessionId, standardPacket("FULL_BODY", 0.6,  9,  34.50, 4.5, 4.5, 0.78, true));

        // STANDARD — BACK (sync disabled, heavier pull weight)
        sendAndAssert(sessionId, standardPacket("BACK", 0.8, 11, 20.84, 5.0, 5.0, 0.66, false));
        sendAndAssert(sessionId, standardPacket("BACK", 1.0, 13, 34.56, 5.0, 5.0, 0.71, false));
        sendAndAssert(sessionId, standardPacket("BACK", 1.2, 15, 31.68, 5.0, 5.0, 0.65, false));

        // ECCENTRIC — BACK (pullOutWeightRatio=0.6, retract weight > pull-out weight)
        sendAndAssert(sessionId, eccentricPacket("BACK", 1.4, 22, 29.58, 3.3, 5.5, 0.65));
        sendAndAssert(sessionId, eccentricPacket("BACK", 1.6, 24, 33.78, 3.3, 5.5, 0.72));
        sendAndAssert(sessionId, eccentricPacket("BACK", 1.8, 26, 33.94, 3.3, 5.5, 0.71));

        // ISOKINETIC — BACK (rightWeight computed from resistance, level=2)
        sendAndAssert(sessionId, isokineticPacket("BACK", 2.5, 33, 40.67,  9.02, 0.44));
        sendAndAssert(sessionId, isokineticPacket("BACK", 2.9, 36, 60.80, 12.31, 0.50));
        sendAndAssert(sessionId, isokineticPacket("BACK", 3.2, 39, 52.45, 11.32, 0.47));

        // ELASTIC — FULL_BODY (rightWeight computed from elastic resistance, level=2)
        sendAndAssert(sessionId, elasticPacket("FULL_BODY", 3.5, 42, 21.76, 3.84, 0.57));
        sendAndAssert(sessionId, elasticPacket("FULL_BODY", 3.7, 45, 40.90, 4.90, 0.81));
        sendAndAssert(sessionId, elasticPacket("FULL_BODY", 4.0, 47, 45.65, 5.19, 0.84));
        sendAndAssert(sessionId, elasticPacket("FULL_BODY", 4.3, 49, 55.02, 5.75, 0.96));

        // ── Step 4: Send finish packet ───────────────────────────────────────────
        SessionDataRequest finishPacket = SessionDataRequest.builder()
                .calories(0.0)
                .elapsedTime(54)
                .finish(true)
                .leftPullOutWeight(0.0).leftPullOutWeightRatio(0.0)
                .leftRetractWeight(0.0).leftWeight(0.0)
                .level(2)
                .mode("ELASTIC")
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("FULL_BODY").build())
                .reps(0)
                .rightPullOutWeight(0.0).rightPullOutWeightRatio(0.0)
                .rightRetractWeight(0.0).rightWeight(0.0)
                .speed(0.0)
                .syncEnabled(true)
                .time(System.currentTimeMillis())
                .weight(0.0)
                .workoutId(-1)
                .build();

        Response finishBeaconResponse = workoutClient.sendNormalSessionData(sessionId, finishPacket, token);
        assertEquals(200, finishBeaconResponse.statusCode(),
                "Finish beacon packet failed — " + finishBeaconResponse.body().asString());
        Thread.sleep(500);

        // ── Step 5: Validate workout history summary ─────────────────────────────
        Response historyResponse = workoutClient.getSgymWorkoutSummary(historyId, token);
        assertHistorySummary(historyResponse);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private void sendAndAssert(String sessionId, SessionDataRequest packet) throws InterruptedException {
        Response response = workoutClient.sendNormalSessionData(sessionId, packet, token);
        assertEquals(200, response.statusCode(),
                "Beacon packet send failed — " + response.body().asString());
        Thread.sleep(200);
    }

    /** STANDARD mode: pull-out and retract weights active, rightWeight=0, level=0. */
    private SessionDataRequest standardPacket(String muscleGroup, double calories, int elapsedTime,
            double power, double rightPullOut, double rightRetract, double speed, boolean sync) {
        return SessionDataRequest.builder()
                .calories(calories).elapsedTime(elapsedTime).finish(false)
                .leftPullOutWeight(0.0).leftPullOutWeightRatio(0.0)
                .leftRetractWeight(0.0).leftWeight(0.0)
                .level(0).mode("STANDARD")
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value(muscleGroup).build())
                .powerConsumption(power).reps(1)
                .rightPullOutWeight(rightPullOut).rightPullOutWeightRatio(0.0)
                .rightRetractWeight(rightRetract).rightWeight(0.0)
                .speed(speed).syncEnabled(sync)
                .time(System.currentTimeMillis()).weight(0.0).workoutId(-1)
                .build();
    }

    /** ECCENTRIC mode: pullOutWeightRatio=0.6, retract > pull-out, level=0. */
    private SessionDataRequest eccentricPacket(String muscleGroup, double calories, int elapsedTime,
            double power, double rightPullOut, double rightRetract, double speed) {
        return SessionDataRequest.builder()
                .calories(calories).elapsedTime(elapsedTime).finish(false)
                .leftPullOutWeight(0.0).leftPullOutWeightRatio(0.6)
                .leftRetractWeight(0.0).leftWeight(0.0)
                .level(0).mode("ECCENTRIC")
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value(muscleGroup).build())
                .powerConsumption(power).reps(1)
                .rightPullOutWeight(rightPullOut).rightPullOutWeightRatio(0.6)
                .rightRetractWeight(rightRetract).rightWeight(0.0)
                .speed(speed).syncEnabled(true)
                .time(System.currentTimeMillis()).weight(0.0).workoutId(-1)
                .build();
    }

    /** ISOKINETIC mode: pull-out/retract=0, resistance delivered via rightWeight, level=2. */
    private SessionDataRequest isokineticPacket(String muscleGroup, double calories, int elapsedTime,
            double power, double rightWeight, double speed) {
        return SessionDataRequest.builder()
                .calories(calories).elapsedTime(elapsedTime).finish(false)
                .leftPullOutWeight(0.0).leftPullOutWeightRatio(0.0)
                .leftRetractWeight(0.0).leftWeight(0.0)
                .level(2).mode("ISOKINETIC")
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value(muscleGroup).build())
                .powerConsumption(power).reps(1)
                .rightPullOutWeight(0.0).rightPullOutWeightRatio(0.0)
                .rightRetractWeight(0.0).rightWeight(rightWeight)
                .speed(speed).syncEnabled(true)
                .time(System.currentTimeMillis()).weight(0.0).workoutId(-1)
                .build();
    }

    /** ELASTIC mode: same field layout as ISOKINETIC, level=2. */
    private SessionDataRequest elasticPacket(String muscleGroup, double calories, int elapsedTime,
            double power, double rightWeight, double speed) {
        return SessionDataRequest.builder()
                .calories(calories).elapsedTime(elapsedTime).finish(false)
                .leftPullOutWeight(0.0).leftPullOutWeightRatio(0.0)
                .leftRetractWeight(0.0).leftWeight(0.0)
                .level(2).mode("ELASTIC")
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value(muscleGroup).build())
                .powerConsumption(power).reps(1)
                .rightPullOutWeight(0.0).rightPullOutWeightRatio(0.0)
                .rightRetractWeight(0.0).rightWeight(rightWeight)
                .speed(speed).syncEnabled(true)
                .time(System.currentTimeMillis()).weight(0.0).workoutId(-1)
                .build();
    }

    private void assertHistorySummary(Response response) {
        assertEquals(200, response.statusCode(),
                "History summary fetch failed — " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"),
                "Body status must be 200");

        assertTrue(response.jsonPath().getInt("data.historyStats.duration") > 0,
                "duration must be > 0");
        assertTrue(response.jsonPath().getInt("data.historyStats.totalReps") > 0,
                "totalReps must be > 0");
        assertTrue(response.jsonPath().getDouble("data.historyStats.calories") > 0,
                "calories must be > 0");

        List<?> muscleGroupStats = response.jsonPath().getList("data.muscleGroupStats");
        assertNotNull(muscleGroupStats, "muscleGroupStats must be present");
        assertFalse(muscleGroupStats.isEmpty(), "muscleGroupStats must not be empty");

        assertTrue(response.jsonPath().getDouble("data.graphData.avgPower") > 0,
                "avgPower must be > 0");
        assertTrue(response.jsonPath().getDouble("data.graphData.peakPower") > 0,
                "peakPower must be > 0");

        List<?> powerData = response.jsonPath().getList("data.graphData.powerCollectiveData");
        assertNotNull(powerData, "powerCollectiveData must be present");
        assertFalse(powerData.isEmpty(), "powerCollectiveData must not be empty");

        assertEquals("SGYM", response.jsonPath().getString("data.type"),
                "Workout type must be SGYM");
        assertTrue(response.jsonPath().getBoolean("data.isWeightApplicable"),
                "isWeightApplicable must be true");
    }
}
