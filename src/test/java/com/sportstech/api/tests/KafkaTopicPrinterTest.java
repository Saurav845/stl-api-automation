package com.sportstech.api.tests;

import com.sportstech.api.utils.KafkaConsumerUtil;
import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Epic("Infrastructure Verification")
@Feature("Kafka Topic Inspection")
@Tag("kafka-inspection")
public class KafkaTopicPrinterTest {

    @Test
    @Story("Print Messages from Dev Topics")
    @Description("Iterates through a list of dev topics and prints the latest message from each.")
    public void printMessagesFromAllTopics() {
        KafkaConsumerUtil kafkaUtil = new KafkaConsumerUtil();
        String topicsFile = "src/test/resources/kafka_topics_dev.txt";

        try {
            System.out.println("Reading topics from: " + topicsFile);
            List<String> topics;
            try (Stream<String> stream = Files.lines(Paths.get(topicsFile))) {
                topics = stream.filter(line -> !line.trim().isEmpty())
                        .map(String::trim)
                        .collect(Collectors.toList());
            }

            System.out.println("Found " + topics.size() + " topics to query.");
            System.out.println("--------------------------------------------------");

            System.out.println("Subscribing to all " + topics.size() + " topics...");
            // Poll for 20 seconds total
            List<String> messages = kafkaUtil.getMessagesFromTopics(topics, 20);

            if (messages.isEmpty()) {
                System.out.println(">>> No messages received from any topic.");
            } else {
                System.out.println(">>> RECEIVED MESSAGES: " + messages.size());
                for (String msg : messages) {
                    System.out.println(msg);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            kafkaUtil.close();
        }
    }
}
