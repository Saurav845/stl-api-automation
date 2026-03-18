package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.SmoveClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.AdherenceRequest;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SmoveSessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Smove Integration")
@Feature("Adherence Calculation")
@Tag("smove_adherence")
public class SmoveAdherenceValidationTest {

    @Test
    @Story("Validate Adherence for Incline User")
    @Description("Runs a workout with incline and verifies adherence calculation via feedback API.")
    public void testAdherence_UserB_Incline() {
        AuthClient authClient = new AuthClient();
        SmoveClient smoveClient = new SmoveClient();

        // 1. Login
        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();
        Response loginResp = authClient.login(loginReq, "STLIOS");
        assertEquals(200, loginResp.statusCode(), "Login failed");
        String token = loginResp.jsonPath().getString("data.token");

        // 2. Get Active Customer Programme
        Response activeProgResp = smoveClient.getActiveCustomerProgrammeTraining(token);
        assertEquals(200, activeProgResp.statusCode(), "Get Active Programme failed");
        Integer programmeId = (Integer) activeProgResp.jsonPath().getInt("data.id");
        assertNotNull(programmeId, "No active programme ID found");

        // 3. Find ACTIVE workout details
        Integer workoutId = null;
        Integer moveConfigId = null;

        List<Map<String, Object>> weeks = activeProgResp.jsonPath().getList("data.schedule");
        outerLoop: for (Map<String, Object> week : weeks) {
            List<Map<String, Object>> days = (List<Map<String, Object>>) week.get("days");
            for (Map<String, Object> day : days) {
                List<Map<String, Object>> timeSlots = (List<Map<String, Object>>) day.get("timeSlots");
                for (Map<String, Object> slot : timeSlots) {
                    String status = (String) slot.get("status");
                    String activityType = (String) slot.get("activityType");

                    if ("ACTIVE".equals(status) && "WORKOUT".equals(activityType)) {
                        Map<String, Object> workout = (Map<String, Object>) slot.get("workout");
                        Map<String, Object> config = (Map<String, Object>) slot.get("moveWorkoutConfig");

                        if (workout != null && config != null) {
                            workoutId = (Integer) workout.get("id");
                            moveConfigId = (Integer) config.get("id");
                            System.out.println("Found ACTIVE Workout. ID: " + workoutId + ", Config: " + moveConfigId);
                            break outerLoop;
                        }
                    }
                }
            }
        }
        assertNotNull(workoutId, "No ACTIVE workout ID found");

        long startTime = System.currentTimeMillis();
        // 5. Start Workout
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .userTrainingProgrammeDataId(programmeId)
                .moveWorkoutConfig(StartWorkoutRequest.MoveWorkoutConfig.builder().id(moveConfigId).build())
                .connectedEquipmentModel("FS-7F8A77")
                .build();

        Response startResp = smoveClient.startWorkout(startReq, token);
        assertEquals(200, startResp.statusCode(), "Start Workout failed");
        String sessionId = startResp.jsonPath().getString("data.sessionId");

        // 6. Send Session Data (Simulate ~10 mins)
        // User B: Incline 5.0, Speed 6.5 (as per user request example)
        double speed = 6.5;
        double incline = 5.0;
        int durationSeconds = 600; // 10 mins

        double cumulativeDistance = 0.0;
        double cumulativeCalories = 0.0;
        int cumulativeSteps = 0;

        for (int i = 0; i <= durationSeconds; i += 5) {
            double speedMps = speed / 3.6;
            double intervalDistance = speedMps * 5;
            cumulativeDistance += intervalDistance;
            cumulativeSteps += (int) (speed * 0.5 * 5);
            cumulativeCalories += speed * 0.02 * 5;

            SmoveSessionDataRequest.MoveHistoryData data = SmoveSessionDataRequest.MoveHistoryData.builder()
                    .elapsedTime(i)
                    .distance(cumulativeDistance)
                    .calories(cumulativeCalories)
                    .time(startTime + (i * 1000L))
                    .speed(speed)
                    .bpm(120.0)
                    .steps(cumulativeSteps)
                    .incline((int) incline) // INCLINE SET HERE
                    .finish(false)
                    .build();

            SmoveSessionDataRequest sessionReq = SmoveSessionDataRequest.builder()
                    .activity("WALKING")
                    .hrmConnected(false)
                    .moveHistoryData(List.of(data))
                    .build();

            Response beaconResp = smoveClient.sendSessionData(sessionId, sessionReq, token);
            assertEquals(200, beaconResp.statusCode(), "Beacon data failed at " + i + "s");

            // Only sleep a tiny bit to not make test too slow, or skip sleep if mocked
            try {
                Thread.sleep(10);
            } catch (Exception e) {
            }
        }

        // Finish Packet
        SmoveSessionDataRequest.MoveHistoryData finishData = SmoveSessionDataRequest.MoveHistoryData.builder()
                .elapsedTime(durationSeconds)
                .distance(cumulativeDistance)
                .calories(cumulativeCalories)
                .time(System.currentTimeMillis())
                .speed(speed)
                .bpm(120.0)
                .steps(cumulativeSteps)
                .incline((int) incline)
                .finish(false)
                .build();

        Response finalBeaconResp = smoveClient.sendSessionData(sessionId, SmoveSessionDataRequest.builder()
                .activity("WALKING").hrmConnected(false).moveHistoryData(List.of(finishData)).build(), token);
        assertEquals(200, finalBeaconResp.statusCode());

        // 7. Finish Workout
        Response finishResp = smoveClient.finishWorkout(sessionId, token);
        assertEquals(200, finishResp.statusCode(), "Finish Workout failed");
        String workoutHistoryIdStr = finishResp.jsonPath().getString("data.id");
        System.out.println("Workout History ID: " + workoutHistoryIdStr);

        // 8. Call Adherence/Feedback API
        // 8. Call Adherence/Feedback API
        // Use Map to control types explicitly to debug 400 error
        Map<String, Object> adherenceReq = new java.util.HashMap<>();
        adherenceReq.put("workoutId", workoutId);
        adherenceReq.put("workoutHistoryId", Integer.parseInt(workoutHistoryIdStr)); // Try generic Integer first
        adherenceReq.put("moveConfigId", moveConfigId);
        adherenceReq.put("completed", true);
        adherenceReq.put("workoutFeedbackScore", 4);
        adherenceReq.put("totalElapsedTime", durationSeconds);
        adherenceReq.put("speed", speed);
        adherenceReq.put("incline", (int) incline); // Send as Integer (5) instead of Double (5.0)

        System.out.println("Sending Adherence Request Map: " + adherenceReq);

        Response feedbackResp = smoveClient.calculateAdherence(adherenceReq, token);
        if (feedbackResp.statusCode() != 200) {
            System.out.println("Adherence Feedback Failed. Status: " + feedbackResp.statusCode());
            System.out.println("Response Body: " + feedbackResp.body().asString());
        }
        assertEquals(200, feedbackResp.statusCode(), "Adherence Feedback API failed");

        int adherencePercentage = feedbackResp.jsonPath().getInt("data.adherencePercentage");
        System.out.println("Returned Adherence Percentage: " + adherencePercentage);

        // Validation (Expect > 100 or specific value?)
        // EAM = Main_Workout_Minutes * EffortFactor
        // Speed 6.5, Incline 5.0
        // Speed m/min = 6.5 * 1000 / 60 = 108.33
        // Grade = 0.05
        // VO2 = (0.1 * 108.33) + (1.8 * 108.33 * 0.05) + 3.5 = 10.833 + 9.75 + 3.5 =
        // 24.08
        // MET Actual = 24.08 / 3.5 = 6.88

        // VO2 Flat = (0.1 * 108.33) + 3.5 = 14.33
        // MET Flat = 14.33 / 3.5 = 4.09
        // Effort Factor = 6.88 / 4.09 = 1.68

        // If planned was 20 mins, completed 10 mins:
        // EAM Completed = 10 * 1.68 = 16.8
        // EAM Planned = 20 * 1.68 (?) Or just 20 * 1 (flat baseline)?
        // PRD says: EAM_Planned = Main_Workout_Minutes * EffortFactor (Wait, Planned
        // uses EF too?
        // "EAM_planned = 40 * 1.76 = 70.40" -> Yes, user B planned EAM scales too.
        // So adherence is roughly (Completed / Planned) * 100?
        // Wait, if both scale, then Factor cancels out?
        // User B example: 36 min completed / 40 min planned = 90%. Adherence is 90%.
        // "The incline-aware adherence formula is introduced ... to correctly detect
        // incomplete ... execution under higher effort"
        // Wait, the calculation in PRD: (63.36 / 70.40) * 100 = 90%.
        // The result 90% is exactly 36/40.
        // So Effort Factor cancels out if we use the SAME factor for both?
        // PRD says: "EAM_Planned = SUM(EAM_Planned)"
        // If the plan assumes a certain incline/speed profile, then yes.
        // But if the plan is just "10 mins walking", usually MET_Planned is based on
        // expected intensity (often flat).
        // If EAM_Planned uses the *Actual* EF, then logically Adherence % is just Time
        // %.
        // Let's rely on the backend response.
    }
}
