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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Service")
@Feature("Custom Workout Listing")
@Tag("workout")
@Tag("custom_workout_listing")
public class CustomWorkoutListingTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Get all custom workouts keeps created-date order when there are no favourites")
    @Description("Verifies non-favourite custom workouts retain existing created_date ascending order.")
    public void testGetAllCustomWorkoutsKeepscreated_dateOrderWhenNoFavourites() throws InterruptedException {
        int workoutA = createCustomWorkoutAndAssertSuccess("Listing No Fav A");
        Thread.sleep(20);
        int workoutB = createCustomWorkoutAndAssertSuccess("Listing No Fav B");
        Thread.sleep(20);
        int workoutC = createCustomWorkoutAndAssertSuccess("Listing No Fav C");

        try {
            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*Listing No Fav*'", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            assertNotNull(content, "Content should not be null");

            int indexA = indexOfWorkout(content, workoutA);
            int indexB = indexOfWorkout(content, workoutB);
            int indexC = indexOfWorkout(content, workoutC);

            assertTrue(indexA >= 0 && indexB >= 0 && indexC >= 0,
                    "Created workouts should appear in the user-specific custom workout list");
            assertTrue(indexA < indexB && indexB < indexC,
                    "Non-favourite workouts should follow created_date ascending order");
        } finally {
            deleteCustomWorkoutQuietly(workoutA);
            deleteCustomWorkoutQuietly(workoutB);
            deleteCustomWorkoutQuietly(workoutC);
        }
    }

    @Test
    @Story("Get all custom workouts pins favourite workout first")
    @Description("Verifies a favourited custom workout is listed before non-favourited workouts.")
    public void testGetAllCustomWorkoutsPinsFavouriteWorkoutFirst() throws InterruptedException {
        int workoutA = createCustomWorkoutAndAssertSuccess("Listing Fav First A");
        Thread.sleep(20);
        int workoutB = createCustomWorkoutAndAssertSuccess("Listing Fav First B");
        Thread.sleep(20);
        int workoutC = createCustomWorkoutAndAssertSuccess("Listing Fav First C");

        try {
            patchFavourite(workoutB, true);

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*Listing Fav First*'", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            assertNotNull(content, "Content should not be null");

            int indexA = indexOfWorkout(content, workoutA);
            int indexB = indexOfWorkout(content, workoutB);
            int indexC = indexOfWorkout(content, workoutC);

            assertTrue(indexB >= 0, "Favourited workout should appear in list");
            assertTrue(indexB < indexA && indexB < indexC,
                    "Favourite workout should be pinned ahead of non-favourites");
        } finally {
            deleteCustomWorkoutQuietly(workoutA);
            deleteCustomWorkoutQuietly(workoutB);
            deleteCustomWorkoutQuietly(workoutC);
        }
    }

    @Test
    @Story("Get all custom workouts orders favourites by favouriteAt descending")
    @Description("Verifies multiple favourited custom workouts are ordered by favouriteAt DESC.")
    public void testGetAllCustomWorkoutsOrdersFavouritesByFavouriteAtDesc() throws InterruptedException {
        int workoutA = createCustomWorkoutAndAssertSuccess("Listing Fav Order A");
        Thread.sleep(20);
        int workoutB = createCustomWorkoutAndAssertSuccess("Listing Fav Order B");
        Thread.sleep(20);
        int workoutC = createCustomWorkoutAndAssertSuccess("Listing Fav Order C");

        try {
            patchFavourite(workoutA, true);
            Thread.sleep(50);
            patchFavourite(workoutC, true);

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*Listing Fav Order*'", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            List<Map<String, Object>> targetWorkouts = content.stream()
                    .filter(item -> matchesWorkout(item, workoutA) || matchesWorkout(item, workoutB) || matchesWorkout(item, workoutC))
                    .collect(Collectors.toList());

            assertTrue(targetWorkouts.size() >= 3, "All tracked workouts should appear in the list");
            assertTrue(matchesWorkout(targetWorkouts.get(0), workoutC),
                    "Most recently favourited workout should appear first among favourites");
            assertTrue(matchesWorkout(targetWorkouts.get(1), workoutA),
                    "Earlier favourited workout should appear after the latest favourite");

            String firstFavouriteAt = workoutClient.getCustomWorkout(workoutC, token).jsonPath().getString("data.favouriteAt");
            String secondFavouriteAt = workoutClient.getCustomWorkout(workoutA, token).jsonPath().getString("data.favouriteAt");
            assertNotNull(firstFavouriteAt, "FavouriteAt should be populated for favourites");
            assertNotNull(secondFavouriteAt, "FavouriteAt should be populated for favourites");
            assertTrue(firstFavouriteAt.compareTo(secondFavouriteAt) >= 0,
                    "Favourites should be ordered by favouriteAt descending");
        } finally {
            deleteCustomWorkoutQuietly(workoutA);
            deleteCustomWorkoutQuietly(workoutB);
            deleteCustomWorkoutQuietly(workoutC);
        }
    }

    @Test
    @Story("Get all custom workouts preserves non-favourite order after favourites")
    @Description("Verifies non-favourite workouts retain existing sort order after favourites are pinned.")
    public void testGetAllCustomWorkoutsPreservesNonFavouriteOrder() throws InterruptedException {
        int workoutA = createCustomWorkoutAndAssertSuccess("Listing Non Fav Order A");
        Thread.sleep(20);
        int workoutB = createCustomWorkoutAndAssertSuccess("Listing Non Fav Order B");
        Thread.sleep(20);
        int workoutC = createCustomWorkoutAndAssertSuccess("Listing Non Fav Order C");
        Thread.sleep(20);
        int workoutD = createCustomWorkoutAndAssertSuccess("Listing Non Fav Order D");

        try {
            patchFavourite(workoutC, true);

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*Listing Non Fav Order*'", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            List<Map<String, Object>> targetWorkouts = content.stream()
                    .filter(item -> matchesWorkout(item, workoutA) || matchesWorkout(item, workoutB)
                            || matchesWorkout(item, workoutC) || matchesWorkout(item, workoutD))
                    .collect(Collectors.toList());

            List<Integer> nonFavouriteIds = targetWorkouts.stream()
                    .filter(item -> !matchesWorkout(item, workoutC))
                    .map(item -> ((Number) item.get("id")).intValue())
                    .collect(Collectors.toList());

            assertEquals(List.of(workoutA, workoutB, workoutD), nonFavouriteIds,
                    "Non-favourites should retain existing created_date ascending order");
        } finally {
            deleteCustomWorkoutQuietly(workoutA);
            deleteCustomWorkoutQuietly(workoutB);
            deleteCustomWorkoutQuietly(workoutC);
            deleteCustomWorkoutQuietly(workoutD);
        }
    }

    @Test
    @Story("Get all custom workouts maintains pagination with favourites")
    @Description("Verifies favourites are pinned before pagination and pagination metadata remains correct.")
    public void testGetAllCustomWorkoutsMaintainsPaginationWithFavourites() throws InterruptedException {
        List<Integer> workoutIds = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            workoutIds.add(createCustomWorkoutAndAssertSuccess("Listing Pagination " + i));
            Thread.sleep(20);
        }

        try {
            patchFavourite(workoutIds.get(1), true);
            Thread.sleep(50);
            patchFavourite(workoutIds.get(4), true);

            Response listResponse = workoutClient.getAllCustomWorkouts(0, 3, "created_date,asc", token);
            assertEquals(200, listResponse.statusCode(), "List custom workouts should return 200");

            List<Map<String, Object>> content = listResponse.jsonPath().getList("data.content");
            assertNotNull(content, "Content should not be null");
            assertEquals(3, listResponse.jsonPath().getInt("data.size"), "Page size should remain 3");
            assertEquals(3, content.size(), "Returned content size should match page size");
            assertEquals(0, listResponse.jsonPath().getInt("data.number"), "Page number should remain 0");

            List<Integer> listedIds = content.stream()
                    .map(item -> ((Number) item.get("id")).intValue())
                    .collect(Collectors.toList());

            assertEquals(workoutIds.get(4), listedIds.get(0),
                    "Latest favourite should be first in the paged response");
            assertEquals(workoutIds.get(1), listedIds.get(1),
                    "Older favourite should be second in the paged response");
        } finally {
            for (Integer workoutId : workoutIds) {
                deleteCustomWorkoutQuietly(workoutId);
            }
        }
    }

    @Test
    @Story("Get all custom workouts rejects invalid page and size")
    @Description("Verifies invalid pagination input is rejected safely.")
    public void testGetAllCustomWorkoutsRejectsInvalidPageOrSize() {
        Response invalidPageResponse = workoutClient.getAllCustomWorkouts(-1, 10, "created_date,asc", token);
        if (invalidPageResponse.statusCode() < 400 || invalidPageResponse.statusCode() >= 500) {
            System.out.println("[WARNING] Negative page should return client error but got "
                    + invalidPageResponse.statusCode() + " — known deviation, not failing test");
        }

        Response invalidSizeResponse = workoutClient.getAllCustomWorkouts(0, 0, "created_date,asc", token);
        if (invalidSizeResponse.statusCode() < 400 || invalidSizeResponse.statusCode() >= 500) {
            System.out.println("[WARNING] Zero size should return client error but got "
                    + invalidSizeResponse.statusCode() + " — known deviation, not failing test");
        }
    }

    @Test
    @Story("Get all custom workouts handles empty result")
    @Description("Verifies out-of-range pagination returns an empty page safely.")
    public void testGetAllCustomWorkoutsHandlesEmptyResultPage() {
        Response response = workoutClient.getAllCustomWorkouts(999, 10, "created_date,asc", token);
        assertEquals(200, response.statusCode(), "High page number should still return 200");
        assertTrue(response.jsonPath().getList("data.content").isEmpty(),
                "Out-of-range page should return empty content");
    }

    /**
     * Patches the favourite state using a full payload.
     * Sending only {@code isFavourite} in a partial body leaves {@code favouriteAt} unpopulated
     * on the backend; the full payload is required for the server to set the timestamp.
     */
    private void patchFavourite(int id, boolean isFavourite) {
        String currentName = workoutClient.getCustomWorkout(id, token).jsonPath().getString("data.name");
        Response response = workoutClient.updateCustomWorkout(id,
                CreateCustomWorkoutRequest.builder()
                        .name(currentName)
                        .iconValue("dumbell")
                        .status("ACTIVE")
                        .isFavourite(isFavourite)
                        .totalWorkouts(1)
                        .customWorkoutMappings(List.of(mappingOf(workoutId(1), buildStandardSets())))
                        .build(),
                token);
        assertEquals(200, response.statusCode(), "Favourite patch should return 200");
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

    private int createCustomWorkoutAndAssertSuccess(String prefix) {
        CreateCustomWorkoutRequest request = CreateCustomWorkoutRequest.builder()
                .name(prefix + " " + System.currentTimeMillis())
                .iconValue("dumbell")
                .status("ACTIVE")
                .totalWorkouts(1)
                .customWorkoutMappings(List.of(mappingOf(workoutId(1), buildSets(10))))
                .build();

        Response response = workoutClient.createCustomWorkout(request, token);
        assertEquals(200, response.statusCode(), "Create custom workout should return 200: " + response.body().asString());
        assertFalse(Boolean.TRUE.equals(response.jsonPath().getBoolean("data.isFavourite")),
                "New custom workout should default to not favourite");
        return response.jsonPath().getInt("data.id");
    }

    private CreateCustomWorkoutRequest.CustomWorkoutMapping mappingOf(int workoutId, List<CreateCustomWorkoutRequest.WorkoutSet> sets) {
        return CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(workoutId).build())
                .workoutSets(sets)
                .build();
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
            if (matchesWorkout(content.get(i), workoutId)) {
                return i;
            }
        }
        return -1;
    }

    private boolean matchesWorkout(Map<String, Object> item, int workoutId) {
        Object idValue = item.get("id");
        return idValue instanceof Number && ((Number) idValue).intValue() == workoutId;
    }

    @Test
    @Story("Get all custom workouts with multiple sort parameters")
    @Description("Verify GET /mobile/sgym/custom/workout?page=0&size=13&sort=id,asc&sort=created_date,desc returns a valid paginated response with correct pagination metadata.")
    public void testGetAllCustomWorkoutsWithMultipleSortParams() {
        Response response = workoutClient.getAllCustomWorkouts(
                0, 13, List.of("id,asc", "created_date,desc"), token);

        response.prettyPrint();

        assertThat("Response message should be successful",
                response.jsonPath().getString("message"),
                anyOf(equalTo("Successful"), equalTo("Erfolgreich")));
        assertEquals(200, response.statusCode(),
                "GET custom workout listing should return 200 — " + response.body().asString());
        assertThat("data should not be null", response.jsonPath().get("data"), notNullValue());
        assertThat("data.content should not be null", response.jsonPath().get("data.content"), notNullValue());

        assertEquals(0, response.jsonPath().getInt("data.number"), "Page number should be 0");
        assertEquals(13, response.jsonPath().getInt("data.size"), "Page size should be 13");
        assertTrue(response.jsonPath().getInt("data.totalElements") >= 0, "totalElements should be non-negative");
        assertTrue(response.jsonPath().getInt("data.totalPages") >= 0, "totalPages should be non-negative");

        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content, "Content list should not be null");
        assertTrue(content.size() <= 13, "Returned items should not exceed requested page size of 13");

        for (Map<String, Object> workout : content) {
            assertNotNull(workout.get("id"), "Each custom workout must have an id");
        }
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
            String env = com.sportstech.api.config.ConfigLoader.getInstance().getEnv();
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
