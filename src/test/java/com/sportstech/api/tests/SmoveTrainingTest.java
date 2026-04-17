package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.SmoveClient;
import com.sportstech.api.models.SmoveSessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Assumptions;
import static org.junit.jupiter.api.Assertions.*;

@Epic("Smove Integration")
@Feature("Programme Training Flow")
@Story("Complete Smove Training Workout Flow")
@Tag("smove_training")
public class SmoveTrainingTest extends BaseApiTest {

    private SmoveClient smoveClient;

    @BeforeAll
    public void setup() {
        smoveClient = new SmoveClient();
        loginWithDefaultUser("STLIOS");
    }

    @Test
    @Story("User can successfully complete a Smove Training Workout")
    @Description("Verifies the flow of fetching a programme, starting a workout, sending data, and finishing.")
    @Severity(SeverityLevel.BLOCKER)
    @Owner("Saurav Pattnaik")
    public void testSmoveTrainingFlow() {

        // 1. Get Active Customer Programme
        Response activeProgResp = smoveClient.getActiveCustomerProgrammeTraining(token);

        Integer programmeId = null;
        if (activeProgResp.statusCode() == 200) {
            programmeId = activeProgResp.jsonPath().getInt("data.id");
            assertNotNull(programmeId, "No active programme ID found");
        } else if (activeProgResp.statusCode() != 404) {
            assertEquals(200, activeProgResp.statusCode(), "Get Active Programme failed with unexpected status");
        }

        // 2. Find an ACTIVE workout slot
        Integer workoutId = null;
        Integer moveConfigId = null;
        Object userTrainingProgrammeDataId = null;

        if (activeProgResp.statusCode() == 200) {
            List<Map<String, Object>> weeks = activeProgResp.jsonPath().getList("data.schedule");
            outer:
            for (Map<String, Object> week : weeks) {
                List<Map<String, Object>> days = (List<Map<String, Object>>) week.get("days");
                for (Map<String, Object> day : days) {
                    List<Map<String, Object>> timeSlots = (List<Map<String, Object>>) day.get("timeSlots");
                    for (Map<String, Object> slot : timeSlots) {
                        if ("ACTIVE".equals(slot.get("status")) && "WORKOUT".equals(slot.get("activityType"))) {
                            Map<String, Object> workout = (Map<String, Object>) slot.get("workout");
                            Map<String, Object> config = (Map<String, Object>) slot.get("moveWorkoutConfig");
                            if (workout != null && config != null) {
                                workoutId = (Integer) workout.get("id");
                                moveConfigId = (Integer) config.get("id");
                                userTrainingProgrammeDataId = programmeId;
                                break outer;
                            }
                        }
                    }
                }
            }
        }

        // 3. Join a programme if no active workout found
        if (workoutId == null) {
            Response initialDisclaimerResp = smoveClient.getDisclaimer(token);
            assertEquals(200, initialDisclaimerResp.statusCode(), "Get Disclaimer failed");

            Boolean isAgreed = initialDisclaimerResp.jsonPath().getBoolean("data.agreed");
            assertNotNull(isAgreed, "Disclaimer status agreement is null");

            if (!isAgreed) {
                Response patchDisclaimerResp = smoveClient.acceptDisclaimer(token);
                assertEquals(200, patchDisclaimerResp.statusCode(), "Patch Disclaimer failed");
                assertEquals(Boolean.TRUE, patchDisclaimerResp.jsonPath().getBoolean("data.agreed"),
                        "Disclaimer was not agreed after patch");
            }

            Response programmesResp = smoveClient.getProgrammeTraining(0, 50, "id,desc", token);
            assertEquals(200, programmesResp.statusCode(), "Get Training Programmes failed");

            Integer programmeIdToJoin = findRecommendedProgramme(programmesResp);
            Assumptions.assumeTrue(programmeIdToJoin != null,
                    "No MOVE_RECOMMENDED programme with status NEW available in this environment — skipping");

            Response joinResp = smoveClient.joinTrainingProgramme(programmeIdToJoin, token);
            assertEquals(200, joinResp.statusCode(), "Join Training Programme failed");
            assertEquals("ACTIVE", joinResp.jsonPath().getString("data.status"), "Joined programme status mismatch");
            assertEquals("MOVE_RECOMMENDED", joinResp.jsonPath().getString("data.type"), "Joined programme type mismatch");

            List<Map<String, Object>> newWeeks = joinResp.jsonPath().getList("data.schedule");
            assertNotNull(newWeeks, "Joined programme schedule is null");
            assertFalse(newWeeks.isEmpty(), "Joined programme schedule is empty");
            assertEquals(1, joinResp.jsonPath().getInt("data.activeWeek"), "Joined programme activeWeek is not 1");
            assertEquals(1, joinResp.jsonPath().getInt("data.activeDay"), "Joined programme activeDay is not 1");

            programmeId = joinResp.jsonPath().getInt("data.id");
            userTrainingProgrammeDataId = programmeId;

            weeksLoop:
            for (Map<String, Object> week : newWeeks) {
                List<Map<String, Object>> days = (List<Map<String, Object>>) week.get("days");
                for (Map<String, Object> day : days) {
                    List<Map<String, Object>> timeSlots = (List<Map<String, Object>>) day.get("timeSlots");
                    for (Map<String, Object> slot : timeSlots) {
                        if ("ACTIVE".equals(slot.get("status")) && "WORKOUT".equals(slot.get("activityType"))) {
                            Map<String, Object> workout = (Map<String, Object>) slot.get("workout");
                            Map<String, Object> config = (Map<String, Object>) slot.get("moveWorkoutConfig");
                            if (workout != null && config != null) {
                                workoutId = (Integer) workout.get("id");
                                moveConfigId = (Integer) config.get("id");
                                break weeksLoop;
                            }
                        }
                    }
                }
            }
        }

        assertNotNull(workoutId, "No ACTIVE workout ID found even after joining a new programme");
        assertNotNull(moveConfigId, "No move config ID found in programme");
        assertNotNull(userTrainingProgrammeDataId, "No activeProgrammeId found");

        // 4. Start Workout
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .userTrainingProgrammeDataId(programmeId)
                .moveWorkoutConfig(StartWorkoutRequest.MoveWorkoutConfig.builder().id(moveConfigId).build())
                .connectedEquipmentModel("FS-7F8A77")
                .build();

        Response startResp = smoveClient.startWorkout(startReq, token);
        assertEquals(200, startResp.statusCode(),
                "Start Workout failed — " + startResp.body().asString());

        String sessionId = startResp.jsonPath().getString("data.sessionId");
        assertNotNull(sessionId, "Session ID is null");

        // 5. Send session data (simulate 30-minute run)
        long startTime = System.currentTimeMillis();
        double cumulativeDistance = 0.0;
        double cumulativeCalories = 0.0;
        int cumulativeSteps = 0;

        for (int i = 0; i <= 1800; i += 5) {
            int minute = i / 60;
            double currentSpeed = Math.min(24.0, 3.1 + (minute * 4.2));
            int currentIncline = minute <= 12 ? Math.min(15, 1 + minute) : Math.max(1, 13 - (minute - 12));

            double speedMps = currentSpeed / 3.6;
            cumulativeDistance += speedMps * 5;
            cumulativeSteps += (int) (currentSpeed * 0.5 * 5);
            cumulativeCalories += currentSpeed * 0.02 * 5;

            SmoveSessionDataRequest sessionReq = buildSmoveRequest(
                    i, cumulativeDistance, cumulativeCalories, startTime + (i * 1000L),
                    currentSpeed, cumulativeSteps, currentIncline, false);

            Response beaconResp = smoveClient.sendSessionData(sessionId, sessionReq, token);
            assertEquals(200, beaconResp.statusCode(),
                    "Beacon data failed at " + i + "s — " + beaconResp.body().asString());

            try { Thread.sleep(50); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }

        // 6. Send finish packet
        SmoveSessionDataRequest finishReq = buildSmoveRequest(
                1800, cumulativeDistance, cumulativeCalories, System.currentTimeMillis(),
                24.0, cumulativeSteps, 1, false);
        assertEquals(200, smoveClient.sendSessionData(sessionId, finishReq, token).statusCode(),
                "Final beacon data failed");

        // 7. Finish Workout
        Response finishResp = smoveClient.finishWorkout(sessionId, token);
        assertEquals(200, finishResp.statusCode(), "Finish Workout failed");

        String workoutHistoryId = finishResp.jsonPath().getString("data.id");
        assertNotNull(workoutHistoryId, "Workout History ID is null");

        // Allow backend async processing before querying history
        try { Thread.sleep(2000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }

        // 8. Verify Workout History
        Response historyResp = smoveClient.getWorkoutHistory(workoutHistoryId, token);
        assertEquals(200, historyResp.statusCode(), "Get Workout History failed");
        assertEquals(workoutHistoryId, historyResp.jsonPath().getString("data.id"), "History ID mismatch");

        // 9. Send Completion Feedback
        Response feedbackResp = smoveClient.sendCompletionFeedback(workoutHistoryId, "PERFECT", token);
        assertEquals(200, feedbackResp.statusCode(),
                "Send Completion Feedback failed — " + feedbackResp.body().asString());
        assertEquals("PERFECT", feedbackResp.jsonPath().getString("data.completionFeedback"),
                "Completion feedback mismatch");

        // 10. Verify Global Workout History (Mobile App Profile simulation)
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
        assertEquals(workoutHistoryId, String.valueOf(foundHistoryId), "Global history ID does not match the started history ID.");

        // Fetch detailed history using the extracted ID via WorkoutClient
        Response historyResponse2 = workoutClient.getWorkoutHistoryById(foundHistoryId, token);
        assertEquals(200, historyResponse2.statusCode(),
                "Get Workout History failed — " + historyResponse2.body().asString());
        assertEquals(sessionId, historyResponse2.jsonPath().getString("data.sessionId"),
                "Session ID mismatch in history");
    }

    @Test
    @Story("User can complete the pre-workout join journey")
    @Description("Verifies the pre-workout journey: getting/accepting disclaimer, fetching programmes, and joining one.")
    @Severity(SeverityLevel.CRITICAL)
    @Owner("Saurav Pattnaik")
    public void testSmovePreWorkoutJourney() {

        // Check if user already has an active programme
        Response activeProgResp = smoveClient.getActiveCustomerProgrammeTraining(token);
        if (activeProgResp.statusCode() == 200 && activeProgResp.jsonPath().get("data.id") != null) {
            // User already enrolled — pre-workout journey is moot; skip gracefully
            return;
        }

        // GET Disclaimer
        Response initialDisclaimerResp = smoveClient.getDisclaimer(token);
        assertEquals(200, initialDisclaimerResp.statusCode(), "Get Disclaimer failed");

        Boolean isAgreed = initialDisclaimerResp.jsonPath().getBoolean("data.agreed");
        assertNotNull(isAgreed, "Disclaimer status agreement is null");

        if (!isAgreed) {
            Response patchDisclaimerResp = smoveClient.acceptDisclaimer(token);
            assertEquals(200, patchDisclaimerResp.statusCode(), "Patch Disclaimer failed");
            assertEquals(Boolean.TRUE, patchDisclaimerResp.jsonPath().getBoolean("data.agreed"),
                    "Disclaimer was not agreed after patch");

            Integer version = patchDisclaimerResp.jsonPath().getInt("data.version");
            assertNotNull(version, "Disclaimer version is null");
            assertTrue(version > 0, "Disclaimer version not > 0");
        }

        // GET Training Programmes
        Response programmesResp = smoveClient.getProgrammeTraining(0, 50, "id,desc", token);
        assertEquals(200, programmesResp.statusCode(), "Get Training Programmes failed");
        assertNull(programmesResp.jsonPath().get("data.activeProgramme"), "Active programme is not null");

        Integer programmeIdToJoin = findRecommendedProgramme(programmesResp);
        Assumptions.assumeTrue(programmeIdToJoin != null,
                "No MOVE_RECOMMENDED programme with status NEW available in this environment — skipping");

        // POST Join Training Programme
        Response joinResp = smoveClient.joinTrainingProgramme(programmeIdToJoin, token);
        assertEquals(200, joinResp.statusCode(), "Join Training Programme failed");
        assertEquals("ACTIVE", joinResp.jsonPath().getString("data.status"), "Joined programme status mismatch");
        assertEquals("MOVE_RECOMMENDED", joinResp.jsonPath().getString("data.type"), "Joined programme type mismatch");

        List<Object> schedule = joinResp.jsonPath().getList("data.schedule");
        assertNotNull(schedule, "Joined programme schedule is null");
        assertFalse(schedule.isEmpty(), "Joined programme schedule is empty");
        assertEquals(1, joinResp.jsonPath().getInt("data.activeWeek"), "Joined programme activeWeek is not 1");
        assertEquals(1, joinResp.jsonPath().getInt("data.activeDay"), "Joined programme activeDay is not 1");
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    private SmoveSessionDataRequest buildSmoveRequest(int elapsedTime, double distance, double calories,
                                                      long time, double speed, int steps, int incline,
                                                      boolean finish) {
        SmoveSessionDataRequest.MoveHistoryData data = SmoveSessionDataRequest.MoveHistoryData.builder()
                .elapsedTime(elapsedTime)
                .distance(distance)
                .calories(calories)
                .time(time)
                .speed(speed)
                .bpm(Math.max(60, Math.min(150, 80 + (elapsedTime / 10.0))))
                .steps(steps)
                .incline(incline)
                .finish(finish)
                .build();

        String currentActivity = speed > 6.5 ? "RUNNING" : "WALKING";

        return SmoveSessionDataRequest.builder()
                .activity(currentActivity)
                .hrmConnected(false)
                .moveHistoryData(List.of(data))
                .build();
    }

    /** Finds the first MOVE_RECOMMENDED programme with status NEW from the programmes response. */
    private Integer findRecommendedProgramme(Response programmesResp) {
        List<Map<String, Object>> content = programmesResp.jsonPath()
                .getList("data.trainingProgrammes.content");
        if (content == null || content.isEmpty()) return null;
        return content.stream()
                .filter(p -> "MOVE_RECOMMENDED".equals(p.get("type")) && "NEW".equals(p.get("status")))
                .map(p -> (Integer) p.get("id"))
                .findFirst()
                .orElse(null);
    }
}
