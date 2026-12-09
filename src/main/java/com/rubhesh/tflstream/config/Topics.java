package com.rubhesh.tflstream.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class Topics {

    public static final String LINE_STATUS = "tfl.line-status";
    public static final String DISRUPTIONS = "tfl.disruptions";

    @Bean
    NewTopic lineStatusTopic() {
        // Keyed by line id: all events for one line land on one partition, in order
        return TopicBuilder.name(LINE_STATUS).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic disruptionsTopic() {
        return TopicBuilder.name(DISRUPTIONS).partitions(3).replicas(1).build();
    }
}
