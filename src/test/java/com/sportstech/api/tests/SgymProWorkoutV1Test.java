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
@Story("Sgym Pro V1 Workout Flow")
@Tag("sgym_pro_v1_workout")
public class SgymProWorkoutV1Test {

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
    @Story("User can successfully complete an Sgym Pro V1 Workout")
    @Description("Verifies the SGYM PRO workout flow using V1 beacon endpoint with specific pull logic.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    @io.qameta.allure.Owner("qa-team")
    public void testSgymProV1WorkoutFlow() throws InterruptedException {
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
        String token = loginResponse.jsonPath().getString("data.token");

        // 2. Start Normal Workout
        WorkoutClient workoutClient = new WorkoutClient();
        int workoutId = Integer.parseInt(ConfigLoader.getInstance().getProperty("test.workout.id.1"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        if (!validateResponse(startResponse, "Start Normal Workout"))
            return;

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        System.out.println("Started SGYM PRO V1 Workout. Session ID: " + sessionId);

        // 3. Send Session Data (V1)
        int durationSec = 60; // Run for 60 seconds to cover 10s and 45s marks
        int interval = 5;
        double currentCalories = 0.0;

        for (int i = 0; i <= durationSec; i += interval) { // <= to include 60s
            int reps = 0;

            // Specific logic:
            // 1st pull at 10s -> reps = 1, calories += 0.75
            // 2nd pull at 45s -> reps = 1, calories += 0.75
            if (i == 10) {
                reps = 1;
                currentCalories += 0.75;
            } else if (i == 45) {
                reps = 1;
                currentCalories += 0.75;
            }

            int powerConsumption = 40 + (int) (Math.random() * 51);

            SessionDataRequest dataReq = SessionDataRequest.builder()
                    .calories(currentCalories)
                    .reps(reps)
                    .powerConsumption(powerConsumption)
                    .elapsedTime(i)
                    .time(System.currentTimeMillis())
                    .workoutId(workoutId)
                    .finish(false)
                    .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                    .weight(10.0)
                    .build();

            Response dataResponse = workoutClient.sendNormalSessionDataV1(sessionId, dataReq, token);
            if (!validateResponse(dataResponse, "Send V1 Session Data " + i + "s"))
                return;

            Thread.sleep(1000); // 1 sec delay to speed up passing 60s
        }

        // Send Finish Packet (V1)
        sendFinishPacketV1(workoutClient, sessionId, token, workoutId, durationSec);

        // 4. Finish Workout
        Response finishResponse = workoutClient.finishNormalWorkout(sessionId, token);
        validateResponse(finishResponse, "Finish Normal Workout");
    }

    private void sendFinishPacketV1(WorkoutClient client, String sessionId, String token, int workoutId,
            int elapsedTime)
            throws InterruptedException {
        long now = System.currentTimeMillis();

        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0)
                .calories(0.0)
                .powerConsumption(0)
                .elapsedTime(elapsedTime)
                .time(now)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .finish(true)
                .weight(0.0)
                .build();

        System.out.println("Sending Finish Packet V1: Reps=0, Calories=0, Finish=true");
        client.sendNormalSessionDataV1(sessionId, req, token);
        Thread.sleep(100);
    }
}
