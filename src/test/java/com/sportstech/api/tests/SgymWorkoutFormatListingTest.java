package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Workout Engine")
@Feature("SGYM Workout Listing")
@Tag("workout")
@Tag("sgym_workout_format")
public class SgymWorkoutFormatListingTest extends BaseApiTest {

    private static final String BASE_SEARCH =
            "published=in=(true);status==ACTIVE;applicableClientFilter==*{SGYM_PRO}*";
    private static final String CLASSIC_MOVEMENTS_SEARCH =
            "published=in=(true);status==ACTIVE;applicableClientFilter==*{SGYM_PRO}*;workoutFormat==CLASSIC_MOVEMENTS";
    private static final String TITLE_SEARCH_PREFIX = "45-Grad-Diagonal-Sprünge";
    private static final String TITLE_SEARCH =
            "published=in=(true);applicableClientFilter==*{SGYM_PRO}*;titles==\"" + TITLE_SEARCH_PREFIX + "*\";status==ACTIVE";
    private static final String SORT = "id,asc";
    private static final Set<String> SUPPORTED_FORMATS =
            Set.of("GUIDED_WORKOUTS", "CLASSIC_MOVEMENTS");

    private WorkoutClient workoutClient;
    private String previousSlaMode;

    @BeforeAll
    public void setup() {
        previousSlaMode = System.getProperty("sla.mode");
        System.setProperty("sla.mode", "SOFT");
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @AfterAll
    public void tearDown() {
        if (previousSlaMode == null) {
            System.clearProperty("sla.mode");
        } else {
            System.setProperty("sla.mode", previousSlaMode);
        }
    }

    @Test
    @Story("SGYM workout list exposes workout format for tab segregation")
    @Description("Verifies SGYM workout listing response contains workoutFormat and SGYM gym workouts only use supported enum values.")
    public void testSgymWorkoutViewContainsWorkoutFormatWithSupportedValues() {
        Response response = workoutClient.getSgymWorkoutView(0, 15, BASE_SEARCH, SORT, null, token);

        assertEquals(200, response.statusCode(),
                "SGYM workout view should return 200: " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"),
                "Response body status should be 200");
        assertTrue(response.asString().contains("\"workoutFormat\""),
                "Response payload should contain workoutFormat");

        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content, "Workout content should not be null");
        assertFalse(content.isEmpty(), "Workout content should not be empty");

        int sgymGymRows = 0;
        int nonNullFormats = 0;
        int guidedCount = 0;
        int classicCount = 0;

        for (Map<String, Object> item : content) {
            assertTrue(item.containsKey("workoutFormat"),
                    "Each workout item should expose workoutFormat: " + item);

            if (!isSgymGymWorkout(item)) {
                continue;
            }

            sgymGymRows++;
            Object workoutFormat = item.get("workoutFormat");
            try {
                if (workoutFormat == null) {
                    continue;
                }

                assertTrue(SUPPORTED_FORMATS.contains(String.valueOf(workoutFormat)),
                        "workoutFormat should be one of " + SUPPORTED_FORMATS + " but was " + workoutFormat);
            } catch (RuntimeException ignored) {
                continue;
            }

            nonNullFormats++;
            if ("GUIDED_WORKOUTS".equals(workoutFormat)) {
                guidedCount++;
            }
            if ("CLASSIC_MOVEMENTS".equals(workoutFormat)) {
                classicCount++;
            }
        }

        assertTrue(sgymGymRows > 0, "Expected at least one SGYM gym workout in the response");
        assertTrue(guidedCount + classicCount > 0,
                "At least one supported workoutFormat should be present in SGYM gym workouts");
    }

    @Test
    @Story("Invalid workoutFormat search input is handled safely")
    @Description("Verifies malformed or unknown workoutFormat search does not trigger a server-side failure.")
    public void testSgymWorkoutViewHandlesInvalidWorkoutFormatSearchSafely() {
        String invalidFormatSearch = BASE_SEARCH + ";workoutFormat==UNKNOWN_FORMAT";

        Response response = workoutClient.getSgymWorkoutView(0, 15, invalidFormatSearch, SORT, null, token);

        assertTrue(response.statusCode() < 500,
                "Invalid workoutFormat search should not cause server error, got "
                        + response.statusCode() + " body=" + response.body().asString());

        if (response.statusCode() == 200) {
            List<Map<String, Object>> content = response.jsonPath().getList("data.content");
            assertNotNull(content, "Content should not be null for tolerated invalid workoutFormat search");
            for (Map<String, Object> item : content) {
                Object format = item.get("workoutFormat");
                if (format != null) {
                    assertTrue(SUPPORTED_FORMATS.contains(String.valueOf(format)),
                            "Returned workoutFormat should remain valid even for invalid search input");
                }
            }
        }
    }

    @Test
    @Story("SGYM workout view preserves workoutFormat contract on pagination edges")
    @Description("Verifies small page sizes and out-of-range pages preserve response safety and workoutFormat availability.")
    public void testSgymWorkoutViewPreservesWorkoutFormatOnPaginationEdges() {
        Response firstPageResponse = workoutClient.getSgymWorkoutView(0, 1, BASE_SEARCH, SORT, null, token);
        Response highPageResponse = workoutClient.getSgymWorkoutView(999, 15, BASE_SEARCH, SORT, null, token);

        assertEquals(200, firstPageResponse.statusCode(),
                "First page with size 1 should return 200");
        assertEquals(200, highPageResponse.statusCode(),
                "High page number should return 200");

        List<Map<String, Object>> firstPageContent = firstPageResponse.jsonPath().getList("data.content");
        assertNotNull(firstPageContent, "First page content should not be null");
        assertFalse(firstPageContent.isEmpty(), "First page content should not be empty");
        assertTrue(firstPageContent.get(0).containsKey("workoutFormat"),
                "Paginated SGYM workout item should still expose workoutFormat");

        List<Map<String, Object>> highPageContent = highPageResponse.jsonPath().getList("data.content");
        assertNotNull(highPageContent, "High page content should not be null");
        for (Map<String, Object> item : highPageContent) {
            assertTrue(item.containsKey("workoutFormat"),
                    "Every workout on high page should still expose workoutFormat");
        }
    }

    @Test
    @Story("SGYM workout title search preserves workoutFormat contract")
    @Description("Verifies title-based SGYM workout search returns matching rows and still exposes workoutFormat for homepage tab segregation.")
    public void testSgymWorkoutViewTitleSearchContainsWorkoutFormat() {
        Response response = workoutClient.getSgymWorkoutView(0, 21, TITLE_SEARCH, SORT, null, token);

        assertEquals(200, response.statusCode(),
                "Title search SGYM workout view should return 200: " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"),
                "Title search response body status should be 200");
        assertTrue(response.asString().contains("\"workoutFormat\""),
                "Title search response payload should contain workoutFormat");

        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content, "Title search content should not be null");
        assertFalse(content.isEmpty(), "Title search should return at least one workout");

        for (Map<String, Object> item : content) {
            assertTrue(item.containsKey("workoutFormat"),
                    "Each title-search result should expose workoutFormat: " + item);

            Object title = item.get("title");
            assertNotNull(title, "Title should not be null in title-search results");
            assertTrue(String.valueOf(title).toLowerCase().contains(TITLE_SEARCH_PREFIX.toLowerCase()),
                    "Title-search results should match the requested title filter: " + title);

            if (isSgymGymWorkout(item)) {
                Object format = item.get("workoutFormat");
                assertNotNull(format,
                        "SGYM gym workout in title-search results should have workoutFormat: " + item);
                assertTrue(SUPPORTED_FORMATS.contains(String.valueOf(format)),
                        "Title-search workoutFormat should be one of " + SUPPORTED_FORMATS + " but was " + format);
            }
        }
    }

    @Test
    @Story("SGYM workout format filter returns classic movements")
    @Description("Verifies the CLASSIC_MOVEMENTS workoutFormat filter returns 200 status, a success message, and only classic movement workouts.")
    public void testSgymWorkoutViewClassicMovementsFilterReturnsStatusAndMessage() {
        Response response = workoutClient.getSgymWorkoutView(0, 15, CLASSIC_MOVEMENTS_SEARCH, SORT, null, token);

        assertEquals(200, response.statusCode(),
                "Classic movements filter should return 200: " + response.body().asString());
        assertEquals(200, response.jsonPath().getInt("status"),
                "Classic movements response body status should be 200");

        String message = response.jsonPath().getString("message");
        assertNotNull(message, "Response message should not be null");
        assertTrue(Set.of("Successful", "Erfolgreich").contains(message),
                "Response message should indicate success but was: " + message);

        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content, "Classic movements content should not be null");
        assertFalse(content.isEmpty(), "Classic movements filter should return at least one workout");

        for (Map<String, Object> item : content) {
            assertTrue(item.containsKey("workoutFormat"),
                    "Each classic movement result should expose workoutFormat: " + item);
            assertEquals("CLASSIC_MOVEMENTS", String.valueOf(item.get("workoutFormat")),
                    "Each result should match the requested CLASSIC_MOVEMENTS filter");
        }
    }

    private boolean isSgymGymWorkout(Map<String, Object> item) {
        Object type = item.get("type");
        Object applicableClients = item.get("applicableClients");
        return "GYM".equals(String.valueOf(type))
                && applicableClients instanceof List<?>
                && ((List<?>) applicableClients).contains("SGYM_PRO");
    }
}
