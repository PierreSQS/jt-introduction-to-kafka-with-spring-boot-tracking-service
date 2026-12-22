package dev.lydtech.tracking.integration;

import dev.lydtech.dispatch.message.TrackingStatusUpdated;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.concurrent.atomic.AtomicInteger;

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

}
