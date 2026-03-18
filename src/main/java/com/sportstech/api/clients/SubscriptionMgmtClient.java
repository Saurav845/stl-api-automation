package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

public class SubscriptionMgmtClient extends BaseClient {

    private final String baseUrl;
    private final String appStorePaymentGatewayUrl;

    public SubscriptionMgmtClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("subscription.mgmt.base.url");
        this.appStorePaymentGatewayUrl = ConfigLoader.getInstance().getProperty("app-store.payment.gateway.base.url");
    }

    public Response extendSubscription(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .header("x-stl-client", "CMS")
                .body(requestBody)
                .when()
                .post("/api/subscription/extend");
    }

    public Response extendAppStoreFreeSubscription(Object requestBody, String token) {
        return given()
                .spec(getRequestSpec(appStorePaymentGatewayUrl))
                .header("Authorization", "Bearer " + token)
                .header("x-stl-client", "CMS")
                .body(requestBody)
                .when()
                .post("/api/subscription/extend/free");
    }
}
