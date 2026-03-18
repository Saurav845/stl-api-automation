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

public class KafkaConsumerUtil {

    private final KafkaConsumer<String, String> consumer;
    private final ObjectMapper objectMapper;

    public KafkaConsumerUtil() {
        Properties props = new Properties();
        String bootstrapServers = ConfigLoader.getInstance().getProperty("kafka.bootstrap.servers");
        if (bootstrapServers == null) {
            bootstrapServers = "localhost:9092";
        }

        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-automation-group-" + System.currentTimeMillis());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        // Use earliest to ensure we catch the message if it was published before we
        // started polling but after test start
        // Since we use a unique Group ID each time, this acts like a temporary
        // subscription to all existing data
        // In a high volume topic this might be bad, but for functional testing it's
        // usually fine or we filter.
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        // Security/SASL Configs
        String securityProtocol = ConfigLoader.getInstance().getProperty("kafka.security.protocol");
        if (securityProtocol != null && !securityProtocol.isEmpty()) {
            props.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, securityProtocol);
        }

        String saslMechanism = ConfigLoader.getInstance().getProperty("kafka.sasl.mechanism");
        if (saslMechanism != null && !saslMechanism.isEmpty()) {
            props.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
        }

        String saslJaasConfig = ConfigLoader.getInstance().getProperty("kafka.sasl.jaas.config");
        if (saslJaasConfig != null && !saslJaasConfig.isEmpty()) {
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
                        // Poll with a short timeout to not block strictly
                        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                        if (records.isEmpty()) {
                            return false;
                        }
                        // Just return the first one found for now.
                        // In real usage, we might want to filter by content/ID.
                        for (ConsumerRecord<String, String> record : records) {
                            foundMessage.set(record.value());
                            return true;
                        }
                        return false;
                    });
        } catch (Exception e) {
            throw new RuntimeException("No message found in topic " + topic + " within " + timeoutSeconds + " seconds",
                    e);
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

    public void close() {
        if (consumer != null) {
            consumer.close();
        }
    }
}
