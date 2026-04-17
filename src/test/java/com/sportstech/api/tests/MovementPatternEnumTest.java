package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.GymEnumClient;
import com.sportstech.api.models.MuscleGroupRequest;
import com.sportstech.api.models.MuscleGroupRequest.Translation;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Workout Engine")
@Feature("Gym Enums")
@Story("Movement Pattern Management")
@Tag("gym_enums")
public class MovementPatternEnumTest extends BaseApiTest {

    private GymEnumClient gymEnumClient;

    @BeforeAll
    public void setup() {
        gymEnumClient = new GymEnumClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Admin can fetch all movement patterns")
    @Description("Verifies the GET movement patterns list API")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testGetAllMovementPatterns() {
        Response response = gymEnumClient.getMovementPatterns(0, 10, "index,desc", token);
        assertEquals(200, response.statusCode(), "Get all movement patterns failed — " + response.body().asString());
        assertNotNull(response.jsonPath().get("data.content"), "Content should not be null");
    }

    @Test
    @Story("Admin can create, get, and edit a movement pattern")
    @Description("Verifies the POST, GET {id}, and PATCH movement pattern APIs")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testCreateAndEditMovementPattern() {
        String uniqueMarker = String.valueOf(System.currentTimeMillis());
        String initialValue = "TEST_MP_" + uniqueMarker;

        // 1. Create a new Movement Pattern (reusing MuscleGroupRequest as schema is identical)
        MuscleGroupRequest createRequest = MuscleGroupRequest.builder()
                .value(initialValue)
                .index(99)
                .displayName("Test Pattern " + uniqueMarker)
                .active(true)
                .displayNameTranslations(Arrays.asList(
                        Translation.builder().language("en").text("Test Engl " + uniqueMarker).build(),
                        Translation.builder().language("de").text("Test Ger " + uniqueMarker).build()
                ))
                .descriptionTranslations(Arrays.asList(
                        Translation.builder().language("en").text("Desc").build(),
                        Translation.builder().language("de").text("Desc").build()
                ))
                .build();

        Response createResponse = gymEnumClient.createMovementPattern(createRequest, token);
        assertEquals(200, createResponse.statusCode(), "Create Movement Pattern failed — " + createResponse.body().asString());
        
        Integer newId = createResponse.jsonPath().get("data.id");
        assertNotNull(newId, "Created Movement Pattern ID must not be null");

        // 2. Get the created Movement Pattern by ID
        Response getResponse = gymEnumClient.getMovementPatternById(newId, token);
        assertEquals(200, getResponse.statusCode(), "Get Movement Pattern by ID failed — " + getResponse.body().asString());
        assertEquals(initialValue, getResponse.jsonPath().getString("data.value"), "Value mismatch on GET");

        // 3. Edit the Movement Pattern
        String updatedValue = "UPDATED_MP_" + uniqueMarker;
        createRequest.setValue(updatedValue);
        createRequest.setIndex(100);

        Response updateResponse = gymEnumClient.updateMovementPattern(newId, createRequest, token);
        assertEquals(200, updateResponse.statusCode(), "Update Movement Pattern failed — " + updateResponse.body().asString());
        assertEquals(updatedValue, updateResponse.jsonPath().getString("data.value"), "Value not updated correctly");
        assertEquals(100, updateResponse.jsonPath().getInt("data.index"), "Index not updated correctly");
    }
}
