package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.clients.SmoveClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.models.SmoveSessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import com.sportstech.api.utils.ApiPerformanceListener;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Runs the complete Smove Training flow for each of the 6 production users.
 *
 * <p>
 * Every API call is measured by {@link ApiPerformanceListener} (registered
 * in {@code BaseClient}) and attached to the Allure report individually.
 * At the end of each user's flow a P95 summary table is also attached.
 *
 * <p>
 * Run via:
 * 
 * <pre>
 *   mvn test -Dtest=TrendSuite -Denv=prod
 * </pre>
 */
@Epic("Production Trend")
@Feature("Multi-User API Performance")
@Tag("prod_trend")
public class ProdUserTrendTest {

    // ── Performance accumulator for the final summary table ──────────────────
    private final List<String> summaryRows = new ArrayList<>();

    // ── 6 prod user accounts ─────────────────────────────────────────────────
    private static final String[] PROD_USERS = {
            "protest1@gmail.com",
            "protest@gmail.com",
            "test100@gmail.com",
            "test108@gmail.com",
            "dptest@gmail.com",
            "dptest1@mail.com"
    };

    // ─────────────────────────────────────────────────────────────────────────

    @Test
    @Story("Prod Multi-User Trend Flow")
    @Description("Logs in as each of the 6 production users, executes the Smove Training " +
            "workout flow (login → active programme → start → beacon × 3 → finish → history → feedback) " +
            "and attaches per-API response time data to the Allure report.")
    public void testProdUserTrendFlow() {
        String password = ConfigLoader.getInstance().getProperty("prod.users.password");

        for (String email : PROD_USERS) {
            ApiPerformanceListener.clearLog(); // fresh latency log per user
            runFlowForUser(email, password);
            ApiPerformanceListener.attachSummary(); // P95 summary after each user
        }

        // Attach the combined summary table across all users
        attachCombinedSummary();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Per-user flow
    // ─────────────────────────────────────────────────────────────────────────

    @Step("Running Smove Training flow for user: {email}")
    private void runFlowForUser(String email, String password) {
        AuthClient authClient = new AuthClient();
        SmoveClient smoveClient = new SmoveClient();

        // 1. Login ────────────────────────────────────────────────────────────
        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        long t0 = System.currentTimeMillis();
        Response loginResp = Allure.step("POST Login", () -> authClient.login(loginReq, "STLIOS"));
        long loginMs = System.currentTimeMillis() - t0;

        if (loginResp.statusCode() != 200) {
            summaryRows.add(rowFor(email, "Login", loginResp.statusCode(), loginMs, "FAILED – skipping"));
            System.out.println("[SKIP] Login failed for " + email + ": " + loginResp.statusCode());
            return;
        }
        String token = loginResp.jsonPath().getString("data.token");
        summaryRows.add(rowFor(email, "Login", loginResp.statusCode(), loginMs, "OK"));

        // 2. Get Active Programme ─────────────────────────────────────────────
        t0 = System.currentTimeMillis();
        Response activeProgResp = Allure.step("GET Active Programme",
                () -> smoveClient.getActiveCustomerProgrammeTraining(token));
        long progMs = System.currentTimeMillis() - t0;
        summaryRows.add(rowFor(email, "GetActiveProgramme", activeProgResp.statusCode(), progMs,
                activeProgResp.statusCode() == 200 ? "OK" : "WARN"));

        if (activeProgResp.statusCode() != 200) {
            System.out.println("[SKIP] GetActiveProgramme failed for " + email);
            return;
        }

        // 3. Resolve ACTIVE workout slot ───────────────────────────────────────
        Integer programmeId = activeProgResp.jsonPath().getInt("data.id");
        Integer workoutId = null;
        Integer moveConfigId = null;

        List<Map<String, Object>> weeks = activeProgResp.jsonPath().getList("data.schedule");
        outer: for (Map<String, Object> week : weeks) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> days = (List<Map<String, Object>>) week.get("days");
            for (Map<String, Object> day : days) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> slots = (List<Map<String, Object>>) day.get("timeSlots");
                if (slots == null)
                    continue;
                for (Map<String, Object> slot : slots) {
                    if ("ACTIVE".equals(slot.get("status")) && "WORKOUT".equals(slot.get("activityType"))) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> wk = (Map<String, Object>) slot.get("workout");
                        @SuppressWarnings("unchecked")
                        Map<String, Object> cfg = (Map<String, Object>) slot.get("moveWorkoutConfig");
                        if (wk != null && cfg != null) {
                            workoutId = (Integer) wk.get("id");
                            moveConfigId = (Integer) cfg.get("id");
                            break outer;
                        }
                    }
                }
            }
        }

        if (workoutId == null || moveConfigId == null) {
            summaryRows.add(rowFor(email, "FindActiveSlot", 0, 0, "NO ACTIVE SLOT – skipping"));
            System.out.println("[SKIP] No ACTIVE workout slot for " + email);
            return;
        }

        // 4. Start Workout ─────────────────────────────────────────────────────
        final int wId = workoutId;
        final int cId = moveConfigId;
        final int pId = programmeId;

        long startTime = System.currentTimeMillis();
        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(wId).build())
                .userTrainingProgrammeDataId(pId)
                .moveWorkoutConfig(StartWorkoutRequest.MoveWorkoutConfig.builder().id(cId).build())
                .connectedEquipmentModel("FS-7F8A77")
                .build();

        t0 = System.currentTimeMillis();
        Response startResp = Allure.step("POST Start Workout", () -> smoveClient.startWorkout(startReq, token));
        long startMs = System.currentTimeMillis() - t0;
        summaryRows.add(rowFor(email, "StartWorkout", startResp.statusCode(), startMs,
                startResp.statusCode() == 200 ? "OK" : "FAILED"));

        if (startResp.statusCode() != 200) {
            System.out.println("[SKIP] StartWorkout failed for " + email + ": " + startResp.statusCode());
            return;
        }
        String sessionId = startResp.jsonPath().getString("data.sessionId");
        assertNotNull(sessionId, "Session ID is null for user " + email);

        // 5. Send 3 Beacon Packets (lightweight – just enough to generate perf data) ──
        double cumulativeDistance = 0.0;
        double cumulativeCalories = 0.0;
        int cumulativeSteps = 0;

        int[] intervals = { 0, 5, 10 }; // 3 x 5-second packets

        for (int i : intervals) {
            int minute = i / 60;
            double currentSpeed = Math.min(24.0, 3.1 + (minute * 4.2));
            int currentIncline = Math.min(15, 1 + minute);
            double speedMps = currentSpeed / 3.6;
            cumulativeDistance += speedMps * 5;
            cumulativeSteps += (int) (currentSpeed * 0.5 * 5);
            cumulativeCalories += currentSpeed * 0.02 * 5;

            final double dist = cumulativeDistance;
            final double cal = cumulativeCalories;
            final int steps = cumulativeSteps;
            final int elapsed = i;
            final double speed = currentSpeed;
            final int incline = currentIncline;

            SmoveSessionDataRequest.MoveHistoryData data = SmoveSessionDataRequest.MoveHistoryData.builder()
                    .elapsedTime(elapsed)
                    .distance(dist)
                    .calories(cal)
                    .time(startTime + (elapsed * 1000L))
                    .speed(speed)
                    .bpm(80 + (elapsed / 10.0))
                    .steps(steps)
                    .incline(incline)
                    .finish(false)
                    .build();

            SmoveSessionDataRequest sessionReq = SmoveSessionDataRequest.builder()
                    .activity("WALKING")
                    .hrmConnected(false)
                    .moveHistoryData(List.of(data))
                    .build();

            long bt0 = System.currentTimeMillis();
            Response beaconResp = Allure.step("POST Beacon t=" + elapsed + "s",
                    () -> smoveClient.sendSessionData(sessionId, sessionReq, token));
            long beaconMs = System.currentTimeMillis() - bt0;
            summaryRows.add(rowFor(email, "BeaconData t=" + elapsed + "s", beaconResp.statusCode(),
                    beaconMs, beaconResp.statusCode() == 200 ? "OK" : "WARN"));

            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
            }
        }

        // 6. Finish Workout ────────────────────────────────────────────────────
        t0 = System.currentTimeMillis();
        Response finishResp = Allure.step("POST Finish Workout",
                () -> smoveClient.finishWorkout(sessionId, token));
        long finishMs = System.currentTimeMillis() - t0;
        summaryRows.add(rowFor(email, "FinishWorkout", finishResp.statusCode(), finishMs,
                finishResp.statusCode() == 200 ? "OK" : "FAILED"));

        if (finishResp.statusCode() != 200) {
            System.out.println("[WARN] FinishWorkout returned " + finishResp.statusCode() + " for " + email);
            return;
        }
        String workoutHistoryId = finishResp.jsonPath().getString("data.id");

        // 7. Get Workout History ───────────────────────────────────────────────
        if (workoutHistoryId != null) {
            t0 = System.currentTimeMillis();
            Response historyResp = Allure.step("GET Workout History",
                    () -> smoveClient.getWorkoutHistory(workoutHistoryId, token));
            long histMs = System.currentTimeMillis() - t0;
            summaryRows.add(rowFor(email, "GetWorkoutHistory", historyResp.statusCode(), histMs,
                    historyResp.statusCode() == 200 ? "OK" : "WARN"));

            // 8. Send Completion Feedback ──────────────────────────────────────
            t0 = System.currentTimeMillis();
            Response feedbackResp = Allure.step("PATCH Completion Feedback",
                    () -> smoveClient.sendCompletionFeedback(workoutHistoryId, "TOO_EASY", token));
            long fbMs = System.currentTimeMillis() - t0;
            summaryRows.add(rowFor(email, "CompletionFeedback", feedbackResp.statusCode(), fbMs,
                    feedbackResp.statusCode() == 200 ? "OK" : "WARN"));
        }

        System.out.println("[DONE] Flow completed for " + email);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    private String rowFor(String user, String api, int status, long ms, String note) {
        return String.format("%-30s  %-26s  %-6d  %-6d ms  %s", user, api, status, ms, note);
    }

    @Attachment(value = "Combined Prod User Performance Summary", type = "text/plain")
    private String attachCombinedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-30s  %-26s  %-6s  %-9s  %s%n",
                "User", "API", "Status", "Latency", "Result"));
        sb.append("=".repeat(90)).append("\n");
        for (String row : summaryRows) {
            sb.append(row).append("\n");
        }
        return sb.toString();
    }
}
