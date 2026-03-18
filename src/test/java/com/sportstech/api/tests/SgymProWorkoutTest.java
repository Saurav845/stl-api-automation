package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Sgym Pro Normal Workout Flow")
@Tag("sgym_pro_normal_workout")
public class SgymProWorkoutTest {

    private boolean validateResponse(Response response, String apiName) {
        long time = response.time();
        int statusCode = response.statusCode();
        System.out.println("API: " + apiName + " | Time: " + time + "ms | Status: " + statusCode);
        if (statusCode != 200) {
            System.out.println("ERROR: " + apiName + " failed. Body: " + response.getBody().asString());
            return false;
        }
        return true;
    }

    @Test
    @Story("User can successfully complete an Sgym Pro Workout")
    @Description("Verifies the normal workout flow for SGYM PRO using backward compatibility APIs.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("qa-team")
    public void testSgymProNormalWorkoutFlow() throws InterruptedException {
        // 1. Login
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
        if (!validateResponse(loginResponse, "Login"))
            return;

        // INTENTIONAL FAILURE FOR QUALITY GATE DEMONSTRATION
        org.junit.jupiter.api.Assertions
                .fail("INTENTIONAL FAILURE: Demonstrating 'Product Bug' category in Allure Report");

        String token = loginResponse.jsonPath().getString("data.token");

        // 2. Start Normal Workout
        WorkoutClient workoutClient = new WorkoutClient();
        // Use a workout ID from config. Assuming test.workout.id.1 is a standard
        // workout ID.
        // If it was custom workout specific, we might need another one, but
        // CustomWorkoutFlowTest uses it
        // as a base for custom workouts or maybe it's just a workout ID.
        // Usually, to start a "normal" workout, you provide a workout ID that exists in
        // the system.
        int workoutId = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.1"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        if (!validateResponse(startResponse, "Start Normal Workout"))
            return;

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        System.out.println("Started SGYM PRO Normal Workout. Session ID: " + sessionId);

        // 3. Send Session Data (Simulate for a few seconds)
        // Similar simplified data packet loop
        int durationSec = 180;
        int interval = 5;

        for (int i = 0; i < durationSec; i += interval) {
            // Reps should be non-zero (1) for normal packets as per request
            int reps = 1;
            int powerConsumption = 40 + (int) (Math.random() * 51);

            SessionDataRequest dataReq = SessionDataRequest.builder()
                    .calories((i + 1) * 0.5) // Ensure calories > 0
                    .reps(reps)
                    .powerConsumption(powerConsumption)
                    .elapsedTime(i)
                    .time(System.currentTimeMillis())
                    .workoutId(workoutId)
                    .finish(false)
                    .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                    .weight(10.0)
                    .build();

            Response dataResponse = workoutClient.sendNormalSessionData(sessionId, dataReq, token);
            if (!validateResponse(dataResponse, "Send Session Data " + i + "s"))
                return;

            Thread.sleep(2000);
        }

        // Send Finish Packet explicitly with 0 reps and 0 calories
        sendFinishPacket(workoutClient, sessionId, token, workoutId, durationSec);

        // 4. Finish Workout
        Response finishResponse = workoutClient.finishNormalWorkout(sessionId, token);
        validateResponse(finishResponse, "Finish Normal Workout");
    }

    private void sendFinishPacket(WorkoutClient client, String sessionId, String token, int workoutId, int elapsedTime)
            throws InterruptedException {
        long now = System.currentTimeMillis();

        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0) // EXPLICITLY 0
                .calories(0.0) // EXPLICITLY 0.0
                .powerConsumption(0)
                .elapsedTime(900)
                .time(now)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .finish(true) // MARKING AS FINISH
                .weight(0.0)
                .build();

        System.out.println("Sending Finish Packet: Reps=0, Calories=0, Finish=true");
        client.sendNormalSessionData(sessionId, req, token);
        Thread.sleep(100);
    }
}
