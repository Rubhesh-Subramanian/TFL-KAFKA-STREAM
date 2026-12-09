package com.rubhesh.tflstream.processing;

import com.rubhesh.tflstream.model.Disruption;
import com.rubhesh.tflstream.model.LineStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DisruptionDetectorTest {

    private final DisruptionDetector detector = new DisruptionDetector();

    private static LineStatus status(int severity, String description) {
        return new LineStatus("central", "Central", severity, description, null, Instant.now());
    }

    @Test
    void firstGoodObservationOnlySetsBaseline() {
        assertThat(detector.onStatus(status(10, "Good Service"))).isEmpty();
    }

    @Test
    void firstObservationAlreadyDisruptedIsReported() {
        assertThat(detector.onStatus(status(6, "Severe Delays")))
                .hasValueSatisfying(d -> assertThat(d.type()).isEqualTo(Disruption.Type.STARTED));
    }

    @Test
    void repeatedSameStatusIsIgnored() {
        detector.onStatus(status(10, "Good Service"));
        assertThat(detector.onStatus(status(10, "Good Service"))).isEmpty();
    }

    @Test
    void reportsStartChangeAndResolution() {
        detector.onStatus(status(10, "Good Service"));

        Disruption started = detector.onStatus(status(9, "Minor Delays")).orElseThrow();
        assertThat(started.type()).isEqualTo(Disruption.Type.STARTED);
        assertThat(started.fromStatus()).isEqualTo("Good Service");

        Disruption changed = detector.onStatus(status(6, "Severe Delays")).orElseThrow();
        assertThat(changed.type()).isEqualTo(Disruption.Type.CHANGED);
        assertThat(changed.fromStatus()).isEqualTo("Minor Delays");

        Disruption resolved = detector.onStatus(status(10, "Good Service")).orElseThrow();
        assertThat(resolved.type()).isEqualTo(Disruption.Type.RESOLVED);
    }

    @Test
    void tracksLinesIndependently() {
        detector.onStatus(status(10, "Good Service"));
        detector.onStatus(new LineStatus("victoria", "Victoria", 10, "Good Service", null, Instant.now()));
        assertThat(detector.currentStatuses()).containsOnlyKeys("central", "victoria");
    }
}
