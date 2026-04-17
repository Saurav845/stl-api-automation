package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.SocketException;
import java.util.List;

import static io.restassured.RestAssured.given;

public class WorkoutClient extends BaseClient {

    private static final Logger log = LoggerFactory.getLogger(WorkoutClient.class);

    private final String baseUrl;
    private final String beaconBaseUrl;

    public WorkoutClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");
        this.beaconBaseUrl = ConfigLoader.getInstance().getProperty("workout.beacon.base.url");
    }

    public Response startWorkout(StartWorkoutRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/sgym/custom/workout/start");
    }

    public Response sendSessionData(String sessionId, SessionDataRequest request, String token) {
        try {
            return postSessionData(sessionId, request, token);
        } catch (RuntimeException e) {
            // Retry once on any socket-related error. Walk the full cause chain because
            // RestAssured (via Apache HttpClient) may wrap a SocketException several levels
            // deep — a shallow getCause() check misses "Connection reset" wrapping patterns.
            if (!hasSocketCause(e)) throw e;
            log.warn("Socket error on sendSessionData (sessionId={}), retrying after 500ms...", sessionId, e);
            try {
                Thread.sleep(500);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
            return postSessionData(sessionId, request, token);
        }
    }

    /**
     * Executes the beacon POST. Sends {@code Connection: close} so the server tears down
     * the TCP connection after each response, preventing stale keep-alive connections from
     * accumulating in Apache HttpClient's pool during long-running telemetry loops.
     */
    private Response postSessionData(String sessionId, SessionDataRequest request, String token) {
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .header("Connection", "close")
                .body(request)
                .when()
                .post("/api/sgym/custom/workout/data/" + sessionId);
    }

    /**
     * Returns {@code true} if any exception in the cause chain is a {@link SocketException}.
     */
    private static boolean hasSocketCause(Throwable t) {
        for (Throwable cause = t; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketException) return true;
        }
        return false;
    }

    public Response finishWorkout(String sessionId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/sgym/custom/workout/finish/" + sessionId);
    }

    public Response getQuickstartWorkouts(String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/workout/quickstart");
    }

    public Response startNormalWorkout(StartWorkoutRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/sgym/workout/start");
    }

    public Response sendNormalSessionData(String sessionId, SessionDataRequest request, String token) {
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/sgym/v2/workout/data/" + sessionId);
    }

    public Response sendNormalSessionDataV1(String sessionId, SessionDataRequest request, String token) {
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/sgym/v1/workout/data/" + sessionId);
    }

    public Response finishNormalWorkout(String sessionId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/sgym/workout/finish/" + sessionId);
    }

    public Response createCustomWorkout(Object request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/sgym/custom/workout");
    }

    public Response updateCustomWorkout(int id, CreateCustomWorkoutRequest request, String token) {
        return updateCustomWorkout(id, (Object) request, token);
    }

    public Response updateCustomWorkout(int id, Object request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .patch("/api/mobile/sgym/custom/workout/" + id);
    }

    public Response getCustomWorkout(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/sgym/custom/workout/" + id);
    }

    public Response getAllCustomWorkouts(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/mobile/sgym/custom/workout");
    }

    public Response getAllCustomWorkouts(int page, int size, List<String> sorts, String token) {
        io.restassured.specification.RequestSpecification request = given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size);

        for (String sort : sorts) {
            request.queryParam("sort", sort);
        }

        return request.when().get("/api/mobile/sgym/custom/workout");
    }

    public Response getAllCustomWorkouts(int page, int size, String sort, String search, String token) {
        io.restassured.specification.RequestSpecification request = given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort);

        if (search != null) {
            request.queryParam("search", search);
        }

        return request
                .when()
                .get("/api/mobile/sgym/custom/workout");
    }

    public Response deleteCustomWorkout(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/mobile/sgym/custom/workout/" + id);
    }

    public Response getWorkoutHistory(long from, long to, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("from", from)
                .queryParam("to", to)
                .when()
                .get("/api/mobile/sgym/workout/history/v2");
    }

    public Response getSgymWorkoutSummary(int historyId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/sgym/workout/history/" + historyId);
    }

    public Response startHistory(StartWorkoutRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/workout/start-history");
    }

    public Response sendBeaconData(String sessionId, Object request, String token) {
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/workout/data/" + sessionId);
    }

    public Response getWorkoutHistoryById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/workout/history/" + id);
    }

    public Response getAllWorkoutHistory(long from, long to, int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("from", from)
                .queryParam("to", to)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/mobile/workout/history");
    }

    public Response finishHistoryWorkout(String sessionId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/workout/history/finish/" + sessionId);
    }

    public Response getViewWorkouts(String search, int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("search", search)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/mobile/view/workout");
    }

    public Response getWorkoutDetails(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/workout/" + id);
    }

    public Response submitWorkoutRating(int historyId, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody != null ? requestBody : "")
                .when()
                .post("/api/mobile/workout/history/rating/" + historyId);
    }

    public Response getAllActiveWorkouts(int page, int size, String search, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYMPRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("search", search)
                .queryParam("sort", sort)
                .when()
                .get("/api/workout");
    }

    public Response getSgymWorkoutView(int page, int size, String search, String sort, List<Integer> selectedIds, String token) {
        io.restassured.specification.RequestSpecification request = given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("search", search)
                .queryParam("sort", sort);

        if (selectedIds != null && !selectedIds.isEmpty()) {
            request.queryParam("selectedIds", selectedIds.stream()
                    .map(String::valueOf)
                    .reduce((left, right) -> left + "," + right)
                    .orElse(""));
        }

        return request
                .when()
                .get("/api/mobile/sgym/workout/view");
    }

    public Response getSgymWorkoutViewWithRawSelectedIds(int page, int size, String search, String sort, String selectedIds, String token) {
        io.restassured.specification.RequestSpecification request = given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("search", search)
                .queryParam("sort", sort);

        if (selectedIds != null) {
            request.queryParam("selectedIds", selectedIds);
        }

        return request
                .when()
                .get("/api/mobile/sgym/workout/view");
    }

    public Response createWorkout(Object request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYMPRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/workout");
    }

    public Response logRepsForCustomWorkout(Object payload, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(payload)
                .when()
                .post("/api/mobile/sgym/custom/workout/log-reps");
    }

    public Response logRepsForWorkoutHistory(int historyId, Object payload, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(payload)
                .when()
                .post("/api/mobile/sgym/custom/workout/log-reps/" + historyId);
    }
}
