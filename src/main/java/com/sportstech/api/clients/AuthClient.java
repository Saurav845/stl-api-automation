package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

public class AuthClient extends BaseClient {
    private final String baseUrl;

    public AuthClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("auth.base.url");
    }

    public Response login(Object loginRequest) {
        return login(loginRequest, null);
    }

    public Response login(Object loginRequest, String stlClient) {
        // You must use given().spec(...) to trigger the execution engine
        return given()
                .spec(getRequestSpec(baseUrl,
                        stlClient != null ? stlClient : ConfigLoader.getInstance().getProperty("stl.client")))
                .body(loginRequest)
                .when()
                .post("/api/mobile/account/login/customer");
    }

}