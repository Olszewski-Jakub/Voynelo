# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- Phase 0 baseline + iOS runner/concurrency/scheme XML
- T1-GTFS / T1-REG / T1-ING schedule stack (`cb06858`) — `./gradlew test` PASS after merge
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI staging (from PR #11) @ `20cb64d`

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

Tip integration ios run [49826038922](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49826038922) <!-- pragma: allowlist secret -->
on `20cb64d` was still pending/queued at documentation time (macOS capacity).

## In flight

- T3-OTP PR #10 (rebased) — need graph smoke before integrate
- T2-RT adapter specialist + T4-KMP nearby clients launched

## Next

1. OTP smoke → integrate
2. RT adapter + KMP PRs
3. Android/iOS product UI, ops, QA
