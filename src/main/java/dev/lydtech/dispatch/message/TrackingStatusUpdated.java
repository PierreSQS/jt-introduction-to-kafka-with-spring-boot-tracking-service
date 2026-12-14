package dev.lydtech.dispatch.message;

import dev.lydtech.tracking.service.TrackingStatus;
import lombok.Builder;

import java.util.UUID;

/**
 * Modified by Pierrot on 14-12-2026
 */
@Builder
public record TrackingStatusUpdated(UUID orderId, TrackingStatus status) {
}
