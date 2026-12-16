# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 complete on `main`. Integration branch `cursor/mvp-integration-886f`
accumulates Phase 1+ work. See `docs/MVP_GOAL.md`, `docs/AGENT_TASKS.md`.

## Integrated on `cursor/mvp-integration-886f`

| Item | Evidence |
| --- | --- |
| T1-GTFS Aurora schedule pack | `make validate-aurora-gtfs` PASS; zip retargeted in `xx-aurora` |
| T0-IOS runner + concurrency | `macos-latest`; cancel-in-progress off |
| T0-IOS scheme XML fix | `381b151` — valid XML; pragmas after closed tags |
| T2-RTFX synthetic RT packs | `make validate-aurora-gtfsrt` PASS @ `3160de3` |
| T1-REG registry health | local gradle tests BUILD SUCCESSFUL; merged @ `3fc2fbe` |

## In flight

- **T1-ING PR #8:** schedule ingestion + nearby/search/route/departures. Older CI SHA failed on `phase0` test ref; tip includes rename fix — awaiting green.
- **T3-OTP PR #10:** tiny Aurora OTP graph + GraphQL journey adapter + `POST /v1/journeys/plan`; rebased onto integration after REG/RT merges. ADR `0011`.
- **iOS CI:** K/N compiled; Xcode failed before scheme fix; re-runs on fixed heads.

## Known limitations

- Schedule import APIs not yet on integration tip (blocked on #8 CI)
- OTP graph smoke must be re-verified after rebase (honest results only)
- No live NTA; no fabricated GPS/ETAs/itineraries
- Room/offline favourites still shallow; product UI Phase 5 incomplete

## Next work

1. Land T1-ING when CI green; reconcile with REG feed-health reporter
2. Review T3-OTP; run `make build-otp-graph-aurora` / `make smoke-otp` with honest results; integrate
3. Phase 2 RT adapter consuming synthetic packs
4. Deepen KMP + native UI once schedule/journey APIs stable
