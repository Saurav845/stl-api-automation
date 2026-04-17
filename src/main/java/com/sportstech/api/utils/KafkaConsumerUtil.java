package com.sportstech.api.utils;

import com.sportstech.api.config.ConfigLoader;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.awaitility.Awaitility;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sportstech.api.models.Event;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class KafkaConsumerUtil implements AutoCloseable {

    private final KafkaConsumer<String, String> consumer;
    private final ObjectMapper objectMapper;

    public KafkaConsumerUtil() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                ConfigLoader.getInstance().getProperty("kafka.bootstrap.servers"));
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-automation-group-" + System.currentTimeMillis());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        // Unique group ID per instance → earliest offset acts as a full-topic snapshot;
        // suitable for functional tests where message volume is low.
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        // Optional SASL/SSL — omitted when keys are absent (e.g. local dev without MSK)
        String securityProtocol = ConfigLoader.getInstance().getProperty("kafka.security.protocol", "");
        if (!securityProtocol.isEmpty()) {
            props.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, securityProtocol);
        }

        String saslMechanism = ConfigLoader.getInstance().getProperty("kafka.sasl.mechanism", "");
        if (!saslMechanism.isEmpty()) {
            props.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
        }

        String saslJaasConfig = ConfigLoader.getInstance().getProperty("kafka.sasl.jaas.config", "");
        if (!saslJaasConfig.isEmpty()) {
            props.put(SaslConfigs.SASL_JAAS_CONFIG, saslJaasConfig);
        }

        this.consumer = new KafkaConsumer<>(props);
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * Polls the specified topic for a message.
     * Returns the first message found within the timeout.
     * 
     * @param topic          The topic to subscribe to
     * @param timeoutSeconds Max time to wait in seconds
     * @return The message value (JSON)
     */
    public String getLatestMessage(String topic, int timeoutSeconds) {
        consumer.subscribe(Collections.singletonList(topic));
        AtomicReference<String> foundMessage = new AtomicReference<>();

        try {
            Awaitility.await()
                    .atMost(timeoutSeconds, TimeUnit.SECONDS)
                    .pollInterval(500, TimeUnit.MILLISECONDS)
                    .until(() -> {
                        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                        if (records.isEmpty()) {
                            return false;
                        }
                        for (ConsumerRecord<String, String> record : records) {
                            foundMessage.set(record.value());
                            return true;
                        }
                        return false;
                    });
        } catch (Exception e) {
            throw new RuntimeException("No message found in topic " + topic + " within " + timeoutSeconds + " seconds",
                    e);
        } finally {
            consumer.close();
        }

        return foundMessage.get();
    }

    /**
     * Subscribes to multiple topics and returns a list of messages found within the
     * timeout.
     * 
     * @param topics         The list of topics to subscribe to
     * @param timeoutSeconds Max time to wait in seconds
     * @return A list of messages (JSON)
     */
    public java.util.List<String> getMessagesFromTopics(java.util.List<String> topics, int timeoutSeconds) {
        consumer.subscribe(topics);
        java.util.List<String> messages = new java.util.ArrayList<>();
        long endTime = System.currentTimeMillis() + (timeoutSeconds * 1000L);

        try {
            while (System.currentTimeMillis() < endTime) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
                if (!records.isEmpty()) {
                    for (ConsumerRecord<String, String> record : records) {
                        String msg = "Topic: " + record.topic() + " | Message: " + record.value();
                        messages.add(msg);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error polling topics: " + e.getMessage(), e);
        } finally {
            consumer.close();
        }
        return messages;
    }

    /**
     * Polls and returns the latest Event<T> from the topic.
     * 
     * @param topic          The topic to subscribe to
     * @param timeoutSeconds Max time to wait in seconds
     * @param valueType      The class of the data within the event
     * @return The Event object with deserialized data
     */
    public <T> Event<T> getLatestEvent(String topic, int timeoutSeconds, Class<T> valueType) {
        String jsonMessage = getLatestMessage(topic, timeoutSeconds);
        if (jsonMessage == null) {
            return null;
        }
        try {
            return objectMapper.readValue(jsonMessage,
                    objectMapper.getTypeFactory().constructParametricType(Event.class, valueType));
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to deserialize Kafka message to Event<" + valueType.getSimpleName() + ">", e);
        }
    }

    @Override
    public void close() {
        if (consumer != null) {
            consumer.close();
        }
    }
}
