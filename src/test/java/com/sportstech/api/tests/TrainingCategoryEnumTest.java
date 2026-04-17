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
@Story("Training Category Management")
@Tag("gym_enums")
public class TrainingCategoryEnumTest extends BaseApiTest {

    private GymEnumClient gymEnumClient;

    @BeforeAll
    public void setup() {
        gymEnumClient = new GymEnumClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Admin can fetch all training categories")
    @Description("Verifies the GET training categories list API")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testGetAllTrainingCategories() {
        Response response = gymEnumClient.getTrainingCategories(0, 10, "id,desc", token);
        assertEquals(200, response.statusCode(), "Get all training categories failed — " + response.body().asString());
        assertNotNull(response.jsonPath().get("data.content"), "Content should not be null");
    }

    @Test
    @Story("Admin can create, get, and edit a training category")
    @Description("Verifies the POST, GET {id}, and PATCH training category APIs")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testCreateAndEditTrainingCategory() {
        String uniqueMarker = String.valueOf(System.currentTimeMillis());
        String initialValue = "TEST_TC_" + uniqueMarker;

        // 1. Create a new Training Category (reusing MuscleGroupRequest as schema is identical)
        MuscleGroupRequest createRequest = MuscleGroupRequest.builder()
                .value(initialValue)
                .index(99)
                .displayName("Test Category " + uniqueMarker)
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

        Response createResponse = gymEnumClient.createTrainingCategory(createRequest, token);
        assertEquals(200, createResponse.statusCode(), "Create Training Category failed — " + createResponse.body().asString());
        
        Integer newId = createResponse.jsonPath().get("data.id");
        assertNotNull(newId, "Created Training Category ID must not be null");

        // 2. Get the created Training Category by ID
        Response getResponse = gymEnumClient.getTrainingCategoryById(newId, token);
        assertEquals(200, getResponse.statusCode(), "Get Training Category by ID failed — " + getResponse.body().asString());
        assertEquals(initialValue, getResponse.jsonPath().getString("data.value"), "Value mismatch on GET");

        // 3. Edit the Training Category
        String updatedValue = "UPDATED_TC_" + uniqueMarker;
        createRequest.setValue(updatedValue);
        createRequest.setIndex(100);

        Response updateResponse = gymEnumClient.updateTrainingCategory(newId, createRequest, token);
        assertEquals(200, updateResponse.statusCode(), "Update Training Category failed — " + updateResponse.body().asString());
        assertEquals(updatedValue, updateResponse.jsonPath().getString("data.value"), "Value not updated correctly");
        assertEquals(100, updateResponse.jsonPath().getInt("data.index"), "Index not updated correctly");
    }
}
