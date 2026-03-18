package com.sportstech.api.tests;

import com.sportstech.api.clients.AuthClient;
import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.models.Event;
import com.sportstech.api.models.LoginRequest;
import com.sportstech.api.utils.KafkaConsumerUtil;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.notNullValue;

@Epic("Integration Tests")
@Feature("Login Flow with Kafka")
@Tag("integration")
@Tag("kafka")
public class LoginKafkaIntegrationTest {

    @Test
    @Story("Login triggers Kafka Event")
    @Description("Verify that a successful login triggers a message in the user-events topic.")
    public void testLoginGeneratesKafkaEvent() {
        // 1. Prepare Login Data
        String email = ConfigLoader.getInstance().getProperty("test.user.email");
        String password = ConfigLoader.getInstance().getProperty("test.user.password");

        LoginRequest loginReq = LoginRequest.builder()
                .email(email)
                .password(password)
                .signUpType("EMAIL")
                .authMethod("PASSWORD")
                .build();

        // 2. Initialize Kafka Consumer BEFORE action to ensure we catch the event
        // Note: Using a unique group ID in Util ensures we don't miss it if 'earliest'
        // is set,
        // but it's good practice to have the consumer ready.
        // However, our Util logic creates the consumer in the constructor.
        KafkaConsumerUtil kafkaUtil = new KafkaConsumerUtil();

        try {
            // 3. Perform Login
            System.out.println("Step 1: Performing Login...");
            AuthClient authClient = new AuthClient();
            Response response = authClient.login(loginReq);

            response.then()
                    .statusCode(200)
                    .body("data.token", notNullValue());

            System.out.println("Login Successful. Token received.");

            // 4. Poll Kafka for Event
            String topic = ConfigLoader.getInstance().getProperty("kafka.topic.name");
            if (topic == null)
                topic = "user-events";

            System.out.println("Step 2: Polling Kafka for event on topic: " + topic);

            // Wait up to 10 seconds for the async event to propagate
            // Wait up to 10 seconds for the async event to propagate
            Event<String> event = kafkaUtil.getLatestEvent(topic, 10, String.class);

            System.out.println("Received Kafka Event: " + event);

            Assertions.assertNotNull(event, "Kafka event should not be null");
            Assertions.assertNotNull(event.getToken(), "Event token should not be null");
            Assertions.assertNotNull(event.getUuid(), "Event UUID should not be null");
            // Since the event data might be just a string logging the message or specific
            // object
            // The user backend example showed Event<T>, we used String for T in this test
            // as a placeholder
            // In reality T might be a specific User object.
            // For now, let's just assert we got the event.

            // In a real scenario, deserialize 'message' to a POJO and assert fields.

        } catch (Exception e) {
            Assertions.fail("Integration Test Failed: " + e.getMessage());
        } finally {
            kafkaUtil.close();
        }
    }
}
