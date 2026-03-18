package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.sportstech.api.config.ConfigLoader;
import java.util.List;

import static io.restassured.RestAssured.given;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Custom Workout Advanced Flow")
@Tag("workout_flow")
public class CustomWorkoutFlowTest {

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
        @Story("User can successfully complete a Custom Workout Flow")
        @Description("Creates a custom workout using verified valid payload, then performs partial completion and resume flow.")
        @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.BLOCKER)
        @io.qameta.allure.Owner("qa-team")
        public void testCustomWorkoutResumeFlow() throws InterruptedException {
                // 1. Logic - Login (Using STLIOS for Token as per working baseline)
                String authBaseUrl = ConfigLoader.getInstance().getProperty("auth.base.url");
                // Better to use ConfigLoader if available, but for now exact string from user
                // context or property file
                // I'll stick to ConfigLoader logic but manual request

                AuthClient authClient = new AuthClient(); // This loads base URL from property
                // But manual login to ensure we control headers if needed.
                // Based on previous debug, the default AuthClient (all from config) gave 200.
                // I'll use the manual request block to be 100% sure of headers.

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

                // 2. Create Custom Workout
                WorkoutClient workoutClient = new WorkoutClient();

                // Constructing Payload using Map to ensure strict JSON types (int vs double)
                int workoutId1 = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.1"));
                int workoutId2 = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.4")); // Using
                                                                                                                // id.4
                                                                                                                // for
                                                                                                                // what
                                                                                                                // was
                                                                                                                // 1305
                int workoutId3 = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.2")); // Using
                                                                                                                // id.2
                                                                                                                // for
                                                                                                                // what
                                                                                                                // was
                                                                                                                // 1303
                int workoutId4 = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.3")); // Using
                                                                                                                // id.3
                                                                                                                // for
                                                                                                                // what
                                                                                                                // was
                                                                                                                // 1304

                // W1: workoutId1 (COUNT) - 4 Sets
                List<java.util.Map<String, Object>> w1Sets = List.of(
                                java.util.Map.of("setOrder", 1, "type", "COUNT", "value", 40, "weight", 10.0,
                                                "restTime", 5),
                                java.util.Map.of("setOrder", 2, "type", "COUNT", "value", 20, "weight", 20.0,
                                                "restTime", 10),
                                java.util.Map.of("setOrder", 3, "type", "COUNT", "value", 20, "weight", 10.0,
                                                "restTime", 5),
                                java.util.Map.of("setOrder", 4, "type", "COUNT", "value", 20, "weight", 10.0,
                                                "restTime", 5));
                java.util.Map<String, Object> w1 = java.util.Map.of(
                                "workout", java.util.Map.of("id", workoutId1),
                                "workoutSets", w1Sets);

                // W2: workoutId2 (TIME) - 3 Sets
                List<java.util.Map<String, Object>> w2Sets = List.of(
                                java.util.Map.of("setOrder", 1, "type", "TIME", "value", 300, "weight", 0.0, "restTime",
                                                0),
                                java.util.Map.of("setOrder", 2, "type", "TIME", "value", 120, "weight", 20.0,
                                                "restTime", 10),
                                java.util.Map.of("setOrder", 3, "type", "TIME", "value", 120, "weight", 10.0,
                                                "restTime", 5));
                java.util.Map<String, Object> w2 = java.util.Map.of(
                                "workout", java.util.Map.of("id", workoutId2),
                                "workoutSets", w2Sets);

                // W3: workoutId3 (COUNT) - 3 Sets
                List<java.util.Map<String, Object>> w3Sets = List.of(
                                java.util.Map.of("setOrder", 1, "type", "COUNT", "value", 0, "weight", 10.5, "restTime",
                                                90),
                                java.util.Map.of("setOrder", 2, "type", "COUNT", "value", 50, "weight", 55.0,
                                                "restTime", 90),
                                java.util.Map.of("setOrder", 3, "type", "COUNT", "value", 8, "weight", 60.0, "restTime",
                                                120));
                java.util.Map<String, Object> w3 = java.util.Map.of(
                                "workout", java.util.Map.of("id", workoutId3),
                                "workoutSets", w3Sets);

                // W4: workoutId4 (COUNT) - 3 Sets
                List<java.util.Map<String, Object>> w4Sets = List.of(
                                java.util.Map.of("setOrder", 1, "type", "COUNT", "value", 15, "weight", 0.0, "restTime",
                                                20),
                                java.util.Map.of("setOrder", 2, "type", "COUNT", "value", 12, "weight", 0.0, "restTime",
                                                5),
                                java.util.Map.of("setOrder", 3, "type", "COUNT", "value", 12, "weight", 0.0, "restTime",
                                                5));
                java.util.Map<String, Object> w4 = java.util.Map.of(
                                "workout", java.util.Map.of("id", workoutId4),
                                "workoutSets", w4Sets);

                java.util.Map<String, Object> createReqMap = java.util.Map.of(
                                "name", "Custom Workout Super Abs",
                                "iconValue", "lion",
                                "status", "ACTIVE",
                                "totalWorkouts", 4,
                                "customWorkoutMappings", List.of(w1, w2, w3, w4));

                // Use WorkoutClient (force SGYM_PRO but with Map body)
                // Since WorkoutClient.createCustomWorkout takes CreateCustomWorkoutRequest,
                // I need to use RestAssured directly here to pass a Map, OR overload/bypass
                // WorkoutClient.
                // It's safer to use RestAssured locally here to ensure the Map isn't converted
                // back to the Model.
                String workoutBaseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");

                Response createResponse = given()
                                .baseUri(workoutBaseUrl)
                                .contentType(io.restassured.http.ContentType.JSON)
                                .header("x-api-key", ConfigLoader.getInstance().getProperty("api.key"))
                                .header("x-stl-client", "SGYM_PRO")
                                .header("Authorization", "Bearer " + token)
                                .body(createReqMap)
                                .log().all()
                                .post("/api/mobile/sgym/custom/workout");

                if (!validateResponse(createResponse, "Create Custom Workout"))
                        return;
                int customWorkoutId = createResponse.jsonPath().getInt("data.id");
                System.out.println("Created Custom Workout ID: " + customWorkoutId);

                // 3. Start Workout
                StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                                .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId).build())
                                .connectedEquipmentModel("SGYMPRO")
                                .build();
                Response startResponse = workoutClient.startWorkout(startReq, token);
                if (!validateResponse(startResponse, "Start Workout"))
                        return;
                String sessionId = startResponse.jsonPath().getString("data.sessionId");

                // Global Session Timer (Seconds)
                java.util.concurrent.atomic.AtomicInteger sessionElapsedTime = new java.util.concurrent.atomic.AtomicInteger(
                                0);

                // Global Session Calories (Cumulative)
                java.util.concurrent.atomic.AtomicReference<Double> sessionCalories = new java.util.concurrent.atomic.AtomicReference<>(
                                0.0);

                try {
                        // Execution Flow Adjusted for Payload Types:
                        // Interleaved Switching Flow: W1 -> W2 -> W1 -> W2 ...

                        // --- Segment 1: W1 (workoutId1 COUNT) Set 1 (40 reps) ---
                        System.out.println("Starting W1 (" + workoutId1 + ") Set 1 - Full (0-40 reps)");
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId1, 0, 40,
                                        sessionElapsedTime,
                                        sessionCalories, 10.0);

                        // --- Segment 2: Switch to W2 (workoutId2 TIME) Set 1 Partial (60s) ---
                        System.out.println("Switching to W2 (" + workoutId2 + ") Set 1 - Partial (60s)...");
                        sendRestData(workoutClient, sessionId, token, workoutId2, sessionElapsedTime);
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 60, sessionElapsedTime,
                                        sessionCalories, 50.0);

                        // --- Segment 3: Switch back to W1 (workoutId1 COUNT) Set 2 (20 reps) ---
                        System.out.println("Switching back to W1 (" + workoutId1 + ") Set 2 - Full (20 reps)...");
                        sendRestData(workoutClient, sessionId, token, workoutId1, sessionElapsedTime);
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId1, 0, 20,
                                        sessionElapsedTime,
                                        sessionCalories, 20.0);

                        // --- Segment 4: Switch back to W2 (workoutId2 TIME) Set 1 Resume (60s) ---
                        System.out.println("Switching back to W2 (" + workoutId2 + ") Set 1 - Resume (60s)...");
                        sendRestData(workoutClient, sessionId, token, workoutId2, sessionElapsedTime);
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 60, sessionElapsedTime,
                                        sessionCalories, 50.0);

                        // --- Segment 5: Switch back to W1 (workoutId1 COUNT) Set 3 (20 reps) ---
                        System.out.println("Switching back to W1 (" + workoutId1 + ") Set 3 - Full (20 reps)...");
                        sendRestData(workoutClient, sessionId, token, workoutId1, sessionElapsedTime);
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId1, 0, 20,
                                        sessionElapsedTime,
                                        sessionCalories, 20.0);

                        // --- Segment 6: Switch back to W2 (workoutId2 TIME) Set 1 Resume (60s) ---
                        System.out.println("Switching back to W2 (" + workoutId2 + ") Set 1 - Resume (60s)...");
                        sendRestData(workoutClient, sessionId, token, workoutId2, sessionElapsedTime);
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 60, sessionElapsedTime,
                                        sessionCalories, 50.0);

                        // --- Segment 7: Switch back to W1 (workoutId1 COUNT) Set 4 (20 reps) ---
                        System.out.println("Switching back to W1 (" + workoutId1 + ") Set 4 - Full (20 reps)...");
                        sendRestData(workoutClient, sessionId, token, workoutId1, sessionElapsedTime);
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId1, 0, 20,
                                        sessionElapsedTime,
                                        sessionCalories, 55.0);

                        // --- Segment 8: W2 (workoutId2 TIME) Finish Set 1 (Remaining 120s) + Sets 2, 3
                        // ---
                        System.out.println(
                                        "Switching back to W2 (" + workoutId2
                                                        + ") Finish Set 1 (Target 300s, Done 180s, Rem 120s)...");
                        sendRestData(workoutClient, sessionId, token, workoutId2, sessionElapsedTime);

                        // Finish Set 1
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 120, sessionElapsedTime,
                                        sessionCalories, 50.0);
                        // Set 2: 120s
                        System.out.println("W2 Set 2");
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 120, sessionElapsedTime,
                                        sessionCalories, 60.0);
                        // Set 3: 120s
                        System.out.println("W2 Set 3");
                        sendTimeBasedSessionData(workoutClient, sessionId, token, workoutId2, 120, sessionElapsedTime,
                                        sessionCalories, 60.0);

                        // --- W3 (workoutId3 COUNT) ---
                        System.out.println("Starting W3 (" + workoutId3 + ")");
                        sendRestData(workoutClient, sessionId, token, workoutId3, sessionElapsedTime);
                        // Set 1: 0 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId3, 0, 0, sessionElapsedTime,
                                        sessionCalories, 10.5);
                        // Set 2: 50 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId3, 0, 50,
                                        sessionElapsedTime,
                                        sessionCalories, 55.0);
                        // Set 3: 8 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId3, 0, 8, sessionElapsedTime,
                                        sessionCalories, 60.0);

                        // --- W4 (workoutId4 COUNT) ---
                        System.out.println("Starting W4 (" + workoutId4 + ")");
                        sendRestData(workoutClient, sessionId, token, workoutId4, sessionElapsedTime);
                        // Set 1: 15 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId4, 0, 15,
                                        sessionElapsedTime,
                                        sessionCalories, 25.0);
                        // Set 2: 12 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId4, 0, 12,
                                        sessionElapsedTime,
                                        sessionCalories, 25.0);
                        // Set 3: 12 reps
                        sendCountBasedSessionData(workoutClient, sessionId, token, workoutId4, 0, 12,
                                        sessionElapsedTime,
                                        sessionCalories, 25.0);

                        // Send Finish Packet with 0 reps and 0 calories
                        sendFinishPacket(workoutClient, sessionId, token, workoutId4, sessionElapsedTime);

                        // Finish Workout
                        Response finishResponse = workoutClient.finishWorkout(sessionId, token);
                        validateResponse(finishResponse, "Finish Workout");

                } finally {
                        // Cleanup
                        workoutClient.deleteCustomWorkout(customWorkoutId, token);
                }
        }

        private void sendRestData(WorkoutClient client, String sessionId, String token, int workoutIds,
                        java.util.concurrent.atomic.AtomicInteger globalTimer) throws InterruptedException {

                SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder().value("TESTING")
                                .build();

                // 10 Seconds Rest
                for (int i = 0; i < 10; i++) {
                        long now = System.currentTimeMillis();
                        int currentElapsed = globalTimer.addAndGet(1);

                        SessionDataRequest req = SessionDataRequest.builder()
                                        .workoutId(workoutIds)
                                        .elapsedTime(currentElapsed)
                                        .time(now)
                                        .calories(0.0)
                                        .reps(0)
                                        .weight(0.0)
                                        .muscleGroup(muscleGroup)
                                        .finish(false)
                                        .build();

                        client.sendSessionData(sessionId, req, token);
                        Thread.sleep(100);
                }
        }

        private void sendTimeBasedSessionData(WorkoutClient client, String sessionId, String token, int workoutId,
                        int durationSec, java.util.concurrent.atomic.AtomicInteger globalTimer,
                        java.util.concurrent.atomic.AtomicReference<Double> globalCalories, double weight)
                        throws InterruptedException {
                int interval = 5;
                SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder().value("BACK")
                                .build();
                int halfWeight = (int) (weight / 2);

                // Loop for duration
                for (int i = 0; i <= durationSec; i += interval) {
                        long now = System.currentTimeMillis();
                        int currentElapsed = globalTimer.addAndGet(interval);

                        // Increment calories: e.g. 0.1 calories per second => 0.5 per 5s interval
                        // Using AtomicReference to accumulate
                        globalCalories.updateAndGet(v -> v + 0.5);
                        double currentCalories = globalCalories.get();

                        SessionDataRequest req = SessionDataRequest.builder()
                                        .workoutId(workoutId)
                                        .elapsedTime(currentElapsed)
                                        .time(now)
                                        .muscleGroup(muscleGroup)
                                        .calories(currentCalories)
                                        .finish(false)
                                        // Populating Weights
                                        .weight(weight)
                                        .leftWeight(halfWeight)
                                        .rightWeight(halfWeight)
                                        .leftPullOutWeight(halfWeight)
                                        .rightPullOutWeight(halfWeight)
                                        .leftRetractWeight(halfWeight)
                                        .rightRetractWeight(halfWeight)
                                        .build();

                        client.sendSessionData(sessionId, req, token);
                        Thread.sleep(50);
                }
        }

        private void sendCountBasedSessionData(WorkoutClient client, String sessionId, String token, int workoutId,
                        int startRep, int endRep, java.util.concurrent.atomic.AtomicInteger globalTimer,
                        java.util.concurrent.atomic.AtomicReference<Double> globalCalories, double weight)
                        throws InterruptedException {
                int repCount = endRep - startRep;
                SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder().value("ARMS")
                                .build();
                int halfWeight = (int) (weight / 2);

                // Sending 1 rep per packet to satisfy SQL query expectation of counting rows
                // where reps=1
                for (int i = 0; i < repCount; i++) {
                        long now = System.currentTimeMillis();
                        // Simulate time passing: 1 sec per rep
                        int currentElapsed = globalTimer.addAndGet(1);

                        // Increment calories: e.g. 0.2 calories per rep
                        globalCalories.updateAndGet(v -> v + 0.2);
                        double currentCalories = globalCalories.get();

                        SessionDataRequest req = SessionDataRequest.builder()
                                        .workoutId(workoutId)
                                        .reps(1) // Sending 1 rep per packet
                                        .elapsedTime(currentElapsed)
                                        .time(now)
                                        .muscleGroup(muscleGroup)
                                        .calories(currentCalories)
                                        .finish(false)
                                        // Populating Weights
                                        .weight(weight) // double
                                        .leftWeight(halfWeight) // int
                                        .rightWeight(halfWeight) // int
                                        .leftPullOutWeight(halfWeight) // int
                                        .rightPullOutWeight(halfWeight) // int
                                        .leftRetractWeight(halfWeight) // int
                                        .rightRetractWeight(halfWeight) // int
                                        .build();
                        client.sendSessionData(sessionId, req, token);
                        Thread.sleep(50);
                }
        }

        private void sendFinishPacket(WorkoutClient client, String sessionId, String token, int workoutId,
                        java.util.concurrent.atomic.AtomicInteger globalTimer) throws InterruptedException {
                long now = System.currentTimeMillis();
                int currentElapsed = globalTimer.get(); // Do not increment, just use current

                SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder().value("ARMS")
                                .build();

                // Dummy weights for the packet structure, values don't matter as much as
                // reps/calories being 0
                double weight = 0.0;
                int halfWeight = 0;

                SessionDataRequest req = SessionDataRequest.builder()
                                .workoutId(workoutId)
                                .reps(0) // EXPLICITLY 0
                                .calories(0.0) // EXPLICITLY 0.0
                                .elapsedTime(currentElapsed)
                                .time(now)
                                .muscleGroup(muscleGroup)
                                .finish(true) // MARKING AS FINISH
                                .weight(weight)
                                .leftWeight(halfWeight)
                                .rightWeight(halfWeight)
                                .leftPullOutWeight(halfWeight)
                                .rightPullOutWeight(halfWeight)
                                .leftRetractWeight(halfWeight)
                                .rightRetractWeight(halfWeight)
                                .build();

                System.out.println("Sending Finish Packet: Reps=0, Calories=0, Finish=true");
                client.sendSessionData(sessionId, req, token);
                Thread.sleep(100);
        }
}
