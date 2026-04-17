package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public class WorkoutAccessoriesClient extends BaseClient {

    private final String baseUrl;

    public WorkoutAccessoriesClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("workout.base.url");
    }

    public Response getAccessories(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/workout-accessories");
    }

    public Response getAccessoryById(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/workout-accessories/" + id);
    }

    public Response createAccessory(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .post("/api/workout-accessories");
    }

    public Response updateAccessory(int id, Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .body(requestBody)
                .when()
                .patch("/api/workout-accessories/" + id);
    }

    public Response deleteAccessory(int id, String token) {
        return given()
                .spec(getRequestSpec(baseUrl, "CMS"))
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/workout-accessories/" + id);
    }
}
