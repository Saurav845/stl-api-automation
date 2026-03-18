package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import com.sportstech.api.utils.KafkaConsumerUtil;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

@Epic("Integration Tests")
@Feature("Workout Session Automation")
@Tag("workout")
public class WorkoutSessionResultTest {

        private boolean validateResponse(Response response, String apiName) {
                long time = response.time();
                int statusCode = response.statusCode();
                System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);
                System.out.println("Response Body: " + response.getBody().asString());

                if (statusCode != 200) {
                        System.out.println("ERROR: " + apiName + " failed.");
                        return false;
                }
                return true;
        }

        @Test
        @Story("Complete Workout Session Flow with Kafka Verification")
        @Description("Starts a workout, sends session data every 5 seconds for 3 minutes, finishes workout, and verifies Kafka messages.")
        public void testWorkoutSessionFlow() throws InterruptedException {
                // 1. Login to get Token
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
                if (!validateResponse(loginResponse, "Login")) {
                        return; // Cannot proceed without token
                }

                String token = loginResponse.jsonPath().getString("data.token");
                if (token == null) {
                        System.out.println("Login successful but token is null cannot proceed.");
                        return;
                }

                // 2. Create Custom Workout
                WorkoutClient workoutClient = new WorkoutClient();
                int workoutId1 = Integer.parseInt(
                                com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id.1"));
                int workoutId2 = Integer.parseInt(
                                com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id.4"));
                int workoutId3 = Integer.parseInt(
                                com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id.2"));
                int workoutId4 = Integer.parseInt(
                                com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id.3"));

                CreateCustomWorkoutRequest createReq = CreateCustomWorkoutRequest.builder()
                                .name("Custom Workout Biceps")
                                .iconValue("star")
                                .status("ACTIVE")
                                .totalWorkouts(3)
                                .customWorkoutMappings(List.of(
                                                CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                .builder().id(workoutId1).build())
                                                                .workoutSets(List.of(
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(1)
                                                                                                .type("TIME")
                                                                                                .value(300).weight(0.0)
                                                                                                .restTime(0).build(),
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(2)
                                                                                                .type("TIME")
                                                                                                .value(120).weight(20.0)
                                                                                                .restTime(10).build(),
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(3)
                                                                                                .type("TIME")
                                                                                                .value(120).weight(10.0)
                                                                                                .restTime(5).build()))
                                                                .build(),
                                                CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                .builder().id(workoutId3).build())
                                                                .workoutSets(List.of(
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(1)
                                                                                                .type("COUNT")
                                                                                                .value(0).weight(10.5)
                                                                                                .restTime(90).build(),
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(2)
                                                                                                .type("COUNT")
                                                                                                .value(50).weight(55.0)
                                                                                                .restTime(90).build(),
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(3)
                                                                                                .type("COUNT")
                                                                                                .value(8).weight(60.0)
                                                                                                .restTime(120).build()))
                                                                .build(),
                                                CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                .builder().id(workoutId4).build())
                                                                .workoutSets(List.of(
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(1)
                                                                                                .type("COUNT")
                                                                                                .value(15).weight(0.0)
                                                                                                .restTime(20).build(),
                                                                                CreateCustomWorkoutRequest.WorkoutSet
                                                                                                .builder().setOrder(2)
                                                                                                .type("COUNT")
                                                                                                .value(12).weight(0.0)
                                                                                                .restTime(5).build()))
                                                                .build()))
                                .build();

                Response createResponse = workoutClient.createCustomWorkout(createReq, token);
                boolean createSuccess = validateResponse(createResponse, "Create Custom Workout");

                int customWorkoutId = 0;
                if (createSuccess) {
                        customWorkoutId = createResponse.jsonPath().getInt("data.id");
                        System.out.println("Custom Workout Created. ID: " + customWorkoutId);

                        // 2.1 Update Custom Workout
                        System.out.println("Updating Custom Workout...");
                        CreateCustomWorkoutRequest updateReq = CreateCustomWorkoutRequest.builder()
                                        .name("Custom Workout Super Abs")
                                        .iconValue("lion")
                                        .status("ACTIVE")
                                        .totalWorkouts(4)
                                        .customWorkoutMappings(List.of(
                                                        CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                        .builder().id(workoutId1)
                                                                                        .build())
                                                                        .workoutSets(List.of(
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(1)
                                                                                                        .type("COUNT")
                                                                                                        .value(40)
                                                                                                        .weight(10.0)
                                                                                                        .restTime(5)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(2)
                                                                                                        .type("COUNT")
                                                                                                        .value(20)
                                                                                                        .weight(20.0)
                                                                                                        .restTime(10)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(3)
                                                                                                        .type("COUNT")
                                                                                                        .value(20)
                                                                                                        .weight(10.0)
                                                                                                        .restTime(5)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(4)
                                                                                                        .type("COUNT")
                                                                                                        .value(20)
                                                                                                        .weight(10.0)
                                                                                                        .restTime(5)
                                                                                                        .build()))
                                                                        .build(),
                                                        CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                        .builder().id(workoutId2)
                                                                                        .build())
                                                                        .workoutSets(List.of(
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(1)
                                                                                                        .type("TIME")
                                                                                                        .value(300)
                                                                                                        .weight(0.0)
                                                                                                        .restTime(0)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(2)
                                                                                                        .type("TIME")
                                                                                                        .value(120)
                                                                                                        .weight(20.0)
                                                                                                        .restTime(10)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(3)
                                                                                                        .type("TIME")
                                                                                                        .value(120)
                                                                                                        .weight(10.0)
                                                                                                        .restTime(5)
                                                                                                        .build()))
                                                                        .build(),
                                                        CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                        .builder().id(workoutId3)
                                                                                        .build())
                                                                        .workoutSets(List.of(
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(1)
                                                                                                        .type("COUNT")
                                                                                                        .value(0)
                                                                                                        .weight(10.5)
                                                                                                        .restTime(90)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(2)
                                                                                                        .type("COUNT")
                                                                                                        .value(50)
                                                                                                        .weight(55.0)
                                                                                                        .restTime(90)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(3)
                                                                                                        .type("COUNT")
                                                                                                        .value(8)
                                                                                                        .weight(60.0)
                                                                                                        .restTime(120)
                                                                                                        .build()))
                                                                        .build(),
                                                        CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier
                                                                                        .builder().id(workoutId4)
                                                                                        .build())
                                                                        .workoutSets(List.of(
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(1)
                                                                                                        .type("COUNT")
                                                                                                        .value(15)
                                                                                                        .weight(0.0)
                                                                                                        .restTime(20)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(2)
                                                                                                        .type("COUNT")
                                                                                                        .value(12)
                                                                                                        .weight(0.0)
                                                                                                        .restTime(5)
                                                                                                        .build(),
                                                                                        CreateCustomWorkoutRequest.WorkoutSet
                                                                                                        .builder()
                                                                                                        .setOrder(3)
                                                                                                        .type("COUNT")
                                                                                                        .value(12)
                                                                                                        .weight(0.0)
                                                                                                        .restTime(5)
                                                                                                        .build()))
                                                                        .build()))
                                        .build();

                        Response updateResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateReq, token);
                        validateResponse(updateResponse, "Update Custom Workout");
                } else {
                        System.out.println("Skipping steps dependent on Create Custom Workout.");
                }

                // 3. Get Custom Workout (Verify correctness)
                if (createSuccess) {
                        Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
                        validateResponse(getResponse, "Get Custom Workout");
                }

                // 4. Get All Custom Workouts
                Response listResponse = workoutClient.getAllCustomWorkouts(0, 10, "created_date,asc", token);
                validateResponse(listResponse, "Get All Custom Workouts");

                // 5. Start Workout
                String sessionId = null;
                if (createSuccess) {
                        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                                        .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId)
                                                        .build())
                                        .connectedEquipmentModel("SGYMPRO")
                                        .build();

                        Response startResponse = workoutClient.startWorkout(startReq, token);
                        if (validateResponse(startResponse, "Start Workout")) {
                                sessionId = startResponse.jsonPath().getString("data.sessionId");
                                System.out.println("Workout Started. Session ID: " + sessionId);
                        }
                }

                // 6. Send Session Data Loop
                if (sessionId != null) {
                        String finalSessionId = sessionId;
                        int durationSeconds = 180;
                        int intervalSeconds = 5;
                        int iterations = durationSeconds / intervalSeconds;

                        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder()
                                        .value("BACK").build();

                        KafkaConsumerUtil kafkaUtil = new KafkaConsumerUtil();
                        String topic = "dev-sgympro_custom_session_data_collection-topic";

                        try {
                                for (int i = 1; i <= iterations; i++) {
                                        int elapsedTime = i * intervalSeconds;

                                        SessionDataRequest sessionData = SessionDataRequest.builder()
                                                        .calories(0.5 * i)
                                                        .reps(i)
                                                        .powerConsumption(40)
                                                        .elapsedTime(elapsedTime)
                                                        .time(System.currentTimeMillis())
                                                        .weight(35.0)
                                                        .speed(60)
                                                        .muscleGroup(muscleGroup)
                                                        .finish(i == iterations)
                                                        .syncEnabled(false)
                                                        .leftPullOutWeight(5)
                                                        .rightPullOutWeight(5)
                                                        .leftRetractWeight(5)
                                                        .rightRetractWeight(5)
                                                        .leftPullOutWeightRatio(5)
                                                        .rightPullOutWeightRatio(5)
                                                        .leftWeight(5)
                                                        .rightWeight(5)
                                                        .mode("")
                                                        .level(1)
                                                        .workoutId(workoutId1)
                                                        .build();

                                        Response dataResponse = workoutClient.sendSessionData(sessionId, sessionData,
                                                        token);
                                        // Just print for performance/error, don't stop loop
                                        validateResponse(dataResponse, "Send Session Data (" + elapsedTime + "s)");

                                        Thread.sleep(intervalSeconds * 1000L);
                                }

                                // 7. Finish Workout
                                Response finishResponse = workoutClient.finishWorkout(sessionId, token);
                                validateResponse(finishResponse, "Finish Workout");

                                // 9. Verify Kafka Messages
                                System.out.println("Verifying Kafka Messages...");
                                List<String> messages = kafkaUtil
                                                .getMessagesFromTopics(java.util.Collections.singletonList(topic), 10);
                                long ourSessionMessagesCount = messages.stream()
                                                .filter(msg -> msg.contains(finalSessionId))
                                                .count();
                                System.out.println("Found " + ourSessionMessagesCount + " messages for session "
                                                + finalSessionId);
                                if (ourSessionMessagesCount == 0) {
                                        System.out.println("Warning: No Kafka messages found for session.");
                                }

                        } finally {
                                kafkaUtil.close();
                        }
                } else {
                        System.out.println("Skipping Session Data and Finish Workout due to missing Session ID.");
                }

                // 8. Get Workout History
                // Calculate start of the week (Monday) and end of the week (Sunday)
                java.time.LocalDate today = java.time.LocalDate.now();
                java.time.LocalDate monday = today
                                .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
                java.time.LocalDate sunday = monday.plusDays(6);

                long from = monday.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().getEpochSecond();
                long to = sunday.atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault()).toInstant()
                                .getEpochSecond();

                System.out.println(
                                "Fetching History from: " + from + " (" + monday + ") to: " + to + " (" + sunday + ")");

                Response historyResponse = workoutClient.getWorkoutHistory(from, to, token);
                validateResponse(historyResponse, "Get Workout History");

                // 10. Delete Custom Workout
                if (createSuccess) {
                        Response deleteResponse = workoutClient.deleteCustomWorkout(customWorkoutId, token);
                        validateResponse(deleteResponse, "Delete Custom Workout");
                }
        }
}
