# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- Phase 0 baseline + iOS runner/concurrency/scheme XML
- T1-GTFS / T1-REG / T1-ING schedule stack (`cb06858`) — `./gradlew test` PASS after merge
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI staging (from PR #11)

## In flight

- T3-OTP PR #10 (rebased) — need graph smoke before integrate
- T2-RT adapter PR (`cursor/phase-2-gtfsrt-adapter-886f`) — unit tests PASS; integrate after review
- T4-KMP nearby clients launched
- iOS CI awaiting green on Swift bridge fix

## T2-RT (this specialist)

Branch: `cursor/phase-2-gtfsrt-adapter-886f` → `cursor/mvp-integration-886f`

- Module `backend/realtime`: local GTFS-RT parse/match/stale, departures merge, vehicles, alerts
- ADR 0012; OpenAPI `1.3.0-phase2-realtime`
- Aurora RT `start_date` aligned to 2026 calendar (`20260316` / `20260321`)
- Commands: `cd backend && ./gradlew :realtime:test :registry:test` → BUILD SUCCESSFUL (realtime 8/0)
- Live NTA not enabled; no fabricated ETAs/GPS

## Next

1. Integrate T2-RT PR after review
2. OTP smoke → integrate
3. KMP PRs
4. Android/iOS product UI, ops, QA
