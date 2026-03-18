package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.SubscriptionMgmtClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SubscriptionExtensionRequest;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.hamcrest.Matchers.*;

@Epic("Subscription Management")
@Feature("Subscription Extension")
@Tag("subscription")
public class SubscriptionExtensionTests {

    private static AuthClient authClient;
    private static SubscriptionMgmtClient subscriptionMgmtClient;
    private static String token;

    @BeforeAll
    static void setup() {
        authClient = new AuthClient();
        subscriptionMgmtClient = new SubscriptionMgmtClient();

        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        Response response = authClient.login(loginReq);
        response.then().statusCode(allOf(greaterThanOrEqualTo(200), lessThan(300)));
        token = response.path("data.token");
        Assertions.assertNotNull(token, "Auth Token is null, login failed");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.SubscriptionDataProvider#provideSubscriptionExtensionData")
    @Story("Extend Subscription based on Platform")
    public void testSubscriptionExtension(String platform, Long userId, String email, Integer extensionDays,
            Long extensionTime, String extensionReason, String subscriptionOrderId,
            boolean needReasonCategory) {

        SubscriptionExtensionRequest.SubscriptionExtensionRequestBuilder builder = SubscriptionExtensionRequest
                .builder()
                .platform(platform)
                .userId(userId)
                .email(email)
                .extensionDays(extensionDays)
                .extensionTime(extensionTime)
                .extensionReason(extensionReason)
                .subscriptionOrderId(subscriptionOrderId);

        if (needReasonCategory) {
            builder.freeExtensionReasonCategory(
                    SubscriptionExtensionRequest.FreeExtensionReasonCategory.builder().id(1).build());
        }

        SubscriptionExtensionRequest requestBody = builder.build();

        Response response = subscriptionMgmtClient.extendSubscription(requestBody, token);

        System.out.println("API Output for " + platform + ": " + response.getBody().asString());

        validateSuccessResponse(response, 200, 201); // Usually 200 or 201 for successes
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.SubscriptionDataProvider#provideSubscriptionExtensionData")
    @Story("Extend App Store Free Subscription")
    public void testAppStoreFreeExtension(String platform, Long userId, String email, Integer extensionDays,
            Long extensionTime, String extensionReason, String subscriptionOrderId,
            boolean needReasonCategory) {

        // Setup only applies to APP_STORE based on requested spec
        if (!"APP_STORE".equalsIgnoreCase(platform)) {
            return;
        }

        com.sportstech.api.models.AppStoreExtensionRequest requestBody = com.sportstech.api.models.AppStoreExtensionRequest
                .builder()
                .email(email)
                .extensionDays(extensionDays)
                .freeExtensionReason(extensionReason)
                .freeExtensionReasonCategory(
                        SubscriptionExtensionRequest.FreeExtensionReasonCategory.builder().id(1).build())
                .build();

        Response response = subscriptionMgmtClient.extendAppStoreFreeSubscription(requestBody, token);

        System.out.println("API Output for App Store Free Extension: " + response.getBody().asString());

        validateSuccessResponse(response, 200);

        response.then()
                .body("message", equalTo("Successful"))
                .body("status", equalTo(200))
                .body("data.subscriptionPlan", notNullValue())
                .body("data.subscriptionPayment", notNullValue())
                .body("data.freeExtension", equalTo(true));

        // Extract dynamically required fields for validation logging
        String retrievedEmail = response.path("data.customerDetails.email");
        Integer extractedDays = response.path("data.freeExtensionDays");

        Assertions.assertEquals(email, retrievedEmail, "Emails should match!");
        Assertions.assertEquals(extensionDays, extractedDays, "Extension days should match the payload");
    }

    private void validateSuccessResponse(Response response, int... expectedCodes) {
        boolean match = false;
        for (int expected : expectedCodes) {
            if (response.statusCode() == expected) {
                match = true;
                break;
            }
        }
        if (!match) {
            String message = null;
            try {
                message = response.path("message");
            } catch (Exception e) {
            }
            Assertions.fail("API Response failed! Error Code: " + response.statusCode() + " Message: "
                    + (message != null ? message : response.asString()));
        }
    }
}
