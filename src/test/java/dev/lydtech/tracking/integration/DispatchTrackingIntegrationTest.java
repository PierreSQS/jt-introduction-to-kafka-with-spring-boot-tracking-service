package dev.lydtech.tracking.integration;

import dev.lydtech.dispatch.message.DispatchPreparing;
import dev.lydtech.dispatch.message.TrackingStatusUpdated;
import dev.lydtech.tracking.util.TestEventData;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Modified by Pierrot on 22-12-2026
 */
@Slf4j
@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ActiveProfiles("test")
@EmbeddedKafka(controlledShutdown = true)
class DispatchTrackingIntegrationTest {

    private static final String DISPATCH_TRACKING_TOPIC = "dispatch.tracking";
    private static final String TRACKING_STATUS_TOPIC = "tracking.status";

    // Autowires KafkaTestListener to listen for TrackingStatusUpdated events on the tracking.status topic.
    @Autowired
    KafkaTestListener testListener;

    // Autowires EmbeddedKafkaBroker: the Kafka broker started by @EmbeddedKafka for this test.
    // Used in setUp() to know how many partitions each topic has.
    @Autowired
    EmbeddedKafkaBroker embeddedKafkaBroker;

    // Autowires KafkaListenerEndpointRegistry: the list of every listener container of the application.
    // Used in setUp() to wait until each listener has its partitions before the test sends a message.
    @Autowired
    KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    // Autowires the KafkaTemplate to send messages to Kafka dispatch topic during the test.
    @Autowired
    KafkaTemplate<String, Object> kafkaTemplate;

    @BeforeEach
    void setUp() {
        testListener.trackingStatusCounter.set(0);

        // wait until every listener has its partitions, otherwise the first messages can be missed
        kafkaListenerEndpointRegistry.getListenerContainers().forEach(container ->
                ContainerTestUtils.waitForAssignment(container, embeddedKafkaBroker.getPartitionsPerTopic()));
    }

    @Test
    void testDispatchTrackingFlow() throws Exception {
        DispatchPreparing dispatchPreparing = TestEventData.buildDispatchPreparingEvent(UUID.randomUUID());

        send(DISPATCH_TRACKING_TOPIC, dispatchPreparing);

        // Wait for the TrackingStatusUpdated event to be received by the KafkaTestListener
        await().atMost(3, TimeUnit.SECONDS).pollDelay(100, TimeUnit.MILLISECONDS)
                .untilAsserted(() -> assertThat(testListener.trackingStatusCounter.get()).isEqualTo(1));
    }

    // creates a bean for the KafkaTestListener to be used in the test context.
    // This listener will listen for TrackingStatusUpdated events on the tracking.status topic
    // and count the number of messages received.
    @TestConfiguration
    static class TestConfig {
        @Bean
        KafkaTestListener kafkaTestListener() {
            return new KafkaTestListener();
        }
    }

    // Defines a Kafka listener that listens to the tracking status topic and counts the number of messages received.
    // This is useful for verifying that the tracking service is correctly publishing tracking status updates
    // in response to dispatch events.
    public static class KafkaTestListener {

        AtomicInteger trackingStatusCounter = new AtomicInteger();

        @KafkaListener(groupId = "KafkaIntegrationTest", topics = TRACKING_STATUS_TOPIC)
        void onReceiveTrackingStatus(TrackingStatusUpdated trackingStatusUpdated) {
            log.info("Received TrackingStatusUpdated event: {}", trackingStatusUpdated);
            trackingStatusCounter.incrementAndGet();
        }
    }

    // send synchronously: .get() waits until the broker has the message
    private void send(String topic, Object message) throws Exception {
        kafkaTemplate.send(MessageBuilder
                .withPayload(message)
                .setHeader(KafkaHeaders.TOPIC, topic)
                .build()).get();
    }

}
