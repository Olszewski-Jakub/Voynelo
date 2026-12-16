# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2-RT local adapter; T3-OTP journey plan
- T0-IOS GREEN: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 <!-- pragma: allowlist secret -->
- T4-KMP SharedSdk nearby/departures
- **T5-IOS** SwiftUI nearby/departures/search/planner/favourites (PR #15 @ `6605ba8`)
- Release checklist scaffold

## Orchestrator verify (this turn)

- Fixed `verify-dev-environment.sh` SQL/Kotlin pragma breakage + Android SDK package id typo
- `bash scripts/verify-dev-environment.sh` → **PASS** (PostGIS 602m, KMP JVM, Android Compose)

## In flight

- T5-AND Android Compose product UI (rebasing onto integration)
- T6-QA security/release audit
- **T6-OBS** ops/observability (this PR): structured request logging, Actuator readiness honesty (schedule/RT/OTP), Micrometer journey + RT freshness gauges, `docs/OPS_RUNBOOK.md`
- Tip CI after T5-IOS merge (`6605ba8`)

## T6-OBS notes (Phase 6)

- Branch: `cursor/phase-6-ops-observability-886f` → `cursor/mvp-integration-886f`
- Delivered: structured request logging (query stripped), Actuator readiness group with schedule/RT/OTP honesty, Micrometer journey + RT freshness + existing import counters, `docs/OPS_RUNBOOK.md`
- Compose ports remain `127.0.0.1` only (PostGIS/OTP/backend)
- No production deploy; live NTA still off; no ADR (incremental on ADR 0010)
- Verified: `make test` PASS (backend + shared KMP + Android unit) on 16 Dec 2026 (Europe/Dublin)
- NOT RUN: `make smoke` / live OTP serve (not required for this ops slice; OTP readiness covered via disabled-adapter honesty + unit tests)

## Next

1. Land Android UI PR when green
2. Land QA findings/fixes
3. Land T6-OBS observability PR
4. Complete `docs/RELEASE_CHECKLIST.md` evidence
5. Human gates only for main merge / live NTA / deploy
