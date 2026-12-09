package com.rubhesh.tflstream.tfl;

import com.fasterxml.jackson.databind.JsonNode;
import com.rubhesh.tflstream.model.LineStatus;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses the TfL Unified API response for GET /Line/Mode/{modes}/Status.
 * A line can report several statuses at once (e.g. part closure + minor delays);
 * we keep the worst one, i.e. the lowest severity number, as the line's status.
 */
public class TflParser {

    private final Clock clock;

    public TflParser(Clock clock) {
        this.clock = clock;
    }

    public List<LineStatus> parse(JsonNode lines) {
        Instant now = Instant.now(clock);
        List<LineStatus> out = new ArrayList<>();
        for (JsonNode line : lines) {
            JsonNode worst = null;
            for (JsonNode s : line.path("lineStatuses")) {
                if (worst == null || s.path("statusSeverity").asInt() < worst.path("statusSeverity").asInt()) {
                    worst = s;
                }
            }
            if (worst == null) {
                continue;
            }
            String reason = worst.hasNonNull("reason") ? worst.get("reason").asText().trim() : null;
            out.add(new LineStatus(
                    line.path("id").asText(),
                    line.path("name").asText(),
                    worst.path("statusSeverity").asInt(),
                    worst.path("statusSeverityDescription").asText(),
                    reason,
                    now));
        }
        return out;
    }
}
