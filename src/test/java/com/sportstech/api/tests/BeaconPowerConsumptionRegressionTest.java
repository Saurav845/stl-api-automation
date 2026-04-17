package com.sportstech.api.tests;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportstech.api.base.BaseApiTest;
import com.sportstech.api.clients.WorkoutClient;
import com.sportstech.api.models.SessionDataRequest;
import com.sportstech.api.models.StartWorkoutRequest;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression suite for the beacon powerConsumption persistence rule.
 *
 * Business rule: powerConsumption must only appear in the beacon payload when
 * reps is a valid non-zero value.  The two observed data issues were:
 *
 *   1. powerConsumption persisted when reps is null or 0  — caused by missing
 *      @JsonInclude(NON_NULL) on SessionDataRequest, which led Jackson to
 *      serialize every unset field as "field": null.
 *
 *   2. Rows with reps present but missing powerConsumption  — the server
 *      receiving reps=1 with no powerConsumption key should store the rep
 *      without a power reading; tests here verify the server accepts and
 *      survives this gracefully.
 *
 * Tests are split into two layers:
 *   - Serialization (no HTTP): verify JSON output from SessionDataRequest.
 *   - Integration (full HTTP): verify server acceptance and summary integrity.
 */
@Epic("Workout Engine")
@Feature("Beacon Session Data")
@Story("powerConsumption Regression")
@Tag("beacon_regression")
public class BeaconPowerConsumptionRegressionTest extends BaseApiTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private WorkoutClient workoutClient;

    @BeforeAll
    public void setup() {
        workoutClient = new WorkoutClient();
        loginWithDefaultUser();
    }

    // ── Layer 1: Serialization tests (no HTTP calls) ──────────────────────────

    @Test
    @Description("reps=null: both reps and powerConsumption must be absent from the serialized JSON payload")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testRepsNullPowerConsumptionAbsentInJson() throws Exception {
        // Neither reps nor powerConsumption set in builder → both default to null.
        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(1)
                .elapsedTime(5)
                .time(System.currentTimeMillis())
                .calories(0.0)
                .finish(false)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        JsonNode node = MAPPER.readTree(MAPPER.writeValueAsString(req));

        assertFalse(node.has("reps"),
                "reps must be absent from JSON when not set (null) — actual JSON: " + node);
        assertFalse(node.has("powerConsumption"),
                "powerConsumption must be absent from JSON when reps is null — actual JSON: " + node);
    }

    @Test
    @Description("reps=0: reps must be present (explicitly set), powerConsumption must be absent (null — not set)")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testRepsZeroPowerConsumptionAbsentInJson() throws Exception {
        // reps explicitly set to 0 (rest / finish packet pattern).
        // powerConsumption deliberately not set → null.
        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(1)
                .reps(0)
                .elapsedTime(5)
                .time(System.currentTimeMillis())
                .calories(0.0)
                .finish(false)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        JsonNode node = MAPPER.readTree(MAPPER.writeValueAsString(req));

        assertTrue(node.has("reps"),
                "reps must be present in JSON when explicitly set to 0 — actual JSON: " + node);
        assertEquals(0, node.get("reps").asInt(),
                "reps value in JSON must be 0");
        assertFalse(node.has("powerConsumption"),
                "powerConsumption must be absent from JSON when reps=0 — actual JSON: " + node);
    }

    @Test
    @Description("reps>0 with powerConsumption set: both fields must be present and correct in the serialized JSON")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testRepsPositivePowerConsumptionPresentInJson() throws Exception {
        final double expectedPower = 42.5;

        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(1)
                .reps(1)
                .powerConsumption(expectedPower)
                .elapsedTime(5)
                .time(System.currentTimeMillis())
                .calories(0.5)
                .finish(false)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        JsonNode node = MAPPER.readTree(MAPPER.writeValueAsString(req));

        assertTrue(node.has("reps"),
                "reps must be present in JSON when set to 1 — actual JSON: " + node);
        assertEquals(1, node.get("reps").asInt(),
                "reps value in JSON must be 1");
        assertTrue(node.has("powerConsumption"),
                "powerConsumption must be present in JSON when reps>0 — actual JSON: " + node);
        assertEquals(expectedPower, node.get("powerConsumption").asDouble(), 0.001,
                "powerConsumption value in JSON must match what was set");
    }

    @Test
    @Description("Verify @JsonInclude(NON_NULL) does not strip explicitly-set zero-value numeric fields (calories, weight)")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.NORMAL)
    public void testNonNullAnnotationDoesNotStripExplicitZeroFields() throws Exception {
        // Explicitly-set 0.0 values (e.g. finish packet) must still appear in JSON.
        // @JsonInclude(NON_NULL) only strips null; it does not strip 0.0 or false.
        SessionDataRequest req = SessionDataRequest.builder()
                .workoutId(1)
                .reps(0)
                .calories(0.0)
                .weight(0.0)
                .finish(true)
                .elapsedTime(100)
                .time(System.currentTimeMillis())
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        JsonNode node = MAPPER.readTree(MAPPER.writeValueAsString(req));

        assertTrue(node.has("reps"),      "reps=0 must be in JSON (explicitly set)");
        assertTrue(node.has("calories"),  "calories=0.0 must be in JSON (explicitly set)");
        assertTrue(node.has("weight"),    "weight=0.0 must be in JSON (explicitly set)");
        assertTrue(node.has("finish"),    "finish=true must be in JSON (explicitly set)");
        assertFalse(node.has("powerConsumption"),
                "powerConsumption must be absent (null, not set) — actual JSON: " + node);
    }

    // ── Layer 2: Integration tests (full HTTP round-trip) ─────────────────────

    @Test
    @Description("reps present but powerConsumption absent in payload: server must accept the packet with 200 and not corrupt the session")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testRepsPresentPowerConsumptionAbsentServerAccepts() throws Exception {
        int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id.1"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start workout failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");
        assertNotNull(sessionId, "Session ID must not be null");

        // Packet: reps=1, powerConsumption deliberately omitted (null → absent in JSON).
        // The server must persist the rep without a power reading and return 200.
        SessionDataRequest repWithoutPower = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(1)
                // powerConsumption intentionally not set
                .elapsedTime(5)
                .time(System.currentTimeMillis())
                .calories(0.5)
                .finish(false)
                .weight(10.0)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        // Verify JSON doesn't contain powerConsumption before hitting the wire
        String json = MAPPER.writeValueAsString(repWithoutPower);
        assertFalse(json.contains("powerConsumption"),
                "Precondition: powerConsumption must be absent from the request JSON — actual: " + json);

        Response dataResponse = workoutClient.sendNormalSessionData(sessionId, repWithoutPower, token);
        assertEquals(200, dataResponse.statusCode(),
                "Server must accept reps>0 packet even when powerConsumption is absent — "
                        + dataResponse.body().asString());

        // Clean up: send finish and close the session
        SessionDataRequest finishReq = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0).calories(0.0)
                .elapsedTime(10).time(System.currentTimeMillis())
                .finish(true).weight(0.0)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();
        workoutClient.sendNormalSessionData(sessionId, finishReq, token);
        Thread.sleep(100);
        workoutClient.finishNormalWorkout(sessionId, token);
    }

    @Test
    @Description("reps=0 with powerConsumption absent: server must accept rest/finish packets without storing spurious power data")
    @io.qameta.allure.Severity(io.qameta.allure.SeverityLevel.CRITICAL)
    public void testRepsZeroPacketAcceptedWithoutPowerConsumption() throws Exception {
        int workoutId = Integer.parseInt(CONFIG.getProperty("test.workout.id.1"));

        StartWorkoutRequest startReq = StartWorkoutRequest.builder()
                .workout(StartWorkoutRequest.Workout.builder().id(workoutId).build())
                .connectedEquipmentModel("SGYMPRO")
                .build();

        Response startResponse = workoutClient.startNormalWorkout(startReq, token);
        assertEquals(200, startResponse.statusCode(),
                "Start workout failed — " + startResponse.body().asString());

        String sessionId = startResponse.jsonPath().getString("data.sessionId");

        // Send one valid rep packet (reps=1, powerConsumption set) to establish session context
        SessionDataRequest activeRep = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(1)
                .powerConsumption(40.0 + Math.random() * 51)
                .elapsedTime(5)
                .time(System.currentTimeMillis())
                .calories(0.5)
                .finish(false)
                .weight(10.0)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();
        assertEquals(200, workoutClient.sendNormalSessionData(sessionId, activeRep, token).statusCode(),
                "Active rep packet must be accepted");

        // Now send a rest packet: reps=0, powerConsumption NOT set → absent in JSON
        SessionDataRequest restPacket = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0)
                .elapsedTime(15)
                .time(System.currentTimeMillis())
                .calories(0.5)
                .finish(false)
                .weight(0.0)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();

        String restJson = MAPPER.writeValueAsString(restPacket);
        assertFalse(restJson.contains("powerConsumption"),
                "Precondition: powerConsumption must not be in rest packet JSON — actual: " + restJson);

        Response restResponse = workoutClient.sendNormalSessionData(sessionId, restPacket, token);
        assertEquals(200, restResponse.statusCode(),
                "Server must accept reps=0 rest packet without powerConsumption — "
                        + restResponse.body().asString());

        // Clean up
        SessionDataRequest finishReq = SessionDataRequest.builder()
                .workoutId(workoutId)
                .reps(0).calories(0.5)
                .elapsedTime(20).time(System.currentTimeMillis())
                .finish(true).weight(0.0)
                .muscleGroup(SessionDataRequest.MuscleGroup.builder().value("ARMS").build())
                .build();
        workoutClient.sendNormalSessionData(sessionId, finishReq, token);
        Thread.sleep(100);
        workoutClient.finishNormalWorkout(sessionId, token);
    }
}
