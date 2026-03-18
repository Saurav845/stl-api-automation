package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.ChatMgmtClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SubmitFeedbackRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Epic("Chat Management")
@Feature("AI Coach Feedback")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Tag("ai_coach")
public class AiCoachFeedbackTest {

    private ChatMgmtClient chatMgmtClient;
    private String token;

    private boolean validateResponse(Response response, String apiName) {
        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);
        if (statusCode != 200) {
            System.out.println("ERROR: " + apiName + " failed. Body: " + response.getBody().asString());
            return false;
        }
        return true;
    }

    @BeforeAll
    public void setup() {
        chatMgmtClient = new ChatMgmtClient();
        AuthClient authClient = new AuthClient();
        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        Response loginResponse = authClient.login(loginReq);
        if (!validateResponse(loginResponse, "Login")) {
            throw new RuntimeException("Failed to login and get token");
        }
        token = loginResponse.jsonPath().getString("data.token");
    }


    @Test
    @Story("Get all AI coach users list")
    @Description("Verifies the API can retrieve all AI coach users list successfully.")
    public void testGetAllAiCoachUsersList() {
        Response response = chatMgmtClient.getAllAiCoachUsersList(0, 10, "createdDate,desc", token);
        boolean isValid = validateResponse(response, "Get all AI coach users list");
        assertEquals(true, isValid, "Response should be valid and return 200");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get one user chat history")
    @Description("Verifies the API can retrieve the chat history for a dynamically passed user.")
    public void testGetOneUserChatHistory(int userId, int sessionId, List<Integer> messageIds, String reaction, String correctedResponse, String category, String comments) {
        Response response = chatMgmtClient.getOneUserChat(userId, 0, 10, "id,desc", token);
        boolean isValid = validateResponse(response, "Get one user chat hierarchy for userId: " + userId);
        assertEquals(true, isValid, "Response should be valid and return 200");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Submit AI coach feedback")
    @Description("Verifies the AI coach feedback can be submitted dynamically.")
    public void testSubmitFeedback(int userId, int sessionId, List<Integer> messageIds, String reaction, String correctedResponse, String category, String comments) {
        SubmitFeedbackRequest requestBody = SubmitFeedbackRequest.builder()
                .userId(userId)
                .sessionId(sessionId)
                .messageIds(messageIds)
                .reaction(reaction)
                .correctedResponse(correctedResponse)
                .category(category)
                .comments(comments)
                .build();

        Response response = chatMgmtClient.submitFeedback(requestBody, token);
        boolean isValid = validateResponse(response, "Submit Feedback for userId: " + userId);
        assertEquals(true, isValid, "Response should be valid and return 200");
    }

    @Test
    @Story("Validate partial search for AI coach feedback")
    @Description("Verifies partial search query functionality.")
    public void testPartialSearch() {
        Response response = chatMgmtClient.searchFeedback(0, 30, "createdDate,desc", "user.id==140", token);
        boolean isValid = validateResponse(response, "Partial search feedback");
        assertEquals(true, isValid, "Response should be valid and return 200");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get AI coach analytics")
    @Description("Verifies getting the analytics for an AI coach user dynamically.")
    public void testGetAiCoachAnalytics(int userId, int sessionId, List<Integer> messageIds, String reaction, String correctedResponse, String category, String comments) {
        Response response = chatMgmtClient.getAiCoachAnalytics(userId, token);
        boolean isValid = validateResponse(response, "Get AI coach analytics for userId: " + userId);
        assertEquals(true, isValid, "Response should be valid and return 200");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get recent feedback log")
    @Description("Verifies getting recent feedback logs for an AI coach user dynamically.")
    public void testGetRecentFeedbackLog(int userId, int sessionId, List<Integer> messageIds, String reaction, String correctedResponse, String category, String comments) {
        Response response = chatMgmtClient.getRecentFeedbackLog(userId, token);
        boolean isValid = validateResponse(response, "Get recent feedback log for userId: " + userId);
        assertEquals(true, isValid, "Response should be valid and return 200");
    }
}
