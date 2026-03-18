package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class ChallengeClient extends BaseClient {

    private final String baseUrl;

    public ChallengeClient() {
        this.baseUrl = ConfigLoader.getInstance().getProperty("challenge.base.url");
    }

    public Response getActiveChallenges(String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .queryParam("search", "status==ACTIVE")
                .queryParam("size", "20")
                .queryParam("page", "0")
                .queryParam("sort", "id,desc")
                .when()
                .get("/api/mobile/stl-challenge");
    }
}
