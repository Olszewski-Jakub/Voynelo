# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2 synthetic GTFS-RT packs; T3-OTP journey plan
- T0-IOS GREEN: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 <!-- pragma: allowlist secret -->
- Release checklist + journey_planning capability honesty
- **T4-KMP** SharedSdk nearby/departures/search/route clients (PR #13) — integrated

## Integrating

- **T2-RT** PR #14 — local GTFS-RT adapter (`backend/realtime`), merged departures,
  vehicles without invented GPS, service alerts; combining with existing
  `journey_planning` + schedule APIs on this branch

## In flight

- T5-AND Android Compose UI; T5-IOS SwiftUI UI

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled.

## Next

1. Finish T2-RT merge; confirm `:realtime:test`, `:registry:test`, and app ITs
2. Native UI PRs using SharedSdk
3. Complete `docs/RELEASE_CHECKLIST.md` gates
