package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public class GymEnumClient extends BaseClient {

    private final String baseUrl;

    public GymEnumClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");
    }

    public Response getMuscleGroups(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/gym/enums/muscle-group");
    }

    public Response getMuscleGroupById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/gym/enums/muscle-group/" + id);
    }

    public Response createMuscleGroup(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .post("/api/gym/enums/muscle-group");
    }

    public Response updateMuscleGroup(int id, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .patch("/api/gym/enums/muscle-group/" + id);
    }

    public Response getMovementPatterns(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/gym/enums/movement-pattern");
    }

    public Response getMovementPatternById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/gym/enums/movement-pattern/" + id);
    }

    public Response createMovementPattern(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .post("/api/gym/enums/movement-pattern");
    }

    public Response updateMovementPattern(int id, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .patch("/api/gym/enums/movement-pattern/" + id);
    }

    public Response getTrainingCategories(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/gym/enums/training-category");
    }

    public Response getTrainingCategoryById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/gym/enums/training-category/" + id);
    }

    public Response createTrainingCategory(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .post("/api/gym/enums/training-category");
    }

    public Response updateTrainingCategory(int id, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .patch("/api/gym/enums/training-category/" + id);
    }

    public Response getTargetRegions(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/gym/enums/target-region");
    }

    public Response getTargetRegionById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/gym/enums/target-region/" + id);
    }

    public Response createTargetRegion(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .post("/api/gym/enums/target-region");
    }

    public Response updateTargetRegion(int id, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .patch("/api/gym/enums/target-region/" + id);
    }
}
