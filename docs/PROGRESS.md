# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated

- Phases 1–3 schedule/RT/OTP; T4-KMP SharedSdk
- **T5-IOS** SwiftUI product UI (#15)
- **T5-AND** Android Compose nearby→departures/search/route/journey (#17)
- Verify toolchain fixes; release checklist evidence

## Verified

- `make test`, Aurora GTFS/RT validators, verify-dev-environment PASS (orchestrator)
- T5-AND: `:androidApp:assembleDebug` + 9 unit tests PASS (specialist)

## In flight

- T6-QA, T4-FAV, T6-OBS

## Next

1. Land QA / favourites / observability PRs
2. Tip CI green including ios + android after T5 landings
3. Human gates for main / live NTA / deploy
