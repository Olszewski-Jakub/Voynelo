# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- Phase 0 baseline + iOS runner/concurrency/scheme XML
- T1-GTFS / T1-REG / T1-ING schedule stack (`cb06858`) — `./gradlew test` PASS after merge
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI staging (from PR #11)

## In flight

- T3-OTP PR #10 (rebased) — need graph smoke before integrate
- T2-RT adapter specialist + T4-KMP nearby clients launched
- iOS CI awaiting green on Swift bridge fix

## Next

1. Land PR #11 code on integration (this merge)
2. OTP smoke → integrate
3. RT adapter + KMP PRs
4. Android/iOS product UI, ops, QA
