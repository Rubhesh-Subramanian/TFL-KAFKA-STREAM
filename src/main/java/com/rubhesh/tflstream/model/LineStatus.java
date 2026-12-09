package com.rubhesh.tflstream.model;

import java.time.Instant;

/**
 * One observation of a line's status.
 * TfL severity: 10 = Good Service; lower numbers are worse (e.g. 6 = Severe Delays, 20 = Service Closed).
 */
public record LineStatus(
        String lineId,
        String lineName,
        int severity,
        String description,
        String reason,
        Instant observedAt) {

    public static final int GOOD_SERVICE = 10;

    public boolean isGoodService() {
        return severity == GOOD_SERVICE;
    }
}
