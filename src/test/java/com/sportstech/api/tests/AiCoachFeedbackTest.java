package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.ChatMgmtClient;
import com.sportstech.api.models.SubmitFeedbackRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Epic("Chat Management")
@Feature("AI Coach Feedback")
@Tag("ai_coach")
public class AiCoachFeedbackTest extends BaseApiTest {

    private ChatMgmtClient chatMgmtClient;

    @BeforeAll
    public void setup() {
        chatMgmtClient = new ChatMgmtClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Get all AI coach users list")
    @Description("Verifies the API can retrieve all AI coach users list successfully.")
    public void testGetAllAiCoachUsersList() {
        Response response = chatMgmtClient.getAllAiCoachUsersList(0, 10, "createdDate,desc", token);
        assertEquals(200, response.statusCode(),
                "Get all AI coach users list failed — " + response.body().asString());
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get one user chat history")
    @Description("Verifies the API can retrieve the chat history for a dynamically passed user.")
    public void testGetOneUserChatHistory(int userId, int sessionId, List<Integer> messageIds,
                                          String reaction, String correctedResponse,
                                          String category, String comments) {
        Response response = chatMgmtClient.getOneUserChat(userId, 0, 10, "id,desc", token);
        assertEquals(200, response.statusCode(),
                "Get one user chat history failed for userId " + userId + " — " + response.body().asString());
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Submit AI coach feedback")
    @Description("Verifies the AI coach feedback can be submitted dynamically.")
    public void testSubmitFeedback(int userId, int sessionId, List<Integer> messageIds,
                                   String reaction, String correctedResponse,
                                   String category, String comments) {
        SubmitFeedbackRequest requestBody = SubmitFeedbackRequest.builder()
                .userId(userId).sessionId(sessionId).messageIds(messageIds)
                .reaction(reaction).correctedResponse(correctedResponse)
                .category(category).comments(comments)
                .build();

        Response response = chatMgmtClient.submitFeedback(requestBody, token);
        assertEquals(200, response.statusCode(),
                "Submit Feedback failed for userId " + userId + " — " + response.body().asString());
    }

    @Test
    @Story("Validate partial search for AI coach feedback")
    @Description("Verifies partial search query functionality.")
    public void testPartialSearch() {
        Response response = chatMgmtClient.searchFeedback(0, 30, "createdDate,desc", "user.id==140", token);
        assertEquals(200, response.statusCode(),
                "Partial search feedback failed — " + response.body().asString());
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get AI coach analytics")
    @Description("Verifies getting the analytics for an AI coach user dynamically.")
    public void testGetAiCoachAnalytics(int userId, int sessionId, List<Integer> messageIds,
                                        String reaction, String correctedResponse,
                                        String category, String comments) {
        Response response = chatMgmtClient.getAiCoachAnalytics(userId, token);
        assertEquals(200, response.statusCode(),
                "Get AI coach analytics failed for userId " + userId + " — " + response.body().asString());
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.AiCoachDataProvider#provideAiCoachData")
    @Story("Get recent feedback log")
    @Description("Verifies getting recent feedback logs for an AI coach user dynamically.")
    public void testGetRecentFeedbackLog(int userId, int sessionId, List<Integer> messageIds,
                                         String reaction, String correctedResponse,
                                         String category, String comments) {
        Response response = chatMgmtClient.getRecentFeedbackLog(userId, token);
        assertEquals(200, response.statusCode(),
                "Get recent feedback log failed for userId " + userId + " — " + response.body().asString());
    }
}
