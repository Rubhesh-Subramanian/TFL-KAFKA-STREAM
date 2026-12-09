package com.rubhesh.tflstream;

import com.rubhesh.tflstream.config.Topics;
import com.rubhesh.tflstream.model.Disruption;
import com.rubhesh.tflstream.model.LineStatus;
import com.rubhesh.tflstream.processing.StatusConsumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Full round trip through a real (embedded) Kafka broker: producer -> topic -> consumer -> detector. */
@SpringBootTest(properties = {
        "tfl.poller.enabled=false",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}"
})
@EmbeddedKafka(partitions = 1)
class StreamIntegrationTest {

    @Autowired KafkaTemplate<String, LineStatus> kafka;
    @Autowired StatusConsumer consumer;

    @Test
    void statusChangeFlowsThroughKafkaAndIsDetected() {
        kafka.send(Topics.LINE_STATUS, "jubilee",
                new LineStatus("jubilee", "Jubilee", 10, "Good Service", null, Instant.now()));
        kafka.send(Topics.LINE_STATUS, "jubilee",
                new LineStatus("jubilee", "Jubilee", 6, "Severe Delays", "Signal failure", Instant.now()));

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(consumer.recentDisruptions())
                    .anySatisfy(d -> {
                        assertThat(d.lineId()).isEqualTo("jubilee");
                        assertThat(d.type()).isEqualTo(Disruption.Type.STARTED);
                        assertThat(d.toStatus()).isEqualTo("Severe Delays");
                    });
            assertThat(consumer.currentStatuses().get("jubilee").severity()).isEqualTo(6);
        });
    }
}
