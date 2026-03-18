package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Epic("Workout Management")
@Feature("Workout Creation")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CreateWorkoutTest {

    private String token;
    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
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
        assertEquals(200, loginResponse.statusCode(), "Login should be successful");

        token = loginResponse.jsonPath().getString("data.token");
        assertNotNull(token, "Token should not be null");

        workoutClient = new WorkoutClient();
    }

    private boolean validateResponse(Response response, String apiName, int expectedStatusCode) {
        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);

        if (statusCode != expectedStatusCode) {
            System.out.println(
                    "ERROR: " + apiName + " failed. Expected " + expectedStatusCode + " but got " + statusCode);
            System.out.println("Body: " + response.getBody().asString());
            return false;
        }
        return true;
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

        String env = System.getProperty("env", "dev");
        List<CreateWorkoutRequest.EquipmentSub> equipmentSubcategories;
        if ("staging".equalsIgnoreCase(env)) {
            equipmentSubcategories = Arrays.asList(
                    CreateWorkoutRequest.EquipmentSub.builder().id(55).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(56).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(57).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(58).build());
        } else {
            equipmentSubcategories = Arrays.asList(
                    CreateWorkoutRequest.EquipmentSub.builder().id(236).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(237).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(238).build(),
                    CreateWorkoutRequest.EquipmentSub.builder().id(240).build());
        }

        return CreateWorkoutRequest.builder()
                .duration(1800)
                .guided(true)
                .supportedLanguages(Collections.singletonList("en"))
                .videoUrl(
                        "https://d1m4wo00y9ipwm.cloudfront.net/workout/video/d65c5051-fd8a-45b7-9239-4d6e88ed5f0e_Problem monitor.mp4")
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
    @Story("User can successfully create a LANDSCAPE workout")
    @Description("Verifies the Create Workout API with type LANDSCAPE using raw payload.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @Tag("create_workout")
    public void testCreateLandscapeWorkout() {
        String env = System.getProperty("env", "dev");
        String eqSubsJson = "staging".equalsIgnoreCase(env)
                ? "[{\"id\":55},{\"id\":56},{\"id\":57},{\"id\":58}]"
                : "[{\"id\":236},{\"id\":237},{\"id\":238},{\"id\":240}]";
        String rawPayload = "{\"duration\":1800,\"isGuided\":true,\"supportedLanguages\":[\"en\"],\"videoUrl\":\"https://d1m4wo00y9ipwm.cloudfront.net/workout/video/d65c5051-fd8a-45b7-9239-4d6e88ed5f0e_Problem monitor.mp4\",\"equipmentType\":\"DEVICE\",\"difficulty\":\"BEGINNER\",\"type\":\"LANDSCAPE\",\"applicableClients\":[\"STLIOS\",\"STLANDROID\"],\"stagesList\":[{\"nameTranslations\":[{\"language\":\"en\",\"text\":\"Training\"},{\"language\":\"de\",\"text\":\"Training\"}],\"duration\":1800}],\"imageList\":[{\"file\":{\"name\":\"dark mode\",\"description\":\"\",\"url\":\"https://d1m4wo00y9ipwm.cloudfront.net/workout/image/5d4101ae-c8b8-4afe-912a-7b256e91a2aa_f4fa9580-5b6e-44f1-a7c4-011db9765c59_251216_Sportstech_Journey_Jens_Fischer_RUN.png\",\"secured\":false},\"type\":\"WORKOUT_IMAGE\"}],\"contentAccessTypes\":[\"STLPLUS\"],\"contentAccessLevel\":1,\"trainers\":[{\"id\":\"31\"}],\"descTranslations\":[{\"language\":\"en\",\"text\":\"english\"},{\"language\":\"de\",\"text\":\"german\"}],\"titleTranslations\":[{\"language\":\"en\",\"text\":\"Hill View\"},{\"language\":\"de\",\"text\":\"Aussicht auf die Hügel\"}],\"workoutActivityType\":[{\"id\":1},{\"id\":2},{\"id\":3}],\"equipmentSubcategory\":"
                + eqSubsJson + "}";

        Response response = workoutClient.createWorkout(rawPayload, token);

        System.out.println(
                "API: Create LANDSCAPE Workout | Time: " + response.time() + "ms | Status: " + response.statusCode());
        System.out.println("Response Body: " + response.getBody().asString());

        assertTrue(validateResponse(response, "Create LANDSCAPE Workout", 200), "API call should return 200 OK");
        String msg = response.jsonPath().getString("message");
        assertTrue("Erfolgreich".equals(msg) || "Successful".equals(msg), "Success message should match");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");
        assertNotNull(response.jsonPath().get("data.id"), "Workout ID should be generated");
        assertEquals("LANDSCAPE", response.jsonPath().getString("data.type"), "Workout type should be LANDSCAPE");
    }

    @Test
    @Story("User cannot create a NORMAL workout via generic type")
    @Description("Verifies the Create Workout API fails when type is NORMAL.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("create_workout_negative")
    public void testCreateNormalWorkoutFails() {
        CreateWorkoutRequest request = buildCreateWorkoutRequest("NORMAL");

        Response response = workoutClient.createWorkout(request, token);

        System.out.println(
                "API: Create NORMAL Workout | Time: " + response.time() + "ms | Status: " + response.statusCode());
        System.out.println("Response Body: " + response.getBody().asString());

        assertNotEquals(200, response.statusCode(), "API call should NOT return 200 OK for NORMAL type");
    }

    @Test
    @Story("User cannot create a GYM workout via generic type")
    @Description("Verifies the Create Workout API fails when type is GYM.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("create_workout_negative")
    public void testCreateGymWorkoutFails() {
        CreateWorkoutRequest request = buildCreateWorkoutRequest("GYM");

        Response response = workoutClient.createWorkout(request, token);

        System.out.println(
                "API: Create GYM Workout | Time: " + response.time() + "ms | Status: " + response.statusCode());
        System.out.println("Response Body: " + response.getBody().asString());

        assertNotEquals(200, response.statusCode(), "API call should NOT return 200 OK for GYM type");
    }

    @Test
    @Story("User can search specific workout inside Guided Workout")
    @Description("Verifies the GET API to search specific workout inside Guided Workout")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("view_workout")
    public void testSearchGuidedWorkout() {
        String search = "((published==true) and (titles==*Dev* or trainerNames==*Dev*) and (type==LANDSCAPE) and (isGuided==true))";
        int page = 0;
        int size = 20;
        String sort = "id,desc";

        Response response = workoutClient.getViewWorkouts(search, page, size, sort, token);

        System.out.println("API: Search Specific Guided Workout | Time: " + response.time() + "ms | Status: "
                + response.statusCode());

        assertTrue(validateResponse(response, "Search Specific Guided Workout", 200), "API call should return 200 OK");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");
    }

    @Test
    @Story("User can GET all landscape workouts with guided true")
    @Description("Verifies the GET API for landscape workouts with guided true and asserts isGuided is true in response")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @Tag("view_workout")
    public void testGetAllGuidedWorkouts() {
        String search = "isGuided==true and type==LANDSCAPE";
        int page = 0;
        int size = 200;
        String sort = "id,desc";

        Response response = workoutClient.getViewWorkouts(search, page, size, sort, token);

        System.out.println("API: Get All Landscape Guided Workouts | Time: " + response.time() + "ms | Status: "
                + response.statusCode());

        assertTrue(validateResponse(response, "Get All Landscape Guided Workouts", 200),
                "API call should return 200 OK");
        assertEquals(200, response.jsonPath().getInt("status"), "Status in body should be 200");

        List<Boolean> isGuidedList = response.jsonPath().getList("data.content.isGuided", Boolean.class);
        if (isGuidedList != null && !isGuidedList.isEmpty()) {
            for (Boolean isGuided : isGuidedList) {
                assertTrue(isGuided, "Each workout in the response should have isGuided as true");
            }
        } else {
            System.out.println("No workouts found for the given criteria.");
        }
    }

}
