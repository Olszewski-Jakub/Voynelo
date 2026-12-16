# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- **T0-IOS GREEN:** https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 (K/N + Xcode simulator success on `macos-latest` after Swift NSError bridge) <!-- pragma: allowlist secret -->
- T1-GTFS / T1-REG / T1-ING schedule stack — combined `./gradlew test` PASS
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI (PR #11)
- **T3-OTP** tiny Aurora graph + `POST /v1/journeys/plan` — smoke PASS (WALK + B1 BUS real itineraries)

## In flight / specialist PRs

- **T5-IOS** (`cursor/phase-5-ios-nearby-886f`): SwiftUI product surfaces — Nearby list, departures board, search + route detail, journey planner, favourites (in-memory), loading/empty/offline/error/stale, a11y + dark mode. Thin `URLSession` OpenAPI client with TODO to switch to T4-KMP shared use cases. MapLibre deferred (list-first; no fake GPS markers).
  - Linux checks: pbxproj ↔ 16 Swift sources coherent; no swiftformat/swiftlint/xcodebuild on Linux agent — **full compile via macOS CI** (`.github/workflows/ios.yml`). CI plumbing unchanged.
  - Artifact: `/opt/cursor/artifacts/ios-linux-coherence.log`
- T2-RT adapter + T4-KMP nearby specialists running
- Phase 6 ops / Phase 7 QA not started

## Next

1. Land T5-IOS after macOS CI compile on the PR
2. Integrate T2-RT + T4-KMP when ready; swap iOS thin client → shared use cases
3. Android product screens, ops, QA
