package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.UserMgmtClient;
import com.sportstech.api.models.DobRequest;
import com.sportstech.api.models.PersonaRequest;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.*;

import static org.hamcrest.Matchers.*;

@Epic("User Management Service")
@Feature("User Persona and Profile Management")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("user-mgmt")
public class UserMgmtTests extends BaseApiTest {

    private UserMgmtClient userMgmtClient;

    @BeforeAll
    public void setup() {
        userMgmtClient = new UserMgmtClient();
        loginWithDefaultUser(); // populates this.token and this.userId
        Assertions.assertNotNull(userId, "UserId should not be null after login");
    }

    @Test
    @Order(1)
    @Story("Get User Persona")
    @Description("Verify that we can retrieve the user persona.")
    @DisplayName("Get User Persona")
    void testGetPersona() {
        userMgmtClient.getPersona(userId, token)
                .then()
                .statusCode(anyOf(is(200), is(404)));
    }

    @Test
    @Order(2)
    @Story("Create/Update CMS Persona")
    @Description("Verify that we can create or update a persona via CMS endpoint.")
    @DisplayName("Create CMS Persona")
    void testCreatePersona() {
        String email = CONFIG.getProperty("test.user.email");
        PersonaRequest body = PersonaRequest.builder()
                .email(email)
                .build();

        Response response = userMgmtClient.createPersona(body, token);

        if (response.statusCode() == 201) {
            response.then()
                    .body("message", equalTo("Success"))
                    .body("data.userId", notNullValue())
                    .body("data.email", equalTo(email));
        } else if (response.statusCode() == 500) {
            response.then().body("message", containsString("CMS persona already exists"));
        } else {
            response.then().statusCode(201);
        }
    }

    @Test
    @Order(3)
    @Story("Update User DOB")
    @Description("Verify that we can update the user's date of birth.")
    @DisplayName("Update DOB")
    void testUpdateDob() {
        DobRequest body = DobRequest.builder()
                .dob("2000-01-01")
                .build();

        userMgmtClient.updateDob(userId, body, token)
                .then()
                .statusCode(200)
                .body("message", equalTo("Success"));
    }

    @Test
    @Order(4)
    @Story("Delete User")
    @Description("Verify that we can delete the user.")
    @DisplayName("Delete User")
    @Disabled("Skipping destructive test to prevent deleting the test user.")
    void testDeleteUser() {
        userMgmtClient.deleteUser(userId, token)
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }

    @Test
    @Order(5)
    @Story("Delete Customer (CMS)")
    @Description("Verify that we can delete the customer via CMS endpoint.")
    @DisplayName("Delete Customer")
    @Disabled("Skipping destructive test to prevent deleting the test user.")
    void testDeleteCustomer() {
        userMgmtClient.deleteCustomer(userId, token)
                .then()
                .statusCode(anyOf(is(200), is(204)));
    }
}
