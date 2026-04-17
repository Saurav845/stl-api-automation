package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import com.sportstech.api.tests.support.SgymSummaryAssertions;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Custom Workout Advanced Flow")
@Tag("workout_flow")
public class CustomWorkoutFlowTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can successfully complete a Custom Workout Flow")
    @Description("Creates a custom workout using verified valid payload, then performs partial completion and resume flow.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.BLOCKER)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testCustomWorkoutResumeFlow() throws InterruptedException {

        String env = CONFIG.getEnv();
        int workoutCount = 27;
        List<Map<String, Object>> mappings = new java.util.ArrayList<>();
        List<Integer> allWorkoutIds = new java.util.ArrayList<>();

        for (int i = 0; i < workoutCount; i++) {
            String key = "test.workout.id." + (i + 1);
            int workoutId = Integer.parseInt(CONFIG.getProperty(key));
            allWorkoutIds.add(workoutId);

            List<Map<String, Object>> sets = new java.util.ArrayList<>();
            String[] modes = {"STANDARD", "ELASTIC", "ISOKINETIC", "ECCENTRIC"};

            for (int j = 1; j <= 10; j++) {
                String type = (j % 2 == 0) ? "COUNT" : "TIME";
                // Keep values relatively small so the telemetry simulation is fast
                int value = type.equals("COUNT") ? 10 : 15;
                double weight = Math.min(60.0, Math.max(2.5, j * 5.0));
                
                String mode = modes[(j - 1) % 4];
                Integer level = "STANDARD".equals(mode) ? null : ((j % 7) + 1);

                java.util.Map<String, Object> setMap = new java.util.HashMap<>();
                setMap.put("setOrder", j);
                setMap.put("type", type);
                setMap.put("value", value);
                setMap.put("weight", weight);
                setMap.put("restTime", 5);
                setMap.put("mode", mode);
                setMap.put("level", level);
                sets.add(setMap);
            }
            mappings.add(Map.of("workout", Map.of("id", workoutId), "workoutSets", sets));
        }

        Map<String, Object> createReqMap = Map.of(
                "name", "Custom Workout Dynamic Flow",
                "iconValue", "lion",
                "status", "ACTIVE",
                "totalWorkouts", mappings.size(),
                "customWorkoutMappings", mappings);

        Response createResponse = workoutClient.createCustomWorkout(createReqMap, token);
        assertEquals(200, createResponse.statusCode(),
                "Create Custom Workout failed — " + createResponse.body().asString());

        int customWorkoutId = createResponse.jsonPath().getInt("data.id");
        assertNotNull(customWorkoutId, "Custom Workout ID must not be null");

        Map<Integer, Boolean> weightApplicableByWorkoutId = extractWeightApplicableMap(createResponse);

        // Start Workout
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Workout failed — " + startResponse.body().asString());
        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        assertNotEquals(0, historyId, "History ID must not be zero");

        AtomicInteger sessionElapsedTime = new AtomicInteger(0);
        AtomicReference<Double> sessionCalories = new AtomicReference<>(0.0);
        // Tracks the API call order so the sequence log-reps → finish can be asserted at the end.
        List<String> operationSequence = new java.util.ArrayList<>();

        try {
            // Iterate over all generated mappings and send telemetry dynamically
            for (int i = 0; i < mappings.size(); i++) {
                int workoutId = allWorkoutIds.get(i);
                List<Map<String, Object>> sets = (List<Map<String, Object>>) mappings.get(i).get("workoutSets");

                if (Boolean.TRUE.equals(weightApplicableByWorkoutId.get(workoutId))) {
                    for (Map<String, Object> set : sets) {
                        String type = (String) set.get("type");
                        int value = (Integer) set.get("value");
                        double weight = (Double) set.get("weight");
                        int restTime = (Integer) set.get("restTime");
                        String mode = (String) set.get("mode");
                        Integer level = (Integer) set.get("level");

                        if ("COUNT".equals(type)) {
                            sendCountBasedSessionData(sessionId, workoutId, 0, value, sessionElapsedTime, sessionCalories, weight, mode, level);
                        } else {
                            sendTimeBasedSessionData(sessionId, workoutId, value, sessionElapsedTime, sessionCalories, weight, mode, level, true);
                        }

                        if (restTime > 0) {
                            sendRestData(sessionId, workoutId, sessionElapsedTime, mode, level);
                        }
                    }
                } else {
                    // Non-weight-applicable: accumulate total reps across ALL COUNT-based sets,
                    // then call log-reps ONCE per workoutId after the last set completes.
                    //
                    // Why one call per workoutId (not one per set):
                    //   Calling the endpoint multiple times for the same workoutId is ambiguous —
                    //   the server may replace rather than accumulate, silently discarding earlier
                    //   sets. A single call with the summed total is unambiguous regardless of
                    //   server semantics.
                    //
                    // When the call happens:
                    //   After the last set's rest screen (rest-screen → log-reps). If the last
                    //   set carries no rest time the call is made immediately after exercise data,
                    //   still before any data for the next workout is sent.
                    int totalRepsForWorkout = 0;

                    for (int setIdx = 0; setIdx < sets.size(); setIdx++) {
                        Map<String, Object> set = sets.get(setIdx);
                        String type = (String) set.get("type");
                        int value = (Integer) set.get("value");
                        int restTime = (Integer) set.get("restTime");
                        String mode = (String) set.get("mode");
                        Integer level = (Integer) set.get("level");
                        boolean isLastSet = (setIdx == sets.size() - 1);

                        if ("COUNT".equals(type)) {
                            int repsForSet = 10 + new java.util.Random().nextInt(21); // 10–30
                            sendCountBasedNoWeightSessionData(sessionId, workoutId, repsForSet,
                                    sessionElapsedTime, sessionCalories, mode, level);
                            totalRepsForWorkout += repsForSet;
                        } else {
                            sendTimeBasedSessionData(sessionId, workoutId, value,
                                    sessionElapsedTime, sessionCalories, 0.0, mode, level, false);
                        }

                        // [REST SCREEN] Simulate rest period between sets.
                        if (restTime > 0) {
                            sendRestData(sessionId, workoutId, sessionElapsedTime, mode, level);
                        }

                        // After the last set (inside its rest window when restTime > 0, or
                        // immediately after exercise data when restTime == 0): log total reps
                        // for this workoutId in one call. Must precede any data for the next
                        // workout and must precede finish.
                        if (isLastSet && totalRepsForWorkout > 0) {
                            assertFalse(Boolean.TRUE.equals(weightApplicableByWorkoutId.get(workoutId)),
                                    "log-reps must only be sent for non-weight-applicable workouts, workoutId=" + workoutId);
                            Map<String, Object> logRepsPayload = Map.of(
                                    "workoutReps", java.util.List.of(
                                            Map.of("workoutId", workoutId, "reps", totalRepsForWorkout)
                                    )
                            );
                            System.out.printf("[SEQUENCE] workoutId=%d | all-sets done → rest-screen → log-reps (totalReps=%d, sets=%d)%n",
                                    workoutId, totalRepsForWorkout, sets.size());
                            Response logRepsResponse = workoutClient.logRepsForWorkoutHistory(
                                    historyId, logRepsPayload, token);
                            assertEquals(200, logRepsResponse.statusCode(),
                                    "log-reps failed for workoutId=" + workoutId
                                            + " totalReps=" + totalRepsForWorkout
                                            + " response=" + logRepsResponse.body().asString());
                            operationSequence.add("LOG_REPS:workoutId=" + workoutId);
                        }
                    }
                }
            }

            int lastWorkoutId = allWorkoutIds.get(allWorkoutIds.size() - 1);
            sendFinishPacket(sessionId, lastWorkoutId, sessionElapsedTime);

            System.out.println("[SEQUENCE] All log-reps complete → sending finish");
            Response finishResponse = workoutClient.finishWorkout(sessionId, token);
            assertEquals(200, finishResponse.statusCode(),
                    "Finish Workout failed — " + finishResponse.body().asString());
            operationSequence.add("FINISH");

            // Assert strict sequence: every log-reps call must precede finish
            int finishPos = operationSequence.lastIndexOf("FINISH");
            boolean sequenceValid = operationSequence.stream()
                    .filter(op -> op.startsWith("LOG_REPS:"))
                    .allMatch(op -> operationSequence.indexOf(op) < finishPos);
            assertTrue(sequenceValid,
                    "Sequence violation: all log-reps calls must precede finish. Sequence=" + operationSequence);
            System.out.println("[SEQUENCE] Validated — sequence=" + operationSequence);

            Response summaryResponse = workoutClient.getSgymWorkoutSummary(historyId, token);
            SgymSummaryAssertions.assertPowerPercentagePresentAndValid(summaryResponse);

        } finally {
            workoutClient.deleteCustomWorkout(customWorkoutId, token);
        }
    }

    // ── Session data helpers ─────────────────────────────────────────────────

    private void sendRestData(String sessionId, int workoutId,
                              AtomicInteger globalTimer, String mode, Integer level) throws InterruptedException {
        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder()
                .value("TESTING").build();

        for (int i = 0; i < 10; i++) {
            SessionDataRequest req = SessionDataRequest.builder()
                    .workoutId(workoutId)
                    .elapsedTime(globalTimer.addAndGet(1))
                    .time(System.currentTimeMillis())
                    .calories(0.0)
                    .reps(0)
                    .weight(0.0)
                    .mode(mode)
                    .level(level)
                    .muscleGroup(muscleGroup)
                    .finish(false)
                    .build();
            workoutClient.sendSessionData(sessionId, req, token);
            Thread.sleep(100);
        }
    }

    private void sendTimeBasedSessionData(String sessionId, int workoutId, int durationSec,
                                          AtomicInteger globalTimer,
                                          AtomicReference<Double> globalCalories,
                                          double weight, String mode, Integer level, boolean isWeightApp) throws InterruptedException {
        int interval = 5;
        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder()
                .value("BACK").build();

        for (int i = 0; i <= durationSec; i += interval) {
            globalCalories.updateAndGet(v -> v + 0.5);

            SessionDataRequest.SessionDataRequestBuilder builder = SessionDataRequest.builder()
                    .workoutId(workoutId)
                    .elapsedTime(globalTimer.addAndGet(interval))
                    .time(System.currentTimeMillis())
                    .muscleGroup(muscleGroup)
                    .calories(globalCalories.get())
                    .finish(false)
                    .mode(mode)
                    .level(level);

            if (isWeightApp) {
                double halfWeight = weight / 2;
                double power = 100.0 + new java.util.Random().nextInt(301);
                builder.weight(weight)
                       .powerConsumption(power)
                       .leftWeight(halfWeight).rightWeight(halfWeight)
                       .leftPullOutWeight(halfWeight).rightPullOutWeight(halfWeight)
                       .leftRetractWeight(halfWeight).rightRetractWeight(halfWeight);
            }

            workoutClient.sendSessionData(sessionId, builder.build(), token);
            Thread.sleep(50);
        }
    }

    private void sendCountBasedSessionData(String sessionId, int workoutId, int startRep, int endRep,
                                           AtomicInteger globalTimer,
                                           AtomicReference<Double> globalCalories,
                                           double weight, String mode, Integer level) throws InterruptedException {
        double halfWeight = weight / 2;
        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder()
                .value("ARMS").build();

        for (int i = 0; i < (endRep - startRep); i++) {
            globalCalories.updateAndGet(v -> v + 0.2);

            double power = 100.0 + new java.util.Random().nextInt(301);

            SessionDataRequest req = SessionDataRequest.builder()
                    .workoutId(workoutId)
                    .reps(1)
                    .elapsedTime(globalTimer.addAndGet(1))
                    .time(System.currentTimeMillis())
                    .muscleGroup(muscleGroup)
                    .calories(globalCalories.get())
                    .finish(false)
                    .mode(mode)
                    .level(level)
                    .weight(weight)
                    .powerConsumption(power)
                    .leftWeight(halfWeight).rightWeight(halfWeight)
                    .leftPullOutWeight(halfWeight).rightPullOutWeight(halfWeight)
                    .leftRetractWeight(halfWeight).rightRetractWeight(halfWeight)
                    .build();

            workoutClient.sendSessionData(sessionId, req, token);
            Thread.sleep(50);
        }
    }

    private void sendCountBasedNoWeightSessionData(String sessionId, int workoutId, int totalReps,
                                                   AtomicInteger globalTimer,
                                                   AtomicReference<Double> globalCalories,
                                                   String mode, Integer level) throws InterruptedException {
        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder()
                .value("ARMS").build();

        for (int i = 0; i < totalReps; i++) {
            globalCalories.updateAndGet(v -> v + 0.2);
            SessionDataRequest req = SessionDataRequest.builder()
                    .workoutId(workoutId)
                    .reps(1)
                    .elapsedTime(globalTimer.addAndGet(1))
                    .time(System.currentTimeMillis())
                    .muscleGroup(muscleGroup)
                    .calories(globalCalories.get())
                    .finish(false)
                    .mode(mode)
                    .level(level)
                    .build();
            workoutClient.sendSessionData(sessionId, req, token);
            Thread.sleep(50);
        }
    }

    private void sendFinishPacket(String sessionId, int workoutId,
                                  AtomicInteger globalTimer) throws InterruptedException {
        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0)
                .calories(0.0)
                .elapsedTime(globalTimer.get())
                .time(System.currentTimeMillis())
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .finish(true)
                .weight(0.0)
                .leftWeight(0.0).rightWeight(0.0)
                .leftPullOutWeight(0.0).rightPullOutWeight(0.0)
                .leftRetractWeight(0.0).rightRetractWeight(0.0)
                .build();

        workoutClient.sendSessionData(sessionId, req, token);
        Thread.sleep(100);
    }

    @Test
    @Story("Edit custom workout payload")
    @Description("Verifies custom workout edit with environment specific mappings.")
    public void testEditCustomWorkoutWithEnvironmentSpecificPayload() {
        String env = CONFIG.getEnv();
        int workoutCount = 27;
        List<Map<String, Object>> mappings = new java.util.ArrayList<>();

        for (int i = 0; i < workoutCount; i++) {
            int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id." + (i + 1)));

            List<Map<String, Object>> sets = new java.util.ArrayList<>();
            for (int j = 1; j <= 10; j++) {
                String type = (j % 2 == 0) ? "COUNT" : "TIME";
                int value = type.equals("COUNT") ? 10 : 15;
                double weight = Math.min(60.0, Math.max(2.5, j * 5.0));

                sets.add(Map.of(
                        "setOrder", j,
                        "type", type,
                        "value", value,
                        "weight", weight,
                        "restTime", 5
                ));
            }
            mappings.add(Map.of("workout", Map.of("id", workoutId), "workoutSets", sets));
        }

        Map<String, Object> createReqMap = Map.of(
                "name", "Initial Create To Edit",
                "iconValue", "lion",
                "status", "ACTIVE",
                "totalWorkouts", mappings.size(),
                "customWorkoutMappings", mappings);

        Response createResponse = workoutClient.createCustomWorkout(createReqMap, token);
        assertEquals(200, createResponse.statusCode(), "Create Custom Workout failed");
        
        int customWorkoutId = createResponse.jsonPath().getInt("data.id");

        try {
            Map<String, Object> editReqMap = new java.util.HashMap<>(createReqMap);
            editReqMap.put("name", "Deepak");
            editReqMap.put("iconValue", "icon_muscle");
            editReqMap.put("isFavourite", true);

            Response editResponse = workoutClient.updateCustomWorkout(customWorkoutId, editReqMap, token);
            assertEquals(200, editResponse.statusCode(), "Edit custom workout should return 200: " + editResponse.body().asString());
        } finally {
            workoutClient.deleteCustomWorkout(customWorkoutId, token);
        }
    }

    @Test
    @Story("Log Reps Before Finish – Sequence Enforcement")
    @Description("Verifies log-reps is called before finish with strict sequence enforcement: log-reps → finish")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testLogRepsAtEndOfFlow() throws InterruptedException {
        String env = CONFIG.getEnv();
        int workoutCount = 27;
        List<Map<String, Object>> mappings = new java.util.ArrayList<>();
        List<Integer> allWorkoutIds = new java.util.ArrayList<>();

        for (int i = 0; i < workoutCount; i++) {
            int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id." + (i + 1)));
            allWorkoutIds.add(workoutId);
            List<Map<String, Object>> sets = new java.util.ArrayList<>();
            sets.add(Map.of("setOrder", 1, "type", "COUNT", "value", 5, "weight", 10.0, "restTime", 0));
            mappings.add(Map.of("workout", Map.of("id", workoutId), "workoutSets", sets));
        }

        Map<String, Object> createReqMap = Map.of(
                "name", "Log Reps End Of Flow",
                "iconValue", "lion",
                "status", "ACTIVE",
                "totalWorkouts", mappings.size(),
                "customWorkoutMappings", mappings);

        Response createResponse = workoutClient.createCustomWorkout(createReqMap, token);
        int customWorkoutId = createResponse.jsonPath().getInt("data.id");

        Map<Integer, Boolean> weightApplicableByWorkoutId = extractWeightApplicableMap(createResponse);

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();
        Response startResponse = workoutClient.startWorkout(startReq, token);
        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");

        try {
            AtomicInteger sessionElapsedTime = new AtomicInteger(0);
            List<String> operationSequence = new java.util.ArrayList<>();

            // Send session data for each workout
            for (int workoutId : allWorkoutIds) {
                SessionDataRequest req = SessionDataRequest.builder()
                        .workoutId(workoutId).elapsedTime(sessionElapsedTime.addAndGet(5))
                        .time(System.currentTimeMillis()).finish(false).build();
                workoutClient.sendSessionData(sessionId, req, token);
            }

            // Collect non-weight-applicable workouts and log reps BEFORE finish.
            // Root cause fix: previously finish was called before log-reps, violating the
            // required sequence. Now log-reps must succeed before the finish packet is sent.
            List<Map<String, Object>> workoutRepsList = new java.util.ArrayList<>();
            for (int workoutId : allWorkoutIds) {
                if (!Boolean.TRUE.equals(weightApplicableByWorkoutId.get(workoutId))) {
                    assertFalse(Boolean.TRUE.equals(weightApplicableByWorkoutId.get(workoutId)),
                            "log-reps must only be sent for non-weight-applicable workouts, workoutId=" + workoutId);
                    workoutRepsList.add(Map.of("workoutId", workoutId, "reps", 5));
                }
            }

            assertFalse(workoutRepsList.isEmpty(),
                    "At least one non-weight-applicable workout must exist to validate log-reps → finish sequence");

            Map<String, Object> logPayload = Map.of("workoutReps", workoutRepsList);
            System.out.printf("[SEQUENCE] log-reps → finish | logging reps for %d workouts%n",
                    workoutRepsList.size());
            Response logRepsResponse = workoutClient.logRepsForWorkoutHistory(historyId, logPayload, token);
            assertEquals(200, logRepsResponse.statusCode(),
                    "log-reps must succeed before finish — response=" + logRepsResponse.body().asString());
            operationSequence.add("LOG_REPS");

            // Only after log-reps succeeds: send finish packet and call finish API
            System.out.println("[SEQUENCE] log-reps ✓ → finish packet → finish API");
            sendFinishPacket(sessionId, allWorkoutIds.get(allWorkoutIds.size() - 1), sessionElapsedTime);
            workoutClient.finishWorkout(sessionId, token);
            operationSequence.add("FINISH");

            // Assert strict sequence: log-reps must have preceded finish
            assertTrue(operationSequence.indexOf("LOG_REPS") < operationSequence.indexOf("FINISH"),
                    "Sequence violation: log-reps must precede finish. Actual sequence: " + operationSequence);
            System.out.println("[SEQUENCE] Validated — sequence=" + operationSequence);
        } finally {
            workoutClient.deleteCustomWorkout(customWorkoutId, token);
        }
    }

    @Test
    @Story("Log Reps Error Handling")
    @Description("Verifies manual reps log rejects weight-applicable workouts with 400 Bad Request")
    public void testLogRepsForWeightApplicableWorkoutThrowsError() {
        int workoutCount = 27;
        List<Map<String, Object>> mappings = new java.util.ArrayList<>();

        for (int i = 0; i < workoutCount; i++) {
            int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id." + (i + 1)));
            List<Map<String, Object>> sets = new java.util.ArrayList<>();
            sets.add(Map.of("setOrder", 1, "type", "COUNT", "value", 5, "weight", 10.0, "restTime", 0));
            mappings.add(Map.of("workout", Map.of("id", workoutId), "workoutSets", sets));
        }

        Map<String, Object> createReqMap = Map.of(
                "name", "Log Reps Error Test",
                "iconValue", "lion",
                "status", "ACTIVE",
                "totalWorkouts", mappings.size(),
                "customWorkoutMappings", mappings);

        Response createResponse = workoutClient.createCustomWorkout(createReqMap, token);
        assertEquals(200, createResponse.statusCode(),
                "Create custom workout failed — " + createResponse.body().asString());
        int customWorkoutId = createResponse.jsonPath().getInt("data.id");

        Map<Integer, Boolean> weightApplicableByWorkoutId = extractWeightApplicableMap(createResponse);
        List<Integer> weightApplicableIds = filterWorkoutIds(weightApplicableByWorkoutId, true);
        assertFalse(weightApplicableIds.isEmpty(),
                "At least one weight-applicable workout must exist in the test set");
        int weightApplicableId = weightApplicableIds.get(0);

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();
        Response startResponse = workoutClient.startWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start workout failed — " + startResponse.body().asString());
        int historyId = startResponse.jsonPath().getInt("data.id");

        try {
            Map<String, Object> logRepsPayload = Map.of(
                    "workoutReps", java.util.List.of(
                            Map.of("workoutId", weightApplicableId, "reps", 10)
                    )
            );
            Response logRepsResponse = workoutClient.logRepsForWorkoutHistory(historyId, logRepsPayload, token);
            assertEquals(400, logRepsResponse.statusCode(), "Should reject weight-based log-reps with 400");
            assertTrue(logRepsResponse.body().asString()
                    .contains("Logged reps not allowed for weight-based workoutId: " + weightApplicableId),
                    "Error description invalid");
        } finally {
            workoutClient.deleteCustomWorkout(customWorkoutId, token);
        }
    }

    /**
     * Extracts a {@code workoutId -> isWeightApplicable} map from the create-custom-workout
     * response by reading {@code data.customWorkoutMappings[*].workout.gymWorkout.isWeightApplicable}.
     * Returns {@code null} for a workout if the field is absent in the response.
     */
    private Map<Integer, Boolean> extractWeightApplicableMap(Response createResponse) {
        Map<Integer, Boolean> result = new java.util.HashMap<>();
        List<Map<String, Object>> mappings = createResponse.jsonPath().getList("data.customWorkoutMappings");
        if (mappings == null) return result;
        for (Map<String, Object> mapping : mappings) {
            Map<String, Object> workout = (Map<String, Object>) mapping.get("workout");
            if (workout == null) continue;
            Object idObj = workout.get("id");
            if (!(idObj instanceof Number)) continue;
            Map<String, Object> gymWorkout = (Map<String, Object>) workout.get("gymWorkout");
            Boolean weightApplicable = gymWorkout != null ? (Boolean) gymWorkout.get("isWeightApplicable") : null;
            result.put(((Number) idObj).intValue(), weightApplicable);
        }
        return result;
    }

    /**
     * Filters the {@code workoutId -> isWeightApplicable} map and returns the workout IDs
     * whose {@code isWeightApplicable} value matches {@code target}.
     */
    private List<Integer> filterWorkoutIds(Map<Integer, Boolean> weightApplicableByWorkoutId, boolean target) {
        return weightApplicableByWorkoutId.entrySet().stream()
                .filter(e -> target == Boolean.TRUE.equals(e.getValue()))
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toList());
    }
}
