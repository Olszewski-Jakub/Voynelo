# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

## Integrated on `cursor/mvp-integration-886f`

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces
- Vehicle observation history (Flyway V4, 14-day retention)
- T6-QA (#19) feed bounds + smoke/deps hardening
- **T6-OBS** (#22): structured HTTP logs, readiness, Micrometer, OPS_RUNBOOK

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->

## Next

1. Reconfirm macOS `ios` CI on tip; finish RELEASE_CHECKLIST evidence
2. Humans: licence / NTA key before live enablement; no merge to main
