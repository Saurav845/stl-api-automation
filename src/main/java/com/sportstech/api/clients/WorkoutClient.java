package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.CreateCustomWorkoutRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public class WorkoutClient extends BaseClient {
    private final String baseUrl;
    private final String beaconBaseUrl;

    public WorkoutClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");
        this.beaconBaseUrl = ConfigLoader.getInstance().getProperty("workout.beacon.base.url");

        if (this.baseUrl == null) {
            throw new RuntimeException("Property 'workout.base.url' not found in config");
        }
        if (this.beaconBaseUrl == null) {
            throw new RuntimeException("Property 'workout.beacon.base.url' not found in config");
        }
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
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/sgym/custom/workout/data/" + sessionId);
    }

    public Response finishWorkout(String sessionId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/sgym/custom/workout/finish/" + sessionId);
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

    public Response createCustomWorkout(CreateCustomWorkoutRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/sgym/custom/workout");
    }

    public Response updateCustomWorkout(int id, CreateCustomWorkoutRequest request, String token) {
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
                .spec(getRequestSpec(baseUrl, "SGYM_PRO"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/workout/history/" + id);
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

    public Response createWorkout(Object request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "SGYMPRO"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/workout");
    }
}
