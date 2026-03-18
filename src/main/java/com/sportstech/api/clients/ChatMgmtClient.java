package com.sportstech.api.clients;

import com.sportstech.api.config.ConfigLoader;
import io.restassured.response.Response;
import static io.restassured.RestAssured.given;
import com.sportstech.api.models.SubmitFeedbackRequest;

public class ChatMgmtClient extends BaseClient {

    private final String baseUrl;

    public ChatMgmtClient() {
        this.baseUrl = ConfigLoader.getInstance().getProperty("chat-mgmt.base.url");
    }

    public Response getAllAiCoachUsersList(int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/ai-coach/feedback/");
    }

    public Response getOneUserChat(int userId, int page, int size, String sort, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .pathParam("userId", userId)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .when()
                .get("/api/ai-coach/feedback/chat-history/{userId}");
    }

    public Response submitFeedback(SubmitFeedbackRequest request, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .body(request)
                .when()
                .post("/api/ai-coach/feedback");
    }

    public Response searchFeedback(int page, int size, String sort, String search, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .queryParam("page", page)
                .queryParam("size", size)
                .queryParam("sort", sort)
                .queryParam("search", search)
                .when()
                .get("/api/ai-coach/feedback");
    }

    public Response getAiCoachAnalytics(int userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .pathParam("userId", userId)
                .when()
                .get("/api/ai-coach/feedback/analytics/{userId}");
    }

    public Response getRecentFeedbackLog(int userId, String token) {
        return given()
                .spec(getRequestSpec(baseUrl))
                .header("Authorization", "Bearer " + token)
                .pathParam("userId", userId)
                .when()
                .get("/api/ai-coach/feedback/recent-feedback/{userId}");
    }
}
