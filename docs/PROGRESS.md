# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2-RT local adapter; T3-OTP journey plan
- T0-IOS GREEN: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 <!-- pragma: allowlist secret -->
- T4-KMP SharedSdk nearby/departures
- **T4-FAV** Room KMP local favourites + offline/stale cache policy (PR → integration)
- **T5-IOS** SwiftUI nearby/departures/search/planner/favourites (PR #15 @ `6605ba8`)
- Release checklist scaffold

## Orchestrator verify (this turn)

- Fixed `verify-dev-environment.sh` SQL/Kotlin pragma breakage + Android SDK package id typo
- `bash scripts/verify-dev-environment.sh` → **PASS** (PostGIS 602m, KMP JVM, Android Compose)

## In flight

- T4-FAV favourites PR pending merge to integration
- T5-AND Android Compose product UI (rebasing onto integration)
- T6-QA security/release audit
- Tip CI after T5-IOS merge (`6605ba8`)

## Next

1. Land Android UI PR when green
2. Land QA findings/fixes
3. Complete `docs/RELEASE_CHECKLIST.md` evidence
4. Human gates only for main merge / live NTA / deploy
