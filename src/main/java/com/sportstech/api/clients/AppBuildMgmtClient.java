package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

public class AppBuildMgmtClient extends BaseClient {

    private final String baseUrl;

    public AppBuildMgmtClient() {
        this.baseUrl = ConfigLoader.getInstance().getProperty("app-build-mgmt.base.url");
    }

    public Response getBuildInfo(String type) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .pathParam("type", type)
                .when()
                .get("/api/buildinfo/{type}");
    }
}
