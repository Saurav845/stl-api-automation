package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;

public class UserMgmtClient extends BaseClient {
    private final String baseUrl;

    public UserMgmtClient() {
        super();
        this.baseUrl = ConfigLoader.getInstance().getProperty("user.mgmt.base.url");
    }

    public Response getPersona(String userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/user/" + userId + "/persona");
    }

    public Response createPersona(Object personaRequest, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .header("x-stl-client", "CMS")
                .body(personaRequest)
                .when()
                .post("/api/user/persona");
    }

    public Response getOnboardingInfo(String userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/api/onboarding/" + userId);
    }

    public Response updateDob(String userId, Object dobRequest, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .header("x-stl-client", "CMS")
                .body(dobRequest)
                .when()
                .patch("/api/user/" + userId + "/profile/dob");
    }

    public Response deleteUser(String userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/api/user/" + userId);
    }

    public Response deleteCustomer(String userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("x-stl-client", "CMS")
                .when() // This one doesn't seem to require Auth token based on user request?
                        // Wait, user request says: "DELETE .../api/cms/customer/{{userId}}"
                        // User request for this one does NOT list Authorisation header explicitly in
                        // the text block at the bottom?
                        // "DELETE
                        // https://api-dev.sportstech.app/user-mgmt-svc/api/cms/customer/{{userId}}"
                        // The previous DELETE has "Authorisation - Bearer token ---"
                        // The last one doesn't have it listed.
                        // However, usually CMS endpoints require some auth or at least the API key.
                        // I will assume it might not need the Bearer token if it's a CMS internal
                        // thing, OR user forgot to list it.
                        // Given the previous POST to CMS/persona required it, this one might too or
                        // might relies on x-api-key only.
                        // I'll check the text again.
                        // Text:
                        // DELETE https://api-dev.sportstech.app/user-mgmt-svc/api/user/{{userId}}
                        // Authorisation - Bearer token ---
                        //
                        // DELETE
                        // https://api-dev.sportstech.app/user-mgmt-svc/api/cms/customer/{{userId}}
                        // (No headers listed below it)
                .when()
                .delete("/api/cms/customer/" + userId);
    }
}
