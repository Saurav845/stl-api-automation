package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.UserMgmtClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.AddCmsUserRequest;
import com.sportstech.api.models.DobRequest;
import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.hamcrest.Matchers.*;

@Epic("CMS User Management")
@Feature("CMS Operations")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("cms_user")
public class CmsUserTests {

    private static AuthClient authClient;
    private static UserMgmtClient userMgmtClient;
    private static String token;

    @BeforeAll
    static void setup() {
        authClient = new AuthClient();
        userMgmtClient = new UserMgmtClient();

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

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideCmsUserData")
    @Order(1)
    @Story("Get User Persona by User ID")
    @Description("Fetch and print specific data blocks to verify returning parts of persona")
    public void testGetUserPersona(String userId, String email, String dob) {
        Response response = userMgmtClient.getPersona(userId, token);

        System.out.println("API Output CMS Persona userId: " + userId);

        validateSuccessResponse(response, 200);

        response.then().body("message", equalTo("Success"));

        Object cmsUser = response.path("data.cmsUser");
        Object customer = response.path("data.customer");
        Object trainer = response.path("data.trainer");
        Object nutritionist = response.path("data.nutritionist");
        Object onlineShop = response.path("data.onlineShop");
        Object neoUser = response.path("data.neoUser");

        System.out.println("1. cmsUser: " + (cmsUser != null ? cmsUser.toString() : "null"));
        System.out.println("2. customer: " + (customer != null ? customer.toString() : "null"));
        System.out.println("3. trainer: " + (trainer != null ? trainer.toString() : "null"));
        System.out.println("4. nutritionist: " + (nutritionist != null ? nutritionist.toString() : "null"));
        System.out.println("5. onlineShop: " + (onlineShop != null ? onlineShop.toString() : "null"));
        System.out.println("6. neoUser: " + (neoUser != null ? neoUser.toString() : "null"));
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideCmsUserData")
    @Order(2)
    @Story("Add CMS User by Email")
    public void testAddCmsUser(String userId, String email, String dob) {
        AddCmsUserRequest body = AddCmsUserRequest.builder()
                .email(email)
                .build();

        Response response = userMgmtClient.createPersona(body, token);

        validateSuccessResponse(response, 200, 201); // 201 for Created

        response.then()
                .body("message", equalTo("Success"))
                .body("data.email", equalTo(email))
                .body("data.userId", notNullValue());
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideUserId")
    @Order(3)
    @Story("Get Onboarding Info by User ID")
    public void testGetOnboardingInfo(String userId) {
        Response response = userMgmtClient.getOnboardingInfo(userId, token);

        validateSuccessResponse(response, 200);

        response.then().body("message", equalTo("Success"));

        String signUpType = response.path("data[0].signUpType");
        System.out.println("User " + userId + " SignUpType is: " + signUpType);

        Assertions.assertNotNull(signUpType, "SignUpType should not be null");
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideCmsUserData")
    @Order(4)
    @Story("Update User DOB")
    public void testUpdateDob(String userId, String email, String dob) {
        DobRequest body = DobRequest.builder()
                .dob(dob)
                .build();

        Response response = userMgmtClient.updateDob(userId, body, token);

        validateSuccessResponse(response, 200);

        response.then()
                .body("message", equalTo("Success"))
                .body("data", equalTo("User profile updated"));
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideUserId")
    @Order(6)
    @Story("Delete User Account")
    @Disabled("Skipped destructive delete step to prevent active test users from being fully deleted in regression runs")
    public void testDeleteUserAccount(String userId) {
        Response response = userMgmtClient.deleteUser(userId, token);
        validateSuccessResponse(response, 200, 204); // 204 No Content applies for deletions
        response.then().statusCode(anyOf(is(200), is(204)));
    }

    @ParameterizedTest
    @MethodSource("com.sportstech.api.providers.CmsUserDataProvider#provideUserId")
    @Order(5)
    @Story("Delete Customer Persona")
    @Disabled("Skipped destructive delete step to prevent active test users from being fully deleted in regression runs")
    public void testDeleteCustomerPersona(String userId) {
        Response response = userMgmtClient.deleteCustomer(userId, token);
        validateSuccessResponse(response, 200, 204);
        response.then().statusCode(anyOf(is(200), is(204)));
    }
}
