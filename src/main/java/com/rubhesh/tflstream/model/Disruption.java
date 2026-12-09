package com.rubhesh.tflstream.model;

import java.time.Instant;

/** Emitted when a line's status changes in a way passengers care about. */
public record Disruption(
        String lineId,
        String lineName,
        Type type,
        String fromStatus,
        String toStatus,
        String reason,
        Instant detectedAt) {

    public enum Type { STARTED, CHANGED, RESOLVED }
}
