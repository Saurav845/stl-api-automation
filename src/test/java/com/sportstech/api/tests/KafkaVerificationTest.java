package com.sportstech.api.tests;

import com.sportstech.api.config.ConfigLoader;
import com.sportstech.api.utils.KafkaConsumerUtil;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Epic("Infrastructure Verification")
@Feature("Kafka Connectivity")
@Tag("kafka")
public class KafkaVerificationTest {

    @Test
    @Story("Consume Message")
    @Description("Verify that we can connect to Kafka and poll for messages.")
    public void testKafkaConsumer() {
        KafkaConsumerUtil kafkaUtil = new KafkaConsumerUtil();

        try {
            String topic = ConfigLoader.getInstance().getProperty("kafka.topic.name");
            if (topic == null)
                topic = "user-events";

            System.out.println("--------------------------------------------------");
            System.out.println("Starting Kafka Consumer Verification");
            System.out.println("Topic: " + topic);
            System.out
                    .println("Bootstrap Servers: " + ConfigLoader.getInstance().getProperty("kafka.bootstrap.servers"));
            System.out
                    .println("Security Protocol: " + ConfigLoader.getInstance().getProperty("kafka.security.protocol"));
            System.out.println("SASL Mechanism: " + ConfigLoader.getInstance().getProperty("kafka.sasl.mechanism"));
            System.out.println("--------------------------------------------------");

            // Poll for a message with a 10 second timeout
            // NOTE: This requires a producer to send a message to this topic within the
            // window,
            // or the message to already be there (since we use 'earliest' offset).
            String message = kafkaUtil.getLatestMessage(topic, 10);

            System.out.println("Received Message: " + message);

            Assertions.assertNotNull(message, "Expected to receive a message from Kafka, but got null/timeout.");

        } catch (Exception e) {
            System.err.println("Kafka Verification Failed: " + e.getMessage());
            e.printStackTrace();
            Assertions.fail("Kafka verification failed: " + e.getMessage());
        } finally {
            kafkaUtil.close();
        }
    }
}
