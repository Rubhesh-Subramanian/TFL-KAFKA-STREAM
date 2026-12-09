package com.rubhesh.tflstream.tfl;

import com.fasterxml.jackson.databind.JsonNode;
import com.rubhesh.tflstream.config.Topics;
import com.rubhesh.tflstream.model.LineStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.util.List;

/** Producer: polls TfL and publishes one event per line, keyed by line id (keeps per-line ordering). */
@Component
@ConditionalOnProperty(name = "tfl.poller.enabled", havingValue = "true", matchIfMissing = true)
public class StatusPoller {

    private static final Logger log = LoggerFactory.getLogger(StatusPoller.class);

    private final RestClient http;
    private final KafkaTemplate<String, LineStatus> kafka;
    private final TflParser parser = new TflParser(Clock.systemUTC());
    private final String modes;
    private final String appKey;

    public StatusPoller(RestClient.Builder builder,
                        KafkaTemplate<String, LineStatus> kafka,
                        @Value("${tfl.base-url:https://api.tfl.gov.uk}") String baseUrl,
                        @Value("${tfl.modes:tube,elizabeth-line,dlr,overground}") String modes,
                        @Value("${tfl.app-key:}") String appKey) {
        this.http = builder.baseUrl(baseUrl).build();
        this.kafka = kafka;
        this.modes = modes;
        this.appKey = appKey;
    }

    @Scheduled(fixedDelayString = "${tfl.poll-interval-ms:60000}", initialDelay = 2000)
    public void poll() {
        try {
            JsonNode body = http.get()
                    .uri(u -> {
                        u.path("/Line/Mode/{modes}/Status");
                        if (!appKey.isBlank()) {
                            u.queryParam("app_key", appKey);
                        }
                        return u.build(modes);
                    })
                    .retrieve()
                    .body(JsonNode.class);
            List<LineStatus> statuses = parser.parse(body);
            statuses.forEach(s -> kafka.send(Topics.LINE_STATUS, s.lineId(), s));
            log.info("Published {} line statuses", statuses.size());
        } catch (RestClientException e) {
            // A failed poll should not kill the scheduler; the next poll retries
            log.warn("TfL poll failed: {}", e.getMessage());
        }
    }
}
