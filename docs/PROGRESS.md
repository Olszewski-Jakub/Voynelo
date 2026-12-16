# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `284bf39` on `cursor/mvp-integration-886f`

## Integrated

- Phases 1–3 schedule/RT/OTP; T4-KMP SharedSdk; **T5-IOS** SwiftUI product UI (#15)
- Verify toolchain fixes (SQL/Kotlin pragmas + android-37.0 package id)

## Verified this turn (orchestrator)

- `bash scripts/verify-dev-environment.sh` PASS
- `make validate-aurora-gtfs` PASS
- `make validate-aurora-gtfsrt` PASS
- `make test` PASS

## In flight (4/4)

- T5-AND Android Compose — `bc-3399c724-0dda-5b96-a65e-cfed0e21e65a`
- T6-QA security/QA — `bc-39e25be7-b5cc-572c-93f1-72023d2e9899`
- T4-FAV KMP favourites/offline — `bc-bb042459-05df-5164-a0b6-fdf04b95fd49`
- T6-OBS ops/observability — `bc-5d7d81a3-e49a-5293-bd1b-d15c96da48f7`

## Next

1. Integrate Android + QA + favourites + observability PRs when green
2. Tip CI green including ios after T5-IOS
3. Complete RELEASE_CHECKLIST; human gates for main/live NTA/deploy
