package com.rubhesh.tflstream.processing;

import com.rubhesh.tflstream.config.Topics;
import com.rubhesh.tflstream.model.Disruption;
import com.rubhesh.tflstream.model.LineStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** Consumer: detects changes and publishes them to the disruptions topic. */
@Service
public class StatusConsumer {

    private static final Logger log = LoggerFactory.getLogger(StatusConsumer.class);
    private static final int RECENT_LIMIT = 100;

    private final DisruptionDetector detector = new DisruptionDetector();
    private final Deque<Disruption> recent = new ArrayDeque<>();
    private final KafkaTemplate<String, Object> kafka;

    public StatusConsumer(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = Topics.LINE_STATUS, groupId = "disruption-detector")
    public void onLineStatus(LineStatus status) {
        detector.onStatus(status).ifPresent(d -> {
            log.info("{} {}: {} -> {}", d.type(), d.lineName(), d.fromStatus(), d.toStatus());
            kafka.send(Topics.DISRUPTIONS, d.lineId(), d);
            synchronized (recent) {
                recent.addFirst(d);
                if (recent.size() > RECENT_LIMIT) {
                    recent.removeLast();
                }
            }
        });
    }

    public Map<String, LineStatus> currentStatuses() {
        return detector.currentStatuses();
    }

    public List<Disruption> recentDisruptions() {
        synchronized (recent) {
            return List.copyOf(recent);
        }
    }
}
