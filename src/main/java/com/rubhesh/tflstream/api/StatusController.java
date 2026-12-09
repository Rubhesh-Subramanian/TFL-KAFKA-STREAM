package com.rubhesh.tflstream.api;

import com.rubhesh.tflstream.model.Disruption;
import com.rubhesh.tflstream.model.LineStatus;
import com.rubhesh.tflstream.processing.StatusConsumer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api")
public class StatusController {

    private final StatusConsumer consumer;

    public StatusController(StatusConsumer consumer) {
        this.consumer = consumer;
    }

    /** Current status of every line, worst first. */
    @GetMapping("/lines")
    public List<LineStatus> lines(@RequestParam(defaultValue = "false") boolean disruptedOnly) {
        return consumer.currentStatuses().values().stream()
                .filter(s -> !disruptedOnly || !s.isGoodService())
                .sorted(Comparator.comparingInt(LineStatus::severity).thenComparing(LineStatus::lineName))
                .toList();
    }

    /** Most recent change events, newest first. */
    @GetMapping("/disruptions")
    public List<Disruption> disruptions() {
        return consumer.recentDisruptions();
    }
}
