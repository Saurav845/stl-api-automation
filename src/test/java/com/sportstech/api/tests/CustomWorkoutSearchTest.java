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
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Service")
@Feature("Custom Workout Search")
@Tag("workout")
@Tag("custom_workout_search")
public class CustomWorkoutSearchTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    /**
     * Workout names seeded once for all search tests.
     * Created in insertion order with a 20 ms gap between each
     * so that createdDate-based sorting is deterministic.
     */
    private static final String[] SEEDED_NAMES = {
            "Search Alpha Full",
            "Search Beta Core",
            "Search Beta Burn",
            "Search Gamma Flow",
            "Search Delta Mix",
            "Search #1 - Power Core",
            "Search Pagination Group One",
            "Search Pagination Group Two",
            "Search Pagination Group Three"
    };

    /** name → created workout id */
    private final Map<String, Integer> seededWorkouts = new LinkedHashMap<>();
    @BeforeAll
    public void setup() throws InterruptedException {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
        for (String name : SEEDED_NAMES) {
            int id = createCustomWorkoutAndAssertSuccess(name);
            seededWorkouts.put(name, id);
            Thread.sleep(20);
        }
    }

    // ── Search tests ─────────────────────────────────────────────────────────

    @Test
    @Story("Full search match in custom workouts")
    @Description("Verifies get-all custom workouts supports exact full-name search using a created workout set.")
    public void testGetAllCustomWorkoutsSupportsFullSearchMatchWithinCreatedWorkouts() {
        Response response = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*Search Alpha Full*'", token);
        assertEquals(200, response.statusCode(), "Search request should return 200");

        List<Integer> ids = extractIds(response);
        assertTrue(ids.contains(seededWorkouts.get("Search Alpha Full")),
                "Exact full search should return the matching custom workout");
        assertFalse(ids.contains(seededWorkouts.get("Search Beta Core")),
                "Exact full search should exclude other created workouts");
    }

    @Test
    @Story("Partial search match in custom workouts")
    @Description("Verifies get-all custom workouts supports partial-name search using multiple created workouts.")
    public void testGetAllCustomWorkoutsSupportsPartialSearchMatchAcrossCreatedWorkouts() {
        Response response = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name==*Beta*", token);
        assertEquals(200, response.statusCode(), "Partial search request should return 200");

        List<Integer> ids = extractIds(response);
        assertTrue(ids.contains(seededWorkouts.get("Search Beta Core")),
                "Partial search should include first matching workout");
        assertTrue(ids.contains(seededWorkouts.get("Search Beta Burn")),
                "Partial search should include second matching workout");
        assertFalse(ids.contains(seededWorkouts.get("Search Gamma Flow")),
                "Partial search should exclude non-matching workout");
    }

    @Test
    @Story("Case-insensitive search in custom workouts")
    @Description("Verifies get-all custom workouts supports case-insensitive search using created workout names.")
    public void testGetAllCustomWorkoutsSupportsCaseInsensitiveSearchWithinCreatedWorkouts() {
        Response response = workoutClient.getAllCustomWorkouts(0, 20, "created_date,desc", "name==*delta*", token);
        assertEquals(200, response.statusCode(), "Case-insensitive search request should return 200");

        List<Integer> ids = extractIds(response);
        assertTrue(ids.contains(seededWorkouts.get("Search Delta Mix")),
                "Case-insensitive search should return matching custom workout");
    }

    @Test
    @Story("Search with spaces and special characters")
    @Description("Verifies get-all custom workouts supports searches with spaces and special characters using created workouts.")
    public void testGetAllCustomWorkoutsSupportsSearchWithSpacesAndSpecialCharsAcrossCreatedWorkouts() {
        Response response = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name=='*%231 - Power*'", token);
        assertEquals(200, response.statusCode(), "Special-character search request should return 200");

        List<Integer> ids = extractIds(response);
        assertTrue(ids.contains(seededWorkouts.get("Search #1 - Power Core")),
                "Search with spaces and special chars should return matching workout");
    }

    @Test
    @Story("Search with no matches")
    @Description("Verifies get-all custom workouts returns empty content when no search result exists.")
    public void testGetAllCustomWorkoutsReturnsEmptyForNoSearchMatches() {
        Response response = workoutClient.getAllCustomWorkouts(0, 20, "created_date,asc", "name==*NoSuchCustomWorkoutSearchTokenXYZ*", token);
        assertEquals(200, response.statusCode(), "No-match search should still return 200");
        assertTrue(response.jsonPath().getList("data.content").isEmpty(),
                "No-match search should return empty content");
    }

    @Test
    @Story("Search keeps sorting and pagination")
    @Description("Verifies search results preserve existing createdDate sort and page size behavior across created workouts.")
    public void testGetAllCustomWorkoutsSearchMaintainsSortAndPaginationAcrossCreatedWorkouts() {
        Response response = workoutClient.getAllCustomWorkouts(0, 2, "created_date,desc", "name=='*Search Pagination Group*'", token);
        assertEquals(200, response.statusCode(), "Paged search should return 200");

        List<Integer> ids = extractIds(response);
        assertEquals(2, ids.size(), "Search page should honor requested page size");
        assertEquals(seededWorkouts.get("Search Pagination Group Three"), ids.get(0),
                "Search results should keep createdDate descending order");
        assertEquals(seededWorkouts.get("Search Pagination Group Two"), ids.get(1),
                "Search results should keep createdDate descending order");
        assertEquals(2, response.jsonPath().getInt("data.size"), "Page metadata size should remain unchanged");
    }

    @Test
    @Story("Null and empty search preserve default behavior")
    @Description("Verifies null or empty search behaves consistently without breaking the API.")
    public void testGetAllCustomWorkoutsNullAndEmptySearchBehaveSafely() {
        Response nullSearchResponse = workoutClient.getAllCustomWorkouts(0, 10, "created_date,asc", null, token);
        Response emptySearchResponse = workoutClient.getAllCustomWorkouts(0, 10, "created_date,asc", "", token);

        assertEquals(200, nullSearchResponse.statusCode(), "Null search should return 200");
        assertEquals(200, emptySearchResponse.statusCode(), "Empty search should return 200");
    }

    @Test
    @Story("Malformed search input is handled safely")
    @Description("Verifies special malformed search input does not trigger a server error.")
    public void testGetAllCustomWorkoutsHandlesMalformedSearchSafely() {
        Response response = workoutClient.getAllCustomWorkouts(0, 10, "created_date,asc", "name==*' OR 1=1 --*", token);
        assertTrue(response.statusCode() < 500,
                "Malformed search input should not cause a server error, got " + response.statusCode());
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
                mappings.add(mappingOf(workoutId(i + 1), buildSets()));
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

    // ── Helpers ───────────────────────────────────────────────────────────────

    private int createCustomWorkoutAndAssertSuccess(String name) {
        int workoutCount = 27;
        List<CreateCustomWorkoutRequest.CustomWorkoutMapping> mappings = new ArrayList<>();
        for (int i = 0; i < workoutCount; i++) {
            mappings.add(mappingOf(workoutId(i + 1), buildSets()));
        }

        CreateCustomWorkoutRequest request = CreateCustomWorkoutRequest.builder()
                .name(name)
                .iconValue("dumbell")
                .status("ACTIVE")
                .totalWorkouts(mappings.size())
                .customWorkoutMappings(mappings)
                .build();

        Response response = workoutClient.createCustomWorkout(request, token);
        assertEquals(200, response.statusCode(), "Create custom workout should return 200: " + response.body().asString());
        return response.jsonPath().getInt("data.id");
    }

    private List<Integer> extractIds(Response response) {
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content, "Search content should not be null");
        return content.stream()
                .map(item -> ((Number) item.get("id")).intValue())
                .collect(Collectors.toList());
    }

    private CreateCustomWorkoutRequest.CustomWorkoutMapping mappingOf(int workoutId, List<CreateCustomWorkoutRequest.WorkoutSet> sets) {
        return CreateCustomWorkoutRequest.CustomWorkoutMapping.builder()
                .workout(CreateCustomWorkoutRequest.WorkoutIdentifier.builder().id(workoutId).build())
                .workoutSets(sets)
                .build();
    }

    private List<CreateCustomWorkoutRequest.WorkoutSet> buildSets() {
        List<CreateCustomWorkoutRequest.WorkoutSet> sets = new ArrayList<>();
        String[] modes = {"STANDARD", "ECCENTRIC", "ELASTIC", "ISOKINETIC"};
        for (int i = 1; i <= 10; i++) {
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

    private void deleteCustomWorkoutQuietly(int customWorkoutId) {
        if (customWorkoutId <= 0) {
            return;
        }
        Response response = workoutClient.deleteCustomWorkout(customWorkoutId, token);
        assertTrue(response.statusCode() == 200 || response.statusCode() == 404,
                "Cleanup delete should return 200 or 404 but got " + response.statusCode());
    }
}
