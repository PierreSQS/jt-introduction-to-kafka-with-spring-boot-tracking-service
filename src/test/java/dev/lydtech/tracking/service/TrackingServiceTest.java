package dev.lydtech.tracking.service;

import dev.lydtech.dispatch.message.DispatchPreparing;
import dev.lydtech.dispatch.message.TrackingStatusUpdated;
import dev.lydtech.tracking.util.TestEventData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Modified by Pierrot on 14-12-2026
 */
class TrackingServiceTest {

    private KafkaTemplate<String, Object> kafkaProducerMock;
    private TrackingService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setup() {
        kafkaProducerMock = mock(KafkaTemplate.class);
        service = new TrackingService(kafkaProducerMock);
    }

    @Test
    void process_Success() throws Exception {
        given(kafkaProducerMock.send(anyString(), any(TrackingStatusUpdated.class)))
                .willReturn(mock(CompletableFuture.class));

        DispatchPreparing testEvent = TestEventData.buildDispatchPreparingEvent(UUID.randomUUID());
        service.process(testEvent);

        verify(kafkaProducerMock, times(1))
                .send(eq(TrackingService.TRACKING_STATUS_TOPIC), any(TrackingStatusUpdated.class));
    }

    @Test
    void process_DispatchPreparingProducerThrowsException() {
        given(kafkaProducerMock.send(eq(TrackingService.TRACKING_STATUS_TOPIC), any(TrackingStatusUpdated.class)))
                .willThrow(new RuntimeException("dispatch preparing producer failure"));

        DispatchPreparing testEvent = TestEventData.buildDispatchPreparingEvent(UUID.randomUUID());

        assertThatThrownBy(() -> service.process(testEvent))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("dispatch preparing producer failure");

        verify(kafkaProducerMock, times(1))
                .send(eq(TrackingService.TRACKING_STATUS_TOPIC), any(TrackingStatusUpdated.class));
    }
}
