package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.hamcrest.Matchers.*;

@Epic("Workout Service")
@Feature("Custom Workout Management")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("workout")
public class CreateCustomWorkoutTest {

        private static AuthClient authClient;
        private static WorkoutClient workoutClient;
        private static String token;
        private static String userId;

        private static int createdWorkoutId;

        @BeforeAll
        static void setup() {
                authClient = new AuthClient();
                workoutClient = new WorkoutClient();

                String email = ConfigLoader.getInstance().getProperty("test.user.email");
                String password = ConfigLoader.getInstance().getProperty("test.user.password");

                LoginRequest loginReq = LoginRequest.builder()
                                .email(email)
                                .password(password)
                                .signUpType("EMAIL")
                                .authMethod("PASSWORD")
                                .build();

                Response response = authClient.login(loginReq);
                response.then().statusCode(200);

                token = response.path("data.token");
                Object userIdObj = response.path("data.userInfo.userId");
                userId = userIdObj != null ? String.valueOf(userIdObj) : null;

                Assertions.assertNotNull(token, "Token should not be null");
                Assertions.assertNotNull(userId, "UserId should not be null");
        }

        @Test
        @Order(1)
        @Story("Create Custom Workout")
        @Description("Verify that a user can successfully create a custom workout with valid details.")
        @DisplayName("Create Custom Workout")
        void testCreateCustomWorkout() {
                String workoutName = "Func Test Workout " + System.currentTimeMillis();
                List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings = new java.util.ArrayList<>();

                // Workout IDs keys from config
                String[] workoutConfigKeys = {
                                "test.workout.id.1", "test.workout.id.2", "test.workout.id.3", "test.workout.id.4"
                };

                for (int i = 0; i < workoutConfigKeys.length; i++) {
                        String key = workoutConfigKeys[i];
                        String workoutIdStr = com.sportstech.api.config.ConfigLoader.getInstance().getProperty(key);
                        Assertions.assertNotNull(workoutIdStr, "Workout ID not found for key: " + key);

                        int workoutId;
                        try {
                                workoutId = Integer.parseInt(workoutIdStr);
                        } catch (NumberFormatException e) {
                                // Fallback or fail if config is bad.
                                // If id.4 is 225 from my update, it should be fine.
                                throw new RuntimeException(
                                                "Invalid workout ID in config for key " + key + ": " + workoutIdStr);
                        }

                        // 3 to 4 sets.
                        // Logic: 3 sets for first two, 4 sets for next two.
                        int numSets = (i < 2) ? 3 : 4;
                        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new java.util.ArrayList<>();

                        for (int j = 1; j <= numSets; j++) {
                                sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                                                .setOrder(j)
                                                .type("TIME")
                                                .value(30 + (j * 5))
                                                .weight(10.0)
                                                .restTime(10)
                                                .build());
                        }

                        mappings.add(CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder()
                                                        .id(workoutId)
                                                        .build())
                                        .workoutSets(sets)
                                        .build());
                }

                CreateCustomWorkoutRequest createReq = CreateCustomWorkoutRequest.builder()
                                .name(workoutName)
                                .iconValue("dumbell")
                                .status("ACTIVE")
                                .totalWorkouts(mappings.size())
                                .customWorkoutMappings(mappings)
                                .build();

                // Logging the request
                try {
                        System.out.println("Create Custom Workout Request Payload:");
                        System.out.println(new com.fasterxml.jackson.databind.ObjectMapper()
                                        .writerWithDefaultPrettyPrinter().writeValueAsString(createReq));
                } catch (Exception e) {
                        System.out.println("Could not serialize request to JSON: " + e.getMessage());
                        System.out.println(createReq.toString());
                }

                Response response = workoutClient.createCustomWorkout(createReq, token);

                // Logging response
                response.prettyPrint();

                response.then()
                                .statusCode(200)
                                .body("message", anyOf(equalTo("Successful"), equalTo("Erfolgreich")))
                                .body("data.id", notNullValue())
                                .body("data.name", equalTo(workoutName));

                createdWorkoutId = response.path("data.id");
                System.out.println("Created Custom Workout ID: " + createdWorkoutId);
        }

        @Test
        @Order(2)
        @Story("Get Custom Workout")
        @Description("Verify that the created custom workout can be retrieved.")
        @DisplayName("Get Created Custom Workout")
        void testGetCreatedCustomWorkout() {
                Assertions.assertTrue(createdWorkoutId > 0, "No workout created to fetch");

                Response response = workoutClient.getCustomWorkout(createdWorkoutId, token);

                response.then()
                                .statusCode(200)
                                .body("message", anyOf(equalTo("Successful"), equalTo("Erfolgreich")))
                                .body("data.id", equalTo(createdWorkoutId));
        }

}
