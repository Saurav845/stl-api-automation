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
@Story("Target Region Management")
@Tag("gym_enums")
public class TargetRegionEnumTest extends BaseApiTest {

    private GymEnumClient gymEnumClient;

    @BeforeAll
    public void setup() {
        gymEnumClient = new GymEnumClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Admin can fetch all target regions")
    @Description("Verifies the GET target regions list API")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testGetAllTargetRegions() {
        Response response = gymEnumClient.getTargetRegions(0, 10, "id,desc", token);
        assertEquals(200, response.statusCode(), "Get all target regions failed — " + response.body().asString());
        assertNotNull(response.jsonPath().get("data.content"), "Content should not be null");
    }

    @Test
    @Story("Admin can create, get, and edit a target region")
    @Description("Verifies the POST, GET {id}, and PATCH target region APIs")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testCreateAndEditTargetRegion() {
        String uniqueMarker = String.valueOf(System.currentTimeMillis());
        String initialValue = "TEST_TR_" + uniqueMarker;

        // 1. Create a new Target Region (reusing MuscleGroupRequest as schema is identical)
        MuscleGroupRequest createRequest = MuscleGroupRequest.builder()
                .value(initialValue)
                .index(99)
                .displayName("Test Region " + uniqueMarker)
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

        Response createResponse = gymEnumClient.createTargetRegion(createRequest, token);
        assertEquals(200, createResponse.statusCode(), "Create Target Region failed — " + createResponse.body().asString());
        
        Integer newId = createResponse.jsonPath().get("data.id");
        assertNotNull(newId, "Created Target Region ID must not be null");

        // 2. Get the created Target Region by ID
        Response getResponse = gymEnumClient.getTargetRegionById(newId, token);
        assertEquals(200, getResponse.statusCode(), "Get Target Region by ID failed — " + getResponse.body().asString());
        assertEquals(initialValue, getResponse.jsonPath().getString("data.value"), "Value mismatch on GET");

        // 3. Edit the Target Region
        String updatedValue = "UPDATED_TR_" + uniqueMarker;
        createRequest.setValue(updatedValue);
        createRequest.setIndex(100);

        Response updateResponse = gymEnumClient.updateTargetRegion(newId, createRequest, token);
        assertEquals(200, updateResponse.statusCode(), "Update Target Region failed — " + updateResponse.body().asString());
        assertEquals(updatedValue, updateResponse.jsonPath().getString("data.value"), "Value not updated correctly");
        assertEquals(100, updateResponse.jsonPath().getInt("data.index"), "Index not updated correctly");
    }
}
