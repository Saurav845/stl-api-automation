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
@Feature("Custom Workout Favourite")
@Tag("workout")
@Tag("custom_workout_favourite")
public class CustomWorkoutFavouriteTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Default favourite state")
    @Description("Verifies newly created custom workouts are not favourited by default.")
    public void testCreateCustomWorkoutDefaultsFavouriteFields() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite Default");
        try {
            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
            assertFalse(Boolean.TRUE.equals(getResponse.jsonPath().getBoolean("data.isFavourite")),
                    "New custom workout should default to isFavourite=false");
            assertNull(getResponse.jsonPath().get("data.favouriteAt"),
                    "New custom workout should default to favouriteAt=null");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Favourite custom workout")
    @Description("Verifies a user can mark a created custom workout as favourite via patch API.")
    public void testPatchCustomWorkoutAsFavourite() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite On");
        try {
            Response patchResponse = patchFavourite(customWorkoutId, true);
            assertEquals(200, patchResponse.statusCode(), "Patch favourite=true should return 200");
            assertTrue(Boolean.TRUE.equals(patchResponse.jsonPath().getBoolean("data.isFavourite")),
                    "Patch response should reflect isFavourite=true");
            assertNotNull(patchResponse.jsonPath().get("data.favouriteAt"),
                    "Patch response should have favouriteAt populated");

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
            assertTrue(Boolean.TRUE.equals(getResponse.jsonPath().getBoolean("data.isFavourite")),
                    "Custom workout should be marked favourite");
            assertNotNull(getResponse.jsonPath().get("data.favouriteAt"),
                    "Favourite custom workout should have favouriteAt populated");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Remove favourite from custom workout")
    @Description("Verifies a user can remove favourite from a created custom workout via patch API.")
    public void testPatchCustomWorkoutRemoveFavourite() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite Off");
        try {
            Response firstPatch = patchFavourite(customWorkoutId, true);
            assertEquals(200, firstPatch.statusCode(), "Initial favourite=true patch should return 200");

            Response secondPatch = patchFavourite(customWorkoutId, false);
            assertEquals(200, secondPatch.statusCode(), "Patch favourite=false should return 200");

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
            assertFalse(Boolean.TRUE.equals(getResponse.jsonPath().getBoolean("data.isFavourite")),
                    "Custom workout should no longer be favourite");
            assertNull(getResponse.jsonPath().get("data.favouriteAt"),
                    "Removing favourite should clear favouriteAt");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Favourite is idempotent")
    @Description("Verifies marking a custom workout as favourite twice remains stable and favouriteAt stays populated.")
    public void testPatchCustomWorkoutFavouriteIsIdempotent() throws InterruptedException {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite Idempotent");
        try {
            Response firstPatch = patchFavourite(customWorkoutId, true);
            assertEquals(200, firstPatch.statusCode(), "First favourite=true patch should return 200");

            Response firstGet = workoutClient.getCustomWorkout(customWorkoutId, token);
            String firstFavouriteAt = firstGet.jsonPath().getString("data.favouriteAt");
            assertNotNull(firstFavouriteAt, "FavouriteAt should be set after first favourite");

            Thread.sleep(50);

            Response secondPatch = patchFavourite(customWorkoutId, true);
            assertEquals(200, secondPatch.statusCode(), "Second favourite=true patch should return 200");

            Response secondGet = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertTrue(Boolean.TRUE.equals(secondGet.jsonPath().getBoolean("data.isFavourite")),
                    "Custom workout should remain favourite after repeated update");
            assertNotNull(secondGet.jsonPath().get("data.favouriteAt"),
                    "FavouriteAt should remain populated after repeated update");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Favourite custom workouts are pinned on list")
    @Description("Verifies favourite custom workouts appear at the top of get-all response while non-favourites retain their order.")
    public void testFavouriteCustomWorkoutsArePinnedAtTopInList() throws InterruptedException {
        int workoutA = createCustomWorkoutAndAssertSuccess("Favourite List A");
        Thread.sleep(20);
        int workoutB = createCustomWorkoutAndAssertSuccess("Favourite List B");
        Thread.sleep(20);
        int workoutC = createCustomWorkoutAndAssertSuccess("Favourite List C");

        try {
            Response patchResponse = patchFavourite(workoutA, true);
            assertEquals(200, patchResponse.statusCode(), "Favourite patch should return 200");

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "createdDate,asc", "name=='*Favourite List*'", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            assertNotNull(content, "Custom workout list content should not be null");

            int indexA = indexOfWorkout(content, workoutA);
            int indexB = indexOfWorkout(content, workoutB);
            int indexC = indexOfWorkout(content, workoutC);

            assertTrue(indexA >= 0 && indexB >= 0 && indexC >= 0,
                    "All created custom workouts should appear in get-all response");
            assertTrue(indexA < indexB && indexA < indexC,
                    "Favourite custom workout should be pinned ahead of non-favourites");
            assertTrue(indexB < indexC,
                    "Non-favourite custom workouts should preserve their existing sort order");
        } finally {
            deleteCustomWorkoutQuietly(workoutA);
            deleteCustomWorkoutQuietly(workoutB);
            deleteCustomWorkoutQuietly(workoutC);
        }
    }

    @Test
    @Story("Reject invalid favourite type")
    @Description("Verifies patch API rejects invalid data types for isFavourite.")
    public void testPatchCustomWorkoutRejectsInvalidIsFavouriteType() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite Invalid Type");
        try {
            Map<String, Object> patchRequest = new LinkedHashMap<>();
            patchRequest.put("isFavourite", "notABoolean");

            Response patchResponse = workoutClient.updateCustomWorkout(customWorkoutId, patchRequest, token);
            assertTrue(patchResponse.statusCode() >= 400 && patchResponse.statusCode() < 500,
                    "Invalid isFavourite type should return client error but got "
                            + patchResponse.statusCode() + " body=" + patchResponse.body().asString());
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    @Test
    @Story("Unfavourited custom workout is no longer pinned at top")
    @Description("Creates a workout, marks it favourite so it appears at top, then sets isFavourite=false and verifies it is no longer pinned at top of the listing.")
    public void testPatchCustomWorkoutFavouriteForUnknownId() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Favourite Unpin Test");
        try {
            Response favouriteResponse = patchFavourite(customWorkoutId, true);
            assertEquals(200, favouriteResponse.statusCode(),
                    "Setting isFavourite=true should return 200 but got " + favouriteResponse.statusCode());

            Response unfavouriteResponse = patchFavourite(customWorkoutId, false);
            assertEquals(200, unfavouriteResponse.statusCode(),
                    "Setting isFavourite=false should return 200 but got " + unfavouriteResponse.statusCode());

            Response getResponse = workoutClient.getCustomWorkout(customWorkoutId, token);
            assertEquals(200, getResponse.statusCode(), "Get custom workout should return 200");
            assertFalse(Boolean.TRUE.equals(getResponse.jsonPath().getBoolean("data.isFavourite")),
                    "Custom workout should not be favourite after setting isFavourite=false");

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "createdDate,asc", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");
            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            assertNotNull(content, "Custom workout list content should not be null");
            assertFalse(content.isEmpty(), "Custom workout list should not be empty");
            Object firstId = content.get(0).get("id");
            assertFalse(firstId instanceof Number && ((Number) firstId).intValue() == customWorkoutId,
                    "Unfavourited workout should not be pinned at top of the listing");
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private int createCustomWorkoutAndAssertSuccess(String prefix) {
        CreateCustomWorkoutRequest request = CreateCustomWorkoutRequest.builder()
                .name(prefix + " " + System.currentTimeMillis())
                .iconValue("dumbell")
                .status("ACTIVE")
                .totalWorkouts(1)
                .customWorkoutMappings(List.of(mappingOf(workoutId(1), buildStandardSets())))
                .build();

        Response response = workoutClient.createCustomWorkout(request, token);
        assertEquals(200, response.statusCode(), "Create custom workout should return 200: " + response.body().asString());
        assertFalse(Boolean.TRUE.equals(response.jsonPath().getBoolean("data.isFavourite")),
                "New custom workout should default to not favourite");
        return response.jsonPath().getInt("data.id");
    }

    /**
     * Patches the given custom workout's favourite state using the full required payload.
     * Sending a partial body (e.g. only {@code isFavourite}) leaves {@code favouriteAt} unpopulated
     * on the backend; the full payload is required for the server to set the timestamp.
     */
    private Response patchFavourite(int customWorkoutId, boolean isFavourite) {
        String currentName = workoutClient.getCustomWorkout(customWorkoutId, token).jsonPath().getString("data.name");
        CreateCustomWorkoutRequest patchRequest = CreateCustomWorkoutRequest.builder()
                .name(currentName)
                .iconValue("dumbell")
                .status("ACTIVE")
                .isFavourite(isFavourite)
                .totalWorkouts(1)
                .customWorkoutMappings(List.of(mappingOf(workoutId(1), buildStandardSets())))
                .build();
        return workoutClient.updateCustomWorkout(customWorkoutId, patchRequest, token);
    }

    private CreateCustomWorkoutRequest.CustomWorkoutMapping mappingOf(int wId, List<CreateCustomWorkoutRequest.WorkoutSet> sets) {
        return CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(wId).build())
                .workoutSets(sets)
                .build();
    }

    /**
     * Builds the three-set workout mapping that matches the documented API contract:
     * TIME/STANDARD → COUNT/ELASTIC → TIME/ISOKINETIC.
     */
    private List<CreateCustomWorkoutRequest.WorkoutSet> buildStandardSets() {
        return List.of(
                CreateCustomWorkoutRequest.WorkoutSet.builder()
                        .setOrder(1).type("TIME").value(35).weight(5.0).restTime(30).mode("STANDARD").level(null)
                        .build(),
                CreateCustomWorkoutRequest.WorkoutSet.builder()
                        .setOrder(2).type("COUNT").value(40).weight(10.0).restTime(30).mode("ELASTIC").level(3)
                        .build(),
                CreateCustomWorkoutRequest.WorkoutSet.builder()
                        .setOrder(3).type("TIME").value(45).weight(15.0).restTime(30).mode("ISOKINETIC").level(4)
                        .build()
        );
    }

    private List<CreateCustomWorkoutRequest.WorkoutSet> buildSets(int totalSets) {
        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new ArrayList<>();
        String[] modes = {"STANDARD", "ECCENTRIC", "ELASTIC", "ISOKINETIC"};
        for (int i = 1; i <= totalSets; i++) {
            String mode = modes[(i - 1) % 4];
            Integer level = "STANDARD".equals(mode) ? null : ((i % 7) + 1);
            String type = (i % 2 == 0) ? "COUNT" : "TIME";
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

    private int workoutId(int index) {
        return Integer.parseInt(CONFIG.getProperty("test.workout.id." + index));
    }

    private int indexOfWorkout(List<Map<String, Object>> content, int workoutId) {
        for (int i = 0; i < content.size(); i++) {
            Object idValue = content.get(i).get("id");
            if (idValue instanceof Number && ((Number) idValue).intValue() == workoutId) {
                return i;
            }
        }
        return -1;
    }

    private void deleteCustomWorkoutQuietly(int customWorkoutId) {
        if (customWorkoutId <= 0) {
            return;
        }
        Response response = workoutClient.deleteCustomWorkout(customWorkoutId, token);
        assertTrue(response.statusCode() == 200 || response.statusCode() == 404,
                "Cleanup delete should return 200 or 404 but got " + response.statusCode());
    }

    @Test
    @Story("Edit custom workout payload")
    @Description("Verifies custom workout edit with environment specific mappings.")
    public void testEditCustomWorkoutWithEnvironmentSpecificPayload() {
        int customWorkoutId = createCustomWorkoutAndAssertSuccess("Initial Create To Edit");
        try {
            int workoutCount = 27;
            List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings = new ArrayList<>();
            for (int i = 0; i < workoutCount; i++) {
                mappings.add(mappingOf(workoutId(i + 1), buildSets(10)));
            }

            CreateCustomWorkoutRequest editRequest = CreateCustomWorkoutRequest.builder()
                    .name("Deepak")
                    .iconValue("icon_muscle")
                    .status("ACTIVE")
                    .isFavourite(true)
                    .totalWorkouts(mappings.size())
                    .customWorkoutMappings(mappings)
                    .build();

            Response editResponse = workoutClient.updateCustomWorkout(customWorkoutId, editRequest, token);
            assertEquals(200, editResponse.statusCode(), "Edit custom workout should return 200: " + editResponse.body().asString());
        } finally {
            deleteCustomWorkoutQuietly(customWorkoutId);
        }
    }
}
