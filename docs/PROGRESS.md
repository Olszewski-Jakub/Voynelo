# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- T1-GTFS / T1-REG / T1-ING schedule stack — combined `./gradlew test` PASS
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI (PR #11)
- **T3-OTP** tiny Aurora graph + `POST /v1/journeys/plan` — smoke PASS (WALK + B1 BUS real itineraries)

## In flight

- T0-IOS: awaiting macOS CI green on integration head
- T2-RT adapter + T4-KMP nearby specialists running
- Phase 5 native UI / Phase 6 ops / Phase 7 QA not started

## Next

1. Confirm iOS CI green
2. Integrate T2-RT + T4-KMP when ready
3. Android/iOS product screens, ops, QA
