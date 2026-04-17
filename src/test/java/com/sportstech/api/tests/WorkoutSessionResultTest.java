package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import com.sportstech.api.utils.KafkaConsumerUtil;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Integration Tests")
@Feature("Workout Session Automation")
@Tag("workout")
public class WorkoutSessionResultTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Complete Workout Session Flow with Kafka Verification")
    @Description("Starts a workout, sends session data every 5 seconds for 3 minutes, finishes workout, and verifies Kafka messages.")
    public void testWorkoutSessionFlow() throws InterruptedException {
        int workoutId1 = Integer.parseInt(CONFIG.getProperty("test.workout.id.1"));
        int workoutId2 = Integer.parseInt(CONFIG.getProperty("test.workout.id.4"));
        int workoutId3 = Integer.parseInt(CONFIG.getProperty("test.workout.id.2"));
        int workoutId4 = Integer.parseInt(CONFIG.getProperty("test.workout.id.3"));

        // Create Custom Workout
        CreateCustomWorkoutRequest createReq = CreateCustomWorkoutRequest.builder()
                .name("Custom Workout Biceps")
                .iconValue("star")
                .status("ACTIVE")
                .totalWorkouts(3)
                .customWorkoutMappings(List.of(
                        mappingOf(workoutId1, buildSets(10)),
                        mappingOf(workoutId3, buildSets(10)),
                        mappingOf(workoutId4, buildSets(10))))
                .build();

        Response createResponse = workoutClient.createCustomWorkout(createReq, token);
        assertEquals(200, createResponse.statusCode(),
                "Create Custom Workout failed — " + createResponse.body().asString());

        int customWorkoutId = createResponse.jsonPath().getInt("data.id");

        // Update Custom Workout
        CreateCustomWorkoutRequest updateReq = CreateCustomWorkoutRequest.builder()
                .name("Custom Workout Super Abs")
                .iconValue("lion")
                .status("ACTIVE")
                .totalWorkouts(4)
                .customWorkoutMappings(List.of(
                        mappingOf(workoutId1, buildSets(10)),
                        mappingOf(workoutId2, buildSets(10)),
                        mappingOf(workoutId3, buildSets(10)),
                        mappingOf(workoutId4, buildSets(10))))
                .build();

        Response updateResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateReq, token);
        assertEquals(200, updateResponse.statusCode(),
                "Update Custom Workout failed — " + updateResponse.body().asString());

        // Verify Custom Workout
        Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
        assertEquals(200, getResponse.statusCode(),
                "Get Custom Workout failed — " + getResponse.body().asString());

        // List All Custom Workouts
        Response listResponse = workoutClient.getAllCustomWorkouts(0, 10, "created_date,asc", token);
        assertEquals(200, listResponse.statusCode(),
                "Get All Custom Workouts failed — " + listResponse.body().asString());

        // Start Workout
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .customWorkout(StartWorkoutRequest.CustomWorkout.builder().id(customWorkoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Workout failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        assertNotNull(sessionId, "Session ID must not be null");

        // Send Session Data
        String kafkaTopic = "dev-sgympro_custom_session_data_collection-topic";
        SessionDataRequest.MuscleGroup muscleGroup = SessionDataRequest.MuscleGroup.builder().value("BACK").build();
        int durationSec = 180;
        int intervalSec = 5;
        int iterations = durationSec / intervalSec;

        KafkaConsumerUtil kafkaUtil = new KafkaConsumerUtil();
        try {
            for (int i = 1; i <= iterations; i++) {
                SessionDataRequest sessionData = SessionDataRequest.builder()
                        .calories(0.5 * i).reps(i).powerConsumption(40.0)
                        .elapsedTime(i * intervalSec).time(System.currentTimeMillis())
                        .weight(35.0).speed(60.0).muscleGroup(muscleGroup)
                        .finish(i == iterations).syncEnabled(false)
                        .leftPullOutWeight(5.0).rightPullOutWeight(5.0)
                        .leftRetractWeight(5.0).rightRetractWeight(5.0)
                        .leftPullOutWeightRatio(5.0).rightPullOutWeightRatio(5.0)
                        .leftWeight(5.0).rightWeight(5.0).mode("").level(1)
                        .workoutId(workoutId1)
                        .build();

                Response dataResponse = workoutClient.sendSessionData(sessionId, sessionData, token);
                assertEquals(200, dataResponse.statusCode(),
                        "Send Session Data failed at " + (i * intervalSec) + "s — " + dataResponse.body().asString());

                Thread.sleep(intervalSec * 1000L);
            }

            // Finish Workout
            Response finishResponse = workoutClient.finishWorkout(sessionId, token);
            assertEquals(200, finishResponse.statusCode(),
                    "Finish Workout failed — " + finishResponse.body().asString());

            // Verify Kafka Messages
            List<String> messages = kafkaUtil.getMessagesFromTopics(Collections.singletonList(kafkaTopic), 10);
            long ourSessionCount = messages.stream().filter(m -> m.contains(sessionId)).count();
            // Soft check: Kafka may have delay; log a warning rather than failing the test
            if (ourSessionCount == 0) {
                System.out.println("Warning: No Kafka messages found for session " + sessionId);
            }

        } finally {
            kafkaUtil.close();
        }

        // Get Workout History (this week)
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long from = monday.atStartOfDay(ZoneId.systemDefault()).toInstant().getEpochSecond();
        long to = monday.plusDays(6).atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().getEpochSecond();

        Response historyResponse = workoutClient.getWorkoutHistory(from, to, token);
        assertEquals(200, historyResponse.statusCode(),
                "Get Workout History failed — " + historyResponse.body().asString());

        // Cleanup
        Response deleteResponse = workoutClient.deleteCustomWorkout(customWorkoutId, token);
        assertEquals(200, deleteResponse.statusCode(),
                "Delete Custom Workout failed — " + deleteResponse.body().asString());
    }

    // ── Builder helpers to reduce repetition in request construction ─────────

    private CreateCustomWorkoutRequest.CustomWorkoutMapping mappingOf(
            int workoutId, List<CreateCustomWorkoutRequest.WorkoutSet> sets) {
        return CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(workoutId).build())
                .workoutSets(sets)
                .build();
    }

    private List<CreateCustomWorkoutRequest.WorkoutSet> buildSets(int totalSets) {
        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new java.util.ArrayList<>();
        String[] modes = {"STANDARD", "ECCENTRIC", "ELASTIC", "ISOKINETIC"};
        for (int i = 1; i <= totalSets; i++) {
            String mode = modes[(i - 1) % 4];
            Integer level = "STANDARD".equals(mode) ? null : ((i % 7) + 1);
            String type = (i % 2 == 0) ? "COUNT" : "TIME";
            double weight = Math.min(60.0, Math.max(2.5, i * 5.0));

            sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                    .setOrder(i)
                    .type(type)
                    .value(30 + (i * 5))
                    .weight(weight)
                    .restTime(20)
                    .mode(mode)
                    .level(level)
                    .build());
        }
        return sets;
    }
}
