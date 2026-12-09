package com.rubhesh.tflstream.processing;

import com.rubhesh.tflstream.model.Disruption;
import com.rubhesh.tflstream.model.LineStatus;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a stream of status snapshots into change events. Pure logic, no Kafka, so it is easy to test.
 * The first observation of a line only sets its baseline, unless it is already disrupted.
 */
public class DisruptionDetector {

    private final Map<String, LineStatus> current = new ConcurrentHashMap<>();

    public Optional<Disruption> onStatus(LineStatus next) {
        LineStatus previous = current.put(next.lineId(), next);

        if (previous == null) {
            return next.isGoodService()
                    ? Optional.empty()
                    : Optional.of(event(next, Disruption.Type.STARTED, "Unknown"));
        }
        if (previous.severity() == next.severity()) {
            return Optional.empty(); // no change: the common case, ignore
        }
        Disruption.Type type;
        if (previous.isGoodService()) {
            type = Disruption.Type.STARTED;
        } else if (next.isGoodService()) {
            type = Disruption.Type.RESOLVED;
        } else {
            type = Disruption.Type.CHANGED;
        }
        return Optional.of(event(next, type, previous.description()));
    }

    public Map<String, LineStatus> currentStatuses() {
        return Map.copyOf(current);
    }

    private static Disruption event(LineStatus s, Disruption.Type type, String from) {
        return new Disruption(s.lineId(), s.lineName(), type, from, s.description(), s.reason(), s.observedAt());
    }
}
