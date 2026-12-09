package com.rubhesh.tflstream.tfl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rubhesh.tflstream.model.LineStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TflParserTest {

    // Trimmed real-format response from GET /Line/Mode/tube/Status
    private static final String RESPONSE = """
            [
              {"id": "victoria", "name": "Victoria", "modeName": "tube",
               "lineStatuses": [{"statusSeverity": 10, "statusSeverityDescription": "Good Service"}]},
              {"id": "central", "name": "Central", "modeName": "tube",
               "lineStatuses": [
                 {"statusSeverity": 9, "statusSeverityDescription": "Minor Delays", "reason": "Central Line: Minor delays. "},
                 {"statusSeverity": 6, "statusSeverityDescription": "Severe Delays", "reason": "Central Line: Severe delays due to a signal failure. "}
               ]},
              {"id": "waterloo-city", "name": "Waterloo & City", "modeName": "tube", "lineStatuses": []}
            ]
            """;

    private final Instant now = Instant.parse("2026-12-09T08:30:00Z");
    private final TflParser parser = new TflParser(Clock.fixed(now, ZoneOffset.UTC));

    @Test
    void keepsWorstStatusPerLineAndSkipsLinesWithoutStatus() throws Exception {
        List<LineStatus> statuses = parser.parse(new ObjectMapper().readTree(RESPONSE));

        assertThat(statuses).hasSize(2);
        LineStatus central = statuses.get(1);
        assertThat(central.lineId()).isEqualTo("central");
        assertThat(central.severity()).isEqualTo(6);
        assertThat(central.description()).isEqualTo("Severe Delays");
        assertThat(central.reason()).isEqualTo("Central Line: Severe delays due to a signal failure.");
        assertThat(central.observedAt()).isEqualTo(now);
    }

    @Test
    void goodServiceHasNoReason() throws Exception {
        LineStatus victoria = parser.parse(new ObjectMapper().readTree(RESPONSE)).get(0);
        assertThat(victoria.isGoodService()).isTrue();
        assertThat(victoria.reason()).isNull();
    }
}
