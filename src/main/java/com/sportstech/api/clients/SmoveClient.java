package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.SmoveSessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public class SmoveClient extends BaseClient {
    private final String programMgmtBaseUrl;
    private final String workoutBaseUrl;
    private final String beaconBaseUrl;
    private final String userMgmtBaseUrl;

    public SmoveClient() {
        super();
        this.programMgmtBaseUrl = ConfigLoader.getInstance().getProperty("program-mgmt.base.url");
        this.workoutBaseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");
        this.beaconBaseUrl = ConfigLoader.getInstance().getProperty("workout.beacon.base.url");
        this.userMgmtBaseUrl = ConfigLoader.getInstance().getProperty("user.mgmt.base.url");

        if (this.programMgmtBaseUrl == null) {
            throw new RuntimeException("Property 'program-mgmt.base.url' not found in config");
        }
        if (this.workoutBaseUrl == null) {
            throw new RuntimeException("Property 'workout.base.url' not found in config");
        }
        if (this.beaconBaseUrl == null) {
            throw new RuntimeException("Property 'workout.beacon.base.url' not found in config");
        }
        if (this.userMgmtBaseUrl == null) {
            throw new RuntimeException("Property 'user.mgmt.base.url' not found in config");
        }
    }

    public Response getProgrammeTraining(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(programMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/mobile/smove/programme/training");
    }

    public Response getActiveCustomerProgrammeTraining(String token) {
        return given()
                .spec(getRequestSpec(programMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/smove/customer/programme/training/active");
    }

    public Response getCustomerProgrammeTraining(int id, String token) {
        return given()
                .spec(getRequestSpec(programMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/smove/customer/programme/training/" + id);
    }

    public Response startWorkout(StartWorkoutRequest request, String token) {
        return given()
                .spec(getRequestSpec(workoutBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/smove/workout/start");
    }

    public Response sendSessionData(String sessionId, SmoveSessionDataRequest request, String token) {
        return given()
                .spec(getRequestSpec(beaconBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/smove/v1/workout/data/" + sessionId);
    }

    public Response finishWorkout(String sessionId, String token) {
        return given()
                .spec(getRequestSpec(workoutBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/smove/workout/finish/" + sessionId);
    }

    public Response getWorkoutHistory(String workoutHistoryId, String token) {
        return given()
                .spec(getRequestSpec(workoutBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/workout/history/" + workoutHistoryId);
    }

    public Response sendCompletionFeedback(String workoutHistoryId, String feedback, String token) {
        return given()
                .spec(getRequestSpec(workoutBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(java.util.Collections.singletonMap("completionFeedback", feedback))
                .when()
                .patch("/api/mobile/smove/workout-history/" + workoutHistoryId + "/completion-feedback");
    }

    public Response calculateAdherence(Object request, String token) {
        return given()
                .spec(getRequestSpec(programMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/mobile/smove/customer/programme/training/feedback");
    }

    public Response getDisclaimer(String token) {
        return given()
                .spec(getRequestSpec(userMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/mobile/customer/smove/disclaimer");
    }

    public Response acceptDisclaimer(String token) {
        return given()
                .spec(getRequestSpec(userMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .patch("/api/mobile/customer/smove/disclaimer");
    }

    public Response joinTrainingProgramme(int programmeId, String token) {
        return given()
                .spec(getRequestSpec(programMgmtBaseUrl, "STLIOS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/api/mobile/smove/programme/training/join/" + programmeId);
    }

}
