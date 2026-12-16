# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- T1-GTFS / T1-REG / T1-ING schedule stack — combined `./gradlew test` PASS
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI staging (PR #11) @ `20cb64d`
- **T3-OTP** tiny Aurora graph + `POST /v1/journeys/plan` — smoke PASS (WALK + B1 BUS real itineraries)

## T0-IOS GREEN

| Field | Value |
| --- | --- |
| Result | **success** |
| Run | [49825021727](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727) <!-- pragma: allowlist secret --> |
| Head | `0a26be4` (PR #11; same fixes integrated at `20cb64d`) |
| Runner | `macos-latest` (GitHub Actions 1000002017) |
| Europe/Dublin | 16 Dec 2026 ~14:57 |

Verified steps all **success**: Show runner/Xcode → Kotlin/Native
`linkDebugFrameworkIosSimulatorArm64` → stage shared framework → **Xcode build (iOS Simulator)**.

## In flight

- T2-RT adapter + T4-KMP nearby specialists running
- Phase 5 native UI / Phase 6 ops / Phase 7 QA not started

## Next

1. Integrate T2-RT + T4-KMP when ready
2. Android/iOS product screens, ops, QA
