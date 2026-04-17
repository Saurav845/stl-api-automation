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

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.sportstech.api.base.BaseApiTest.assertStatus;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Service")
@Feature("Custom Workout Management")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("workout")
public class CreateCustomWorkoutTest {

        private static final String SGYM_WORKOUT_SEARCH = "published=in=(false,true)";
        private static final String SGYM_WORKOUT_SORT = "id,asc";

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

                // Workout IDs keys from config based on environment
                String env = com.sportstech.api.config.ConfigLoader.getInstance().getEnv();
                int workoutCount = 27;
                String[] workoutConfigKeys = new String[workoutCount];
                for (int i = 0; i < workoutCount; i++) {
                        workoutConfigKeys[i] = "test.workout.id." + (i + 1);
                }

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

                        // Logic: exactly 10 sets as requested
                        int numSets = 10;
                        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new java.util.ArrayList<>();
                        String[] modes = {"STANDARD", "ELASTIC", "ISOKINETIC", "ECCENTRIC"};

                        for (int j = 1; j <= numSets; j++) {
                                String mode = modes[(j - 1) % 4];
                                Integer level = "STANDARD".equals(mode) ? null : ((j % 7) + 1);
                                String type = (j % 2 == 0) ? "COUNT" : "TIME";
                                double weight = Math.min(60.0, Math.max(2.5, j * 5.0));

                                sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                                                .setOrder(j)
                                                .type(type)
                                                .value(30 + (j * 5))
                                                .weight(weight)
                                                .restTime(30)
                                                .mode(mode)
                                                .level(level)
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

        @Test
        @Order(3)
        @Story("Selected workouts are prioritized in SGym workout view")
        @Description("Verifies selectedIds moves selected workouts to the top while keeping pagination metadata and existing sort behavior intact.")
        @DisplayName("Validate selectedIds prioritization in SGym workout view")
        void testSgymWorkoutViewPrioritizesSelectedWorkouts() {
                Response baselineResponse = workoutClient.getSgymWorkoutView(0, 20, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, null, token);
                assertStatus(baselineResponse, 200, "Baseline SGym workout view should return 200");

                List<Map<String, Object>> baselineContent = baselineResponse.jsonPath().getList("data.content");
                assertNotNull(baselineContent, "Baseline content should not be null");
                assertTrue(baselineContent.size() >= 6, "Need at least 6 workouts to validate selectedIds ordering");

                List<Integer> selectedIds = List.of(
                                toInt(baselineContent.get(5).get("id")),
                                toInt(baselineContent.get(2).get("id")),
                                toInt(baselineContent.get(4).get("id")));

                Response prioritizedResponse = workoutClient.getSgymWorkoutView(0, 20, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, selectedIds, token);
                assertStatus(prioritizedResponse, 200, "Prioritized SGym workout view should return 200");
                assertEquals(200, prioritizedResponse.jsonPath().getInt("status"), "Response body status should be 200");

                List<Map<String, Object>> prioritizedContent = prioritizedResponse.jsonPath().getList("data.content");
                assertNotNull(prioritizedContent, "Prioritized content should not be null");
                assertFalse(prioritizedContent.isEmpty(), "Prioritized content should not be empty");

                List<Integer> actualIds = extractWorkoutIds(prioritizedContent);
                List<Integer> actualSelectedPrefix = actualIds.subList(0, selectedIds.size());
                assertEquals(new LinkedHashSet<>(selectedIds), new LinkedHashSet<>(actualSelectedPrefix),
                                "Selected workouts should occupy the first positions of the page");

                List<Integer> expectedSuffixOrder = baselineContent.stream()
                                .map(item -> toInt(item.get("id")))
                                .filter(id -> !selectedIds.contains(id))
                                .collect(Collectors.toList());
                List<Integer> actualSuffixOrder = actualIds.subList(selectedIds.size(), actualIds.size());
                assertEquals(expectedSuffixOrder, actualSuffixOrder,
                                "Non-selected workouts should continue to follow the existing sorted order");

                assertEquals(baselineResponse.jsonPath().getInt("data.totalElements"),
                                prioritizedResponse.jsonPath().getInt("data.totalElements"),
                                "totalElements should remain unchanged");
                assertEquals(baselineResponse.jsonPath().getInt("data.totalPages"),
                                prioritizedResponse.jsonPath().getInt("data.totalPages"),
                                "totalPages should remain unchanged");
                assertEquals(baselineResponse.jsonPath().getInt("data.numberOfElements"),
                                prioritizedResponse.jsonPath().getInt("data.numberOfElements"),
                                "numberOfElements should remain unchanged for the same page size");
                assertSortedAscendingById(prioritizedContent, selectedIds.size());
        }

        @Test
        @Order(4)
        @Story("Null or empty selectedIds keeps existing SGym workout view behavior")
        @Description("Verifies that omitting selectedIds or passing an empty value does not change the response order or pagination data.")
        @DisplayName("Validate null and empty selectedIds keep behavior unchanged")
        void testSgymWorkoutViewWithNullOrEmptySelectedIdsBehavesAsBaseline() {
                Response baselineResponse = workoutClient.getSgymWorkoutView(0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, null, token);
                Response emptySelectedIdsResponse = workoutClient.getSgymWorkoutViewWithRawSelectedIds(0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, "", token);

                assertStatus(baselineResponse, 200, "Baseline SGym workout view should return 200");
                assertStatus(emptySelectedIdsResponse, 200, "Empty selectedIds SGym workout view should return 200");

                assertEquals(extractWorkoutIds(baselineResponse.jsonPath().getList("data.content")),
                                extractWorkoutIds(emptySelectedIdsResponse.jsonPath().getList("data.content")),
                                "Empty selectedIds should behave the same as not sending selectedIds");
                assertEquals(baselineResponse.jsonPath().getInt("data.totalElements"),
                                emptySelectedIdsResponse.jsonPath().getInt("data.totalElements"),
                                "Pagination totalElements should remain unchanged");
                assertEquals(baselineResponse.jsonPath().getInt("data.totalPages"),
                                emptySelectedIdsResponse.jsonPath().getInt("data.totalPages"),
                                "Pagination totalPages should remain unchanged");
        }

        @Test
        @Order(5)
        @Story("Invalid selectedIds input is handled safely")
        @Description("Verifies malformed selectedIds does not result in a server error or corrupted payload.")
        @DisplayName("Validate malformed selectedIds is handled safely")
        void testSgymWorkoutViewRejectsMalformedSelectedIds() {
                Response response = workoutClient.getSgymWorkoutViewWithRawSelectedIds(
                                0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, "abc,1,@2", token);

                assertTrue(response.statusCode() < 500,
                                "Malformed selectedIds should be handled safely without a server error: "
                                                + response.statusCode() + " body=" + response.body().asString());

                if (response.statusCode() == 200) {
                        assertEquals(200, response.jsonPath().getInt("status"),
                                        "Successful malformed-selectedIds handling should still carry status 200 in body");
                        assertNotNull(response.jsonPath().getList("data.content"),
                                        "Content should still be returned when malformed selectedIds is tolerated");
                }
        }

        @Test
        @Order(6)
        @Story("Unknown selectedIds do not corrupt workout view response")
        @Description("Verifies non-existent workout IDs in selectedIds do not change the baseline order or pagination metadata.")
        @DisplayName("Validate unknown selectedIds does not disturb ordering")
        void testSgymWorkoutViewWithUnknownSelectedIdsFallsBackGracefully() {
                Response baselineResponse = workoutClient.getSgymWorkoutView(0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, null, token);
                Response unknownSelectedIdsResponse = workoutClient.getSgymWorkoutView(0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT,
                                List.of(999999991, 999999992), token);

                assertStatus(baselineResponse, 200, "Baseline SGym workout view should return 200");
                assertStatus(unknownSelectedIdsResponse, 200, "Unknown selectedIds should still return 200");

                assertEquals(extractWorkoutIds(baselineResponse.jsonPath().getList("data.content")),
                                extractWorkoutIds(unknownSelectedIdsResponse.jsonPath().getList("data.content")),
                                "Unknown selectedIds should not change the response order");
                assertEquals(baselineResponse.jsonPath().getInt("data.totalElements"),
                                unknownSelectedIdsResponse.jsonPath().getInt("data.totalElements"),
                                "Unknown selectedIds should not alter pagination totals");
        }

        @Test
        @Order(7)
        @Story("Duplicate selectedIds do not duplicate workouts in response")
        @Description("Verifies repeated selectedIds still produce a unique response ordering with selected workouts pinned to the top.")
        @DisplayName("Validate duplicate selectedIds does not duplicate workouts")
        void testSgymWorkoutViewHandlesDuplicateSelectedIds() {
                Response baselineResponse = workoutClient.getSgymWorkoutView(0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT, null, token);
                assertStatus(baselineResponse, 200, "Baseline SGym workout view should return 200");

                List<Map<String, Object>> baselineContent = baselineResponse.jsonPath().getList("data.content");
                assertNotNull(baselineContent, "Baseline content should not be null");
                assertTrue(baselineContent.size() >= 3, "Need at least 3 workouts to validate duplicate selectedIds");

                int selectedWorkoutId = toInt(baselineContent.get(2).get("id"));

                Response duplicateSelectedIdsResponse = workoutClient.getSgymWorkoutViewWithRawSelectedIds(
                                0, 10, SGYM_WORKOUT_SEARCH, SGYM_WORKOUT_SORT,
                                selectedWorkoutId + "," + selectedWorkoutId + "," + selectedWorkoutId, token);
                assertStatus(duplicateSelectedIdsResponse, 200, "Duplicate selectedIds should still return 200");

                List<Map<String, Object>> prioritizedContent = duplicateSelectedIdsResponse.jsonPath().getList("data.content");
                List<Integer> actualIds = extractWorkoutIds(prioritizedContent);

                assertEquals(selectedWorkoutId, actualIds.get(0),
                                "Duplicated selected workout should be pinned to the top");
                assertEquals(new LinkedHashSet<>(actualIds).size(), actualIds.size(),
                                "Response should not contain duplicated workout entries");
        }

        private static List<Integer> extractWorkoutIds(List<Map<String, Object>> content) {
                assertNotNull(content, "Workout content should not be null");
                return content.stream()
                                .map(item -> toInt(item.get("id")))
                                .collect(Collectors.toList());
        }

        private static int toInt(Object value) {
                assertNotNull(value, "Workout id value should not be null");
                if (value instanceof Number) {
                        return ((Number) value).intValue();
                }
                return Integer.parseInt(String.valueOf(value));
        }

        private static void assertSortedAscendingById(List<Map<String, Object>> content, int startIndex) {
                List<Integer> ids = content.stream()
                                .skip(startIndex)
                                .map(item -> toInt(item.get("id")))
                                .collect(Collectors.toList());

                List<Integer> sortedIds = ids.stream()
                                .sorted(Comparator.naturalOrder())
                                .collect(Collectors.toList());

                assertEquals(sortedIds, ids,
                                "Non-selected workouts should continue to follow id ascending order");
        }

        @Test
        @Order(8)
        @Story("Create Custom Workout with more than 10 sets")
        @Description("Verify behavior when creating custom workout with more than 10 sets.")
        @DisplayName("Create Custom Workout > 10 Sets")
        void testCreateCustomWorkoutWithMoreThanTenSets() {
                String workoutName = "Extra Sets Workout " + System.currentTimeMillis();
                List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings = new java.util.ArrayList<>();

                int workoutId = Integer.parseInt(com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id.1"));

                int numSets = 15; // passing more than 10 sets
                List<CreateCustomWorkoutRequest.WorkoutSet> sets = new java.util.ArrayList<>();
                String[] modes = {"STANDARD", "ELASTIC", "ISOKINETIC", "ECCENTRIC"};

                for (int j = 1; j <= numSets; j++) {
                        String mode = modes[(j - 1) % 4];
                        Integer level = "STANDARD".equals(mode) ? null : ((j % 7) + 1);
                        String type = (j % 2 == 0) ? "COUNT" : "TIME";
                        double weight = Math.min(60.0, Math.max(2.5, j * 5.0));

                        sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                                        .setOrder(j)
                                        .type(type)
                                        .value(30 + (j * 5))
                                        .weight(weight)
                                        .restTime(30)
                                        .mode(mode)
                                        .level(level)
                                        .build());
                }

                mappings.add(CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder()
                                                .id(workoutId)
                                                .build())
                                .workoutSets(sets)
                                .build());

                CreateCustomWorkoutRequest createReq = CreateCustomWorkoutRequest.builder()
                                .name(workoutName)
                                .iconValue("dumbell")
                                .status("ACTIVE")
                                .totalWorkouts(mappings.size())
                                .customWorkoutMappings(mappings)
                                .build();

                System.out.println("Passing > 10 sets check:");
                Response response = workoutClient.createCustomWorkout(createReq, token);
                response.prettyPrint();

                org.junit.jupiter.api.Assertions.assertTrue(response.statusCode() < 500, "Validation of more than 10 sets should not yield server error.");
        }

        @Test
        @Order(9)
        @Story("Edit Custom Workout")
        @Description("Verify that a user can successfully edit a custom workout with environment specific mappings.")
        @DisplayName("Edit Custom Workout")
        void testEditCustomWorkoutWithEnvironmentSpecificPayload() {
                String workoutName = "Initial Create To Edit";
                List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings = new java.util.ArrayList<>();

                String env = com.sportstech.api.config.ConfigLoader.getInstance().getEnv();
                int workoutCount = 27;
                for (int i = 0; i < workoutCount; i++) {
                        int workoutId = Integer.parseInt(com.sportstech.api.config.ConfigLoader.getInstance().getProperty("test.workout.id." + (i + 1)));

                        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new java.util.ArrayList<>();
                        String[] modes = {"STANDARD", "ELASTIC", "ISOKINETIC", "ECCENTRIC"};

                        for (int j = 1; j <= 10; j++) {
                                String mode = modes[(j - 1) % 4];
                                Integer level = "STANDARD".equals(mode) ? null : ((j % 7) + 1);
                                String type = (j % 2 == 0) ? "COUNT" : "TIME";
                                double weight = Math.min(60.0, Math.max(2.5, j * 5.0));

                                sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                                                .setOrder(j)
                                                .type(type)
                                                .value(30 + (j * 5))
                                                .weight(weight)
                                                .restTime(30)
                                                .mode(mode)
                                                .level(level)
                                                .build());
                        }

                        mappings.add(CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                                        .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(workoutId).build())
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

                Response createResponse = workoutClient.createCustomWorkout(createReq, token);
                assertStatus(createResponse, 200, "Create Custom Workout failed");
                
                int customWorkoutId = createResponse.jsonPath().getInt("data.id");

                try {
                        CreateCustomWorkoutRequest editRequest = CreateCustomWorkoutRequest.builder()
                                        .name("Deepak")
                                        .iconValue("icon_muscle")
                                        .status("ACTIVE")
                                        .isFavourite(true)
                                        .totalWorkouts(mappings.size())
                                        .customWorkoutMappings(mappings)
                                        .build();

                        Response editResponse = workoutClient.updateCustomWorkout(customWorkoutId, editRequest, token);
                        assertStatus(editResponse, 200, "Edit custom workout should return 200");
                } finally {
                        workoutClient.deleteCustomWorkout(customWorkoutId, token);
                }
        }
}
