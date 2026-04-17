package com.sportstech.api.tests;

import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import com.sportstech.api.tests.support.SgymSummaryAssertions;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Workout Engine")
@Feature("Pro Workouts")
@Story("Sgym Pro Normal Workout Flow")
@Tag("sgym_pro_normal_workout")
public class SgymProWorkoutTest extends BaseApiTest {

    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    @Test
    @Story("User can successfully complete an Sgym Pro Workout")
    @Description("Verifies the normal workout flow for SGYM PRO using backward compatibility APIs.")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    @io.qameta.allure.Owner("Saurav Pattnaik")
    public void testSgymProNormalWorkoutFlow() throws InterruptedException {
        int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id.1"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start Normal Workout failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        int historyId = startResponse.jsonPath().getInt("data.id");
        assertNotNull(sessionId, "Session ID must not be null");
        assertNotEquals(0, historyId, "History ID must not be zero");

        int durationSec = 180;
        int interval = 5;

        for (int i = 0; i < durationSec; i += interval) {
            double powerConsumption = 40.0 + Math.random() * 51;

            SessionDataRequest dataReq = SessionDataRequest.builder()
                    .calories((i + 1) * 0.5)
                    .reps(1)
                    .powerConsumption(powerConsumption)
                    .elapsedTime(i)
                    .time(System.currentTimeMillis())
                    .workoutId(workoutId)
                    .finish(false)
                    .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                    .weight(10.0)
                    .build();

            Response dataResponse = workoutClient.sendNormalSessionData(sessionId, dataReq, token);
            assertEquals(200, dataResponse.statusCode(),
                    "Send Session Data failed at " + i + "s — " + dataResponse.body().asString());

            Thread.sleep(2000);
        }

        sendFinishPacket(sessionId, workoutId, durationSec);

        Response finishResponse = workoutClient.finishNormalWorkout(sessionId, token);
        assertEquals(200, finishResponse.statusCode(),
                "Finish Normal Workout failed — " + finishResponse.body().asString());

        Response summaryResponse = workoutClient.getSgymWorkoutSummary(historyId, token);
        SgymSummaryAssertions.assertPowerPercentagePresentAndValid(summaryResponse);
    }

    private void sendFinishPacket(String sessionId, int workoutId, int elapsedTime) throws InterruptedException {
        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0)
                .calories(0.0)
                .elapsedTime(900)
                .time(System.currentTimeMillis())
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .finish(true)
                .weight(0.0)
                .build();

        workoutClient.sendNormalSessionData(sessionId, req, token);
        Thread.sleep(100);
    }
}
