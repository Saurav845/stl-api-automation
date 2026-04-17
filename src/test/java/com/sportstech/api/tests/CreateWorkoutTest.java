package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Epic("Workout Management")
@Feature("Workout Creation")
public class CreateWorkoutTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    private CreateWorkoutRequest buildCreateWorkoutRequest(String type) {
        CreateWorkoutRequest.Translation enTransTrain = CreateWorkoutRequest.Translation.builder().language("en")
                .text("Training").build();
        CreateWorkoutRequest.Translation deTransTrain = CreateWorkoutRequest.Translation.builder().language("de")
                .text("Training").build();
        CreateWorkoutRequest.Stage stage = CreateWorkoutRequest.Stage.builder()
                .duration(1800)
                .nameTranslations(Arrays.asList(enTransTrain, deTransTrain))
                .build();

        CreateWorkoutRequest.FileDetail fileDetail = CreateWorkoutRequest.FileDetail.builder()
                .name("dark mode")
                .description("")
                .url("https://d1m4wo00y9ipwm.cloudfront.net/workout/image/5d4101ae-c8b8-4afe-912a-7b256e91a2aa_f4fa9580-5b6e-44f1-a7c4-011db9765c59_251216_Sportstech_Journey_Jens_Fischer_RUN.png")
                .secured(false)
                .build();
        CreateWorkoutRequest.Image image = CreateWorkoutRequest.Image.builder()
                .file(fileDetail)
                .type("WORKOUT_IMAGE")
                .build();

        CreateWorkoutRequest.Trainer trainer = CreateWorkoutRequest.Trainer.builder().id("31").build();

        CreateWorkoutRequest.Translation enDesc = CreateWorkoutRequest.Translation.builder().language("en")
                .text("english").build();
        CreateWorkoutRequest.Translation deDesc = CreateWorkoutRequest.Translation.builder().language("de")
                .text("german").build();

        CreateWorkoutRequest.Translation enTitle = CreateWorkoutRequest.Translation.builder().language("en")
                .text("Hill View").build();
        CreateWorkoutRequest.Translation deTitle = CreateWorkoutRequest.Translation.builder().language("de")
                .text("Aussicht auf die Hügel").build();

        CreateWorkoutRequest.ActivityType act1 = CreateWorkoutRequest.ActivityType.builder().id(1).build();
        CreateWorkoutRequest.ActivityType act2 = CreateWorkoutRequest.ActivityType.builder().id(2).build();
        CreateWorkoutRequest.ActivityType act3 = CreateWorkoutRequest.ActivityType.builder().id(3).build();

        List<CreateWorkoutRequest.EquipmentSub> equipmentSubcategories =
                "staging".equalsIgnoreCase(CONFIG.getEnv())
                        ? Arrays.asList(
                                CreateWorkoutRequest.EquipmentSub.builder().id(55).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(56).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(57).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(58).build())
                        : Arrays.asList(
                                CreateWorkoutRequest.EquipmentSub.builder().id(236).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(237).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(238).build(),
                                CreateWorkoutRequest.EquipmentSub.builder().id(240).build());

        return CreateWorkoutRequest.builder()
                .duration(1800)
                .guided(true)
                .supportedLanguages(Collections.singletonList("en"))
                .videoUrl("https://d1m4wo00y9ipwm.cloudfront.net/workout/video/d65c5051-fd8a-45b7-9239-4d6e88ed5f0e_Problem monitor.mp4")
                .equipmentType("DEVICE")
                .difficulty("BEGINNER")
                .type(type)
                .applicableClients(Arrays.asList("STLIOS", "STLANDROID"))
                .stagesList(Collections.singletonList(stage))
                .imageList(Collections.singletonList(image))
                .contentAccessTypes(Collections.singletonList("STLPLUS"))
                .contentAccessLevel(1)
                .trainers(Collections.singletonList(trainer))
                .descTranslations(Arrays.asList(enDesc, deDesc))
                .titleTranslations(Arrays.asList(enTitle, deTitle))
                .workoutActivityType(Arrays.asList(act1, act2, act3))
                .equipmentSubcategory(equipmentSubcategories)
                .build();
    }

    @Test
    @DisplayName("Create Landscape Workout")
    @Story("User can successfully create a LANDSCAPE workout")
    @Description("Verifies the Create Workout API with type LANDSCAPE using raw payload.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @Tag("create_workout")
    public void testCreateLandscapeWorkout() {
        String eqSubsJson = "staging".equalsIgnoreCase(CONFIG.getEnv())
                ? "[{\"id\":55},{\"id\":56},{\"id\":57},{\"id\":58}]"
                : "[{\"id\":236},{\"id\":237},{\"id\":238},{\"id\":240}]";

        String rawPayload = "{\"duration\":1800,\"isGuided\":true,\"supportedLanguages\":[\"en\"],"
                + "\"videoUrl\":\"https://d1m4wo00y9ipwm.cloudfront.net/workout/video/d65c5051-fd8a-45b7-9239-4d6e88ed5f0e_Problem monitor.mp4\","
                + "\"equipmentType\":\"DEVICE\",\"difficulty\":\"BEGINNER\",\"type\":\"LANDSCAPE\","
                + "\"applicableClients\":[\"STLIOS\",\"STLANDROID\"],"
                + "\"stagesList\":[{\"nameTranslations\":[{\"language\":\"en\",\"text\":\"Training\"},{\"language\":\"de\",\"text\":\"Training\"}],\"duration\":1800}],"
                + "\"imageList\":[{\"file\":{\"name\":\"dark mode\",\"description\":\"\","
                + "\"url\":\"https://d1m4wo00y9ipwm.cloudfront.net/workout/image/5d4101ae-c8b8-4afe-912a-7b256e91a2aa_f4fa9580-5b6e-44f1-a7c4-011db9765c59_251216_Sportstech_Journey_Jens_Fischer_RUN.png\","
                + "\"secured\":false},\"type\":\"WORKOUT_IMAGE\"}],"
                + "\"contentAccessTypes\":[\"STLPLUS\"],\"contentAccessLevel\":1,"
                + "\"trainers\":[{\"id\":\"31\"}],"
                + "\"descTranslations\":[{\"language\":\"en\",\"text\":\"english\"},{\"language\":\"de\",\"text\":\"german\"}],"
                + "\"titleTranslations\":[{\"language\":\"en\",\"text\":\"Hill View\"},{\"language\":\"de\",\"text\":\"Aussicht auf die H\\u00fcgel\"}],"
                + "\"workoutActivityType\":[{\"id\":1},{\"id\":2},{\"id\":3}],"
                + "\"equipmentSubcategory\":" + eqSubsJson + "}";

        Response response = workoutClient.createWorkout(rawPayload, token);

        assertEquals(200, response.statusCode(), "Create LANDSCAPE Workout should return 200 — " + response.body().asString());

        String msg = response.jsonPath().getString("message");
        assertTrue("Erfolgreich".equals(msg) || "Successful".equals(msg), "Success message should match");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");
        assertNotNull(response.jsonPath().get("data.id"), "Workout ID should be generated");
        assertEquals("LANDSCAPE", response.jsonPath().getString("data.type"), "Workout type should be LANDSCAPE");
    }

    @Test
    @DisplayName("Create Normal Workout Fails")
    @Story("User cannot create a NORMAL workout via generic type")
    @Description("Verifies the Create Workout API fails when type is NORMAL.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("create_workout_negative")
    public void testCreateNormalWorkoutFails() {
        Response response = workoutClient.createWorkout(buildCreateWorkoutRequest("NORMAL"), token);
        assertNotEquals(200, response.statusCode(), "API call should NOT return 200 OK for NORMAL type");
    }

    @Test
    @DisplayName("Create Gym Workout Fails")
    @Story("User cannot create a GYM workout via generic type")
    @Description("Verifies the Create Workout API fails when type is GYM.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("create_workout_negative")
    public void testCreateGymWorkoutFails() {
        Response response = workoutClient.createWorkout(buildCreateWorkoutRequest("GYM"), token);
        assertNotEquals(200, response.statusCode(), "API call should NOT return 200 OK for GYM type");
    }

    @Test
    @DisplayName("Search Guided Workout")
    @Story("User can search specific workout inside Guided Workout")
    @Description("Verifies the GET API to search specific workout inside Guided Workout")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("view_workout")
    public void testSearchGuidedWorkout() {
        String search = "((published==true) and (titles==*Dev* or trainerNames==*Dev*) and (type==LANDSCAPE) and (isGuided==true))";

        Response response = workoutClient.getViewWorkouts(search, 0, 20, "id,desc", token);

        assertEquals(200, response.statusCode(), "Search Specific Guided Workout should return 200");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");
    }

    @Test
    @DisplayName("Get All Guided Workouts")
    @Story("User can GET all landscape workouts with guided true")
    @Description("Verifies the GET API for landscape workouts with guided true and asserts isGuided is true in response")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("view_workout")
    public void testGetAllGuidedWorkouts() {
        String search = "isGuided==true and type==LANDSCAPE";

        Response response = workoutClient.getViewWorkouts(search, 0, 200, "id,desc", token);

        assertEquals(200, response.statusCode(), "Get All Landscape Guided Workouts should return 200");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");

        List<Boolean> isGuidedList = response.jsonPath().getList("data.content.isGuided", Boolean.class);
        if (isGuidedList != null && !isGuidedList.isEmpty()) {
            isGuidedList.forEach(isGuided ->
                    assertTrue(isGuided, "Each workout in the response should have isGuided as true"));
        }
    }
}
