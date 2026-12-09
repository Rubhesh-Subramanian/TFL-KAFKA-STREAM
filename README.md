# TfL Disruption Stream

![CI](https://github.com/USERNAME/tfl-kafka-stream/actions/workflows/ci.yml/badge.svg)

An event-driven service that watches London's Tube, Elizabeth line, DLR and Overground in near-real time. It publishes every status change (a disruption starting, getting worse or clearing) as an event on Kafka.

**Stack:** Java 21 · Spring Boot 3 · Spring for Apache Kafka · Kafka (KRaft) · Docker Compose · JUnit 5 · Embedded Kafka · GitHub Actions
**Data:** [TfL Unified API](https://api.tfl.gov.uk), the public line-status endpoint

## Architecture
```
 TfL Unified API                  topic: tfl.line-status            topic: tfl.disruptions
 (polled every 60s) ──► Producer ─────────(key = line id)────► Consumer ──────────────────► downstream
                        StatusPoller                            DisruptionDetector          (alerts, dashboards)
                                                                     │
                                                                     ▼
                                                     REST: GET /api/lines, /api/disruptions
```

**Design choices:**
- **Keyed by line id:** every event for one line goes to the same partition, so the consumer sees each line's statuses in order. Without that, "Severe Delays" could be processed after "Good Service" and report a resolved line as disrupted.
- **Snapshots in, changes out:** TfL returns the full status every poll. The detector turns that into the few events that matter (`STARTED`, `CHANGED`, `RESOLVED`) and ignores the many polls where nothing changed.
- **Worst status wins:** a line can report several statuses at once (part closure plus minor delays). The lowest TfL severity number is taken as the line's status.
- **Reliable producer:** `acks=all` with idempotence, so retries can't create duplicate events.
- **Poison-message safety:** the `ErrorHandlingDeserializer` logs and skips a malformed message instead of blocking the partition.
- **Resilient polling:** a failed TfL call is logged and retried on the next tick; it never stops the scheduler.

## Run it
```bash
docker compose up --build
curl -s "localhost:8080/api/lines?disruptedOnly=true"
curl -s localhost:8080/api/disruptions
```
An app key is optional. Register free at the [TfL API portal](https://api-portal.tfl.gov.uk) and set `TFL_APP_KEY` for higher rate limits.

Example disruption event on `tfl.disruptions` (illustrative):
```json
{"lineId":"central","lineName":"Central","type":"STARTED","fromStatus":"Good Service",
 "toStatus":"Severe Delays","reason":"Central Line: Severe delays due to a signal failure.",
 "detectedAt":"2026-12-09T08:30:00Z"}
```

## Tests
```bash
mvn verify
```
- `TflParserTest`: parsing a real-format API response, picking the worst status, skipping lines with no status
- `DisruptionDetectorTest`: baseline, no-change, started, changed, resolved, and per-line independence
- `StreamIntegrationTest`: a full round trip through an **embedded Kafka broker**: produce two statuses, then check the consumer detects the disruption

## What I'd do next
- Kafka Streams with a state store in place of the in-memory map, so state survives restarts and scales across instances
- A dead-letter topic for messages that fail processing
- A disruption-duration metric (start to resolved) per line, exposed to Prometheus
