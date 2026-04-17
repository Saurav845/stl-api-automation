package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutAccessoriesClient;
import com.sportstech.api.models.WorkoutAccessoriesRequest;
import com.sportstech.api.models.WorkoutAccessoriesRequest.Translation;
import com.sportstech.api.models.WorkoutAccessoriesRequest.ImageEntry;
import com.sportstech.api.models.WorkoutAccessoriesRequest.ImageEntry.FileDetail;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Workout Engine")
@Feature("Workout Accessories")
@Story("Accessories Management")
@Tag("workout_accessories")
public class WorkoutAccessoriesTest extends BaseApiTest {

    private WorkoutAccessoriesClient accessoriesClient;

    @BeforeAll
    public void setup() {
        accessoriesClient = new WorkoutAccessoriesClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("Admin can fetch all accessories")
    @Description("Verifies the GET accessories list API")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testGetAllAccessories() {
        Response response = accessoriesClient.getAccessories(0, 10, "id,desc", token);
        assertEquals(200, response.statusCode(), "Get all accessories failed — " + response.body().asString());
        assertNotNull(response.jsonPath().get("data.content"), "Content should not be null");
    }

    @Test
    @Story("Admin can create, get, edit, and delete an accessory")
    @Description("Verifies the POST, GET {id}, PATCH, and DELETE accessories APIs")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testCreateEditDeleteAccessory() {
        String uniqueMarker = String.valueOf(System.currentTimeMillis());
        String initialValue = "TEST_ACC_" + uniqueMarker;

        // 1. Create a new Accessory
        WorkoutAccessoriesRequest createRequest = WorkoutAccessoriesRequest.builder()
                .value(initialValue)
                .nameTranslations(Arrays.asList(
                        Translation.builder().language("en").text("Acc En " + uniqueMarker).build(),
                        Translation.builder().language("de").text("Acc De " + uniqueMarker).build()
                ))
                .imageList(Collections.emptyList())
                .images(Collections.emptyMap())
                .build();

        Response createResponse = accessoriesClient.createAccessory(createRequest, token);
        assertEquals(200, createResponse.statusCode(), "Create Accessory failed — " + createResponse.body().asString());
        
        Integer newId = createResponse.jsonPath().get("data.id");
        assertNotNull(newId, "Created Accessory ID must not be null");

        // 2. Get the created Accessory by ID
        Response getResponse = accessoriesClient.getAccessoryById(newId, token);
        assertEquals(200, getResponse.statusCode(), "Get Accessory by ID failed — " + getResponse.body().asString());
        assertEquals(initialValue, getResponse.jsonPath().getString("data.value"), "Value mismatch on GET");

        // 3. Edit the Accessory
        String updatedValue = "UPDATED_ACC_" + uniqueMarker;
        createRequest.setValue(updatedValue);

        Response updateResponse = accessoriesClient.updateAccessory(newId, createRequest, token);
        assertEquals(200, updateResponse.statusCode(), "Update Accessory failed — " + updateResponse.body().asString());
        assertEquals(updatedValue, updateResponse.jsonPath().getString("data.value"), "Value not updated correctly");

        // 4. Delete the Accessory
        Response deleteResponse = accessoriesClient.deleteAccessory(newId, token);
        assertEquals(200, deleteResponse.statusCode(), "Delete Accessory failed — " + deleteResponse.body().asString());
        assertEquals("deleted", deleteResponse.jsonPath().getString("data"), "Response data should be 'deleted'");
    }
}
