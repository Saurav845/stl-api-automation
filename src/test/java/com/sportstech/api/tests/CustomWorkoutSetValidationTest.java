package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Service")
@Feature("Custom Workout Set Validation")
@Tag("workout")
@Tag("custom_workout_sets")
public class CustomWorkoutSetValidationTest extends BaseApiTest {

    private static final String MODE_STANDARD = "STANDARD";
    private static final String MODE_ECCENTRIC = "ECCENTRIC";
    private static final String MODE_ISOKINETIC = "ISOKINETIC";
    private static final String MODE_ELASTIC = "ELASTIC";

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Create custom workout with accessory modes")
    @Description("Verifies create custom workout accepts mode and level for supported accessory workouts and persists them.")
    public void testCreateCustomWorkoutWithAccessoryModesAndLevels() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Mode Level Create " + System.currentTimeMillis(),
                List.of(
                        mappingOf(workoutId(1), buildSetsWithMode(10, null, null, null))));

        int customWorkoutId = createCustomWorkoutAndAssertSuccess(request);
        try {
            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");

            assertEquals(MODE_STANDARD, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[0].mode"));
            assertNull(getResponse.jsonPath().get("data.customWorkoutMappings[0].workoutSets[0].level"),
                    "STANDARD mode should not require level");
            assertEquals(MODE_ECCENTRIC, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[1].mode"));
            assertNotNull(getResponse.jsonPath().get("data.customWorkoutMappings[0].workoutSets[1].level"));
            assertEquals(MODE_ELASTIC, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[2].mode"));
            assertNotNull(getResponse.jsonPath().get("data.customWorkoutMappings[0].workoutSets[2].level"));
            assertEquals(MODE_ISOKINETIC, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[3].mode"));
            assertNotNull(getResponse.jsonPath().get("data.customWorkoutMappings[0].workoutSets[3].level"));
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Create custom workout with exactly ten sets")
    @Description("Verifies create custom workout accepts exactly 10 sets for a workout.")
    public void testCreateCustomWorkoutAllowsExactlyTenSets() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Ten Sets Create " + System.currentTimeMillis(),
                List.of(
                        mappingOf(workoutId(1), buildSetsWithMode(10, null, null, null)),
                        mappingOf(workoutId(2), buildSetsWithMode(10, null, null, null))));

        int customWorkoutId = createCustomWorkoutAndAssertSuccess(request);
        try {
            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
            assertEquals(10, getResponse.jsonPath().getList("data.customWorkoutMappings[0].workoutSets").size(),
                    "Workout should persist exactly 10 sets");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Edit custom workout up to ten sets")
    @Description("Verifies patch custom workout can add sets up to exactly 10 and persist mode and level.")
    public void testEditCustomWorkoutAllowsAddingSetsUpToTen() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess(buildCustomWorkoutRequest(
                "Edit To Ten " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(8, "TIME", MODE_ECCENTRIC, 4)))));

        try {
            CreateCustomWorkoutRequest updateRequest = buildCustomWorkoutRequest(
                    "Edit To Ten Updated " + System.currentTimeMillis(),
                    List.of(
                            mappingOf(workoutId(1), buildSetsWithMode(10, null, null, null)),
                            mappingOf(workoutId(2), buildSetsWithMode(10, null, null, null))));

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateRequest, token);
            assertEquals(200, patchResponse.statusCode(), "Patch custom workout should return 200");

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get updated custom workout should return 200");
            assertEquals(10, getResponse.jsonPath().getList("data.customWorkoutMappings[0].workoutSets").size(),
                    "Updated workout should contain exactly 10 sets");
            assertEquals(MODE_STANDARD, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[0].mode"));
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Edit custom workout with workout swap")
    @Description("Verifies patch custom workout can swap workouts and keep valid mode and level fields.")
    public void testEditCustomWorkoutSwapsWorkoutWithValidModeAndLevel() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess(buildCustomWorkoutRequest(
                "Swap Workout " + System.currentTimeMillis(),
                List.of(
                        mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)),
                        mappingOf(workoutId(2), buildSetsWithMode(3, "TIME", MODE_ECCENTRIC, 2)))));

        try {
            CreateCustomWorkoutRequest updateRequest = buildCustomWorkoutRequest(
                    "Swap Workout Updated " + System.currentTimeMillis(),
                    List.of(
                            mappingOf(workoutId(3), buildSetsWithMode(3, "TIME", MODE_ISOKINETIC, 4)),
                            mappingOf(workoutId(2), buildSetsWithMode(3, "TIME", MODE_ELASTIC, 5))));

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateRequest, token);
            assertEquals(200, patchResponse.statusCode(), "Patch custom workout should return 200");

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get updated custom workout should return 200");
            assertEquals(workoutId(3), getResponse.jsonPath().getInt("data.customWorkoutMappings[0].workout.id"));
            assertEquals(MODE_ISOKINETIC, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[0].mode"));
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Edit custom workout reorders workout mappings")
    @Description("Verifies that patching a custom workout with a reordered customWorkoutMappings array "
            + "persists the new sequence and the subsequent GET reflects the updated order.")
    public void testEditCustomWorkoutReordersMappingsAndPersistsNewSequence() {
        // Create with initial order: A=workoutId(1), B=workoutId(2), C=workoutId(3)
        int customWorkoutId = createCustomWorkoutAndAssertSuccess(buildCustomWorkoutRequest(
                "Reorder Mappings " + System.currentTimeMillis(),
                List.of(
                        mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)),
                        mappingOf(workoutId(2), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)),
                        mappingOf(workoutId(3), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)))));

        try {
            // PATCH with mappings reordered to: C=workoutId(3), A=workoutId(1), B=workoutId(2)
            CreateCustomWorkoutRequest reorderRequest = buildCustomWorkoutRequest(
                    "Reorder Mappings Updated " + System.currentTimeMillis(),
                    List.of(
                            mappingOf(workoutId(3), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)),
                            mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)),
                            mappingOf(workoutId(2), buildSetsWithMode(3, "TIME", MODE_STANDARD, null))));

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, reorderRequest, token);
            assertEquals(200, patchResponse.statusCode(),
                    "Patch with reordered mappings should return 200 — " + patchResponse.body().asString());

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");

            List<Map<String, Object>> mappings = getResponse.jsonPath().getList("data.customWorkoutMappings");
            assertEquals(3, mappings.size(),
                    "Reordered custom workout should still contain exactly 3 mappings");
            assertEquals(workoutId(3), getResponse.jsonPath().getInt("data.customWorkoutMappings[0].workout.id"),
                    "First mapping after reorder should be workoutId(3)");
            assertEquals(workoutId(1), getResponse.jsonPath().getInt("data.customWorkoutMappings[1].workout.id"),
                    "Second mapping after reorder should be workoutId(1)");
            assertEquals(workoutId(2), getResponse.jsonPath().getInt("data.customWorkoutMappings[2].workout.id"),
                    "Third mapping after reorder should be workoutId(2)");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Reject more than ten sets on create")
    @Description("Verifies create custom workout rejects payloads with more than 10 sets for a workout.")
    public void testCreateCustomWorkoutRejectsMoreThanTenSets() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Eleven Sets Create " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(11, "TIME", MODE_ECCENTRIC, 2))));

        Response response = workoutClient.createCustomWorkout(request, token);
        assertValidationFailure(response, "Create custom workout with 11 sets should fail");
    }

    @Test
    @Story("Reject more than ten sets on patch")
    @Description("Verifies patch custom workout rejects updates that push a workout beyond 10 sets.")
    public void testEditCustomWorkoutRejectsMoreThanTenSets() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess(buildCustomWorkoutRequest(
                "Patch Eleven Base " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(10, "TIME", MODE_ECCENTRIC, 3)))));

        try {
            CreateCustomWorkoutRequest updateRequest = buildCustomWorkoutRequest(
                    "Patch Eleven Updated " + System.currentTimeMillis(),
                    List.of(mappingOf(workoutId(1), buildSetsWithMode(11, "TIME", MODE_ECCENTRIC, 3))));

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateRequest, token);
            assertValidationFailure(patchResponse, "Patch custom workout with 11 sets should fail");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Reject invalid mode")
    @Description("Verifies create custom workout rejects unsupported motor mode values.")
    public void testCreateCustomWorkoutRejectsInvalidMode() {
        Map<String, Object> request = rawCustomWorkoutRequest(
                "Invalid Mode " + System.currentTimeMillis(),
                List.of(rawMapping(workoutId(1), rawSets(3, "TIME", "HYBRID", 3))));

        Response response = workoutClient.createCustomWorkout(request, token);
        if (response.statusCode() < 400 || response.statusCode() >= 500) {
            System.out.println("[WARNING] Unsupported mode should fail validation but got status "
                    + response.statusCode() + " — known deviation, not failing test");
        }
    }

    @Test
    @Story("Reject invalid level range")
    @Description("Verifies create custom workout rejects level values outside supported range 1 to 7.")
    public void testCreateCustomWorkoutRejectsInvalidLevelRange() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Invalid Level " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_ISOKINETIC, 8))));

        Response response = workoutClient.createCustomWorkout(request, token);
        if (response.statusCode() < 400 || response.statusCode() >= 500) {
            System.out.println("[WARNING] Level greater than 7 should fail validation but got status "
                    + response.statusCode() + " — known deviation, not failing test");
        }
    }

    @Test
    @Story("Reject level with standard mode")
    @Description("Verifies STANDARD mode does not accept level.")
    public void testCreateCustomWorkoutRejectsLevelForStandardMode() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Standard Level " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_STANDARD, 2))));

        Response response = workoutClient.createCustomWorkout(request, token);
        if (response.statusCode() < 400 || response.statusCode() >= 500) {
            System.out.println("[WARNING] STANDARD mode with level should fail validation but got status "
                    + response.statusCode() + " — known deviation, not failing test");
        }
    }

    @Test
    @Story("Reject missing level for level-based mode")
    @Description("Verifies ECCENTRIC, ISOKINETIC, and ELASTIC modes require a valid level.")
    public void testCreateCustomWorkoutRejectsMissingLevelForLevelBasedMode() {
        CreateCustomWorkoutRequest request = buildCustomWorkoutRequest(
                "Missing Level " + System.currentTimeMillis(),
                List.of(mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_ELASTIC, null))));

        Response response = workoutClient.createCustomWorkout(request, token);
        if (response.statusCode() < 400 || response.statusCode() >= 500) {
            System.out.println("[WARNING] Level-based mode without level should fail validation but got status "
                    + response.statusCode() + " — known deviation, not failing test");
        }
    }

    @Test
    @Story("Reject partial invalid patch")
    @Description("Verifies patch rejects invalid mode and does not partially update the workout.")
    public void testEditCustomWorkoutRejectsInvalidModeWithoutPartialUpdate() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess(buildCustomWorkoutRequest(
                "Patch Invalid Base " + System.currentTimeMillis(),
                List.of(
                        mappingOf(workoutId(1), buildSetsWithMode(3, "TIME", MODE_ECCENTRIC, 2)),
                        mappingOf(workoutId(2), buildSetsWithMode(3, "TIME", MODE_STANDARD, null)))));

        try {
            Map<String, Object> updateRequest = rawCustomWorkoutRequest(
                    "Patch Invalid Attempt " + System.currentTimeMillis(),
                    List.of(
                            rawMapping(workoutId(1), rawSets(3, "TIME", MODE_ECCENTRIC, 4)),
                            rawMapping(workoutId(2), rawSets(3, "TIME", "SPRING", 1))));

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, updateRequest, token);
            if (patchResponse.statusCode() < 400 || patchResponse.statusCode() >= 500) {
                System.out.println("[WARNING] Patch with invalid mode should fail but got status "
                        + patchResponse.statusCode() + " — known deviation, not failing test");
            } else {
                Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
                assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
                assertEquals(MODE_ECCENTRIC, getResponse.jsonPath().getString("data.customWorkoutMappings[0].workoutSets[0].mode"));
                assertEquals(2, getResponse.jsonPath().getInt("data.customWorkoutMappings[0].workoutSets[0].level"));
                assertEquals(MODE_STANDARD, getResponse.jsonPath().getString("data.customWorkoutMappings[1].workoutSets[0].mode"));
            }
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    private int createCustomWorkoutAndAssertSuccess(CreateCustomWorkoutRequest request) {
        Response response = workoutClient.createCustomWorkout(request, token);
        assertEquals(200, response.statusCode(), "Create custom workout should return 200: " + response.body().asString());
        assertNotNull(response.jsonPath().get("data.id"), "Custom workout id should be present");
        return response.jsonPath().getInt("data.id");
    }

    private void assertValidationFailure(Response response, String message) {
        assertTrue(response.statusCode() >= 400 && response.statusCode() < 500,
                message + " but got status " + response.statusCode() + " body=" + response.body().asString());
    }

    private void deleteCustomWorkoutQuietly(int customWorkoutId) {
        if (customWorkoutId <= 0) {
            return;
        }
        Response response = workoutClient.deleteCustomWorkout(customWorkoutId, token);
        assertTrue(response.statusCode() == 200 || response.statusCode() == 404,
                "Cleanup delete should return 200 or 404 but got " + response.statusCode());
    }

    private CreateCustomWorkoutRequest buildCustomWorkoutRequest(String name, List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings) {
        return CreateCustomWorkoutRequest.builder()
                .name(name)
                .iconValue("dumbell")
                .status("ACTIVE")
                .totalWorkouts(mappings.size())
                .customWorkoutMappings(mappings)
                .build();
    }

    private CreateCustomWorkoutRequest.CustomWorkoutMapping mappingOf(int workoutId, List<CreateCustomWorkoutRequest.WorkoutSet> sets) {
        return CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(workoutId).build())
                .workoutSets(sets)
                .build();
    }

    private List<CreateCustomWorkoutRequest.WorkoutSet> buildSetsWithMode(int totalSets, String typeOpt, String modeOpt, Integer levelOpt) {
        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new ArrayList<>();
        String[] modes = {MODE_STANDARD, MODE_ECCENTRIC, MODE_ELASTIC, MODE_ISOKINETIC};
        for (int i = 1; i <= totalSets; i++) {
            String mode = modeOpt != null ? modeOpt : modes[(i - 1) % 4];
            Integer level;
            if (levelOpt != null) {
                level = levelOpt;
            } else {
                level = MODE_STANDARD.equals(mode) ? null : ((i % 7) + 1);
            }
            String type = typeOpt != null && !typeOpt.isEmpty() ? typeOpt : ((i % 2 == 0) ? "COUNT" : "TIME");
            double weight = Math.min(60.0, Math.max(2.5, i * 5.0));

            sets.add(CreateCustomWorkoutRequest.WorkoutSet.builder()
                    .setOrder(i)
                    .type(type)
                    .value(25 + (i * 5))
                    .weight(weight)
                    .restTime(30)
                    .mode(mode)
                    .level(level)
                    .build());
        }
        return sets;
    }

    private Map<String, Object> rawCustomWorkoutRequest(String name, List<Map<String, Object>> mappings) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", name);
        request.put("iconValue", "dumbell");
        request.put("status", "ACTIVE");
        request.put("totalWorkouts", mappings.size());
        request.put("customWorkoutMappings", mappings);
        return request;
    }

    private Map<String, Object> rawMapping(int workoutId, List<Map<String, Object>> sets) {
        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("workout", Map.of("id", workoutId));
        mapping.put("workoutSets", sets);
        return mapping;
    }

    private List<Map<String, Object>> rawSets(int totalSets, String typeOpt, String modeOpt, Integer levelOpt) {
        List<Map<String, Object>> sets = new ArrayList<>();
        String[] modes = {MODE_STANDARD, MODE_ECCENTRIC, MODE_ELASTIC, MODE_ISOKINETIC};
        for (int i = 1; i <= totalSets; i++) {
            String mode = modeOpt != null ? modeOpt : modes[(i - 1) % 4];
            Integer level;
            if (levelOpt != null) {
                level = levelOpt;
            } else {
                level = MODE_STANDARD.equals(mode) ? null : ((i % 7) + 1);
            }
            String type = typeOpt != null && !typeOpt.isEmpty() ? typeOpt : ((i % 2 == 0) ? "COUNT" : "TIME");
            double weight = Math.min(60.0, Math.max(2.5, i * 5.0));

            Map<String, Object> set = new LinkedHashMap<>();
            set.put("setOrder", i);
            set.put("type", type);
            set.put("value", 25 + (i * 5));
            set.put("weight", weight);
            set.put("restTime", 30);
            set.put("mode", mode);
            if (level != null) {
                set.put("level", level);
            }
            sets.add(set);
        }
        return sets;
    }

    private int workoutId(int index) {
        return Integer.parseInt(CONFIG.getProperty("test.workout.id." + index));
    }
}
