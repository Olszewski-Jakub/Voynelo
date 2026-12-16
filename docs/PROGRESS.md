# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip (integration): `82a1058` — T6-QA rebased onto this tip

## Integrated

- Phases 1–3; T4-KMP; T5-IOS (#15); T5-AND (#17)
- iOS K/N compile fixes (CoverageIosFacade, EpochClock, CoverageBridge)
- Closed superseded PRs #7, #13, #14, #16, #18

## T6-QA (`cursor/phase-7-qa-security-886f` → PR #19)

### Findings fixed

1. **Zip/symlink feed import hardening** — `GtfsFeedSource` / `TrustedRtFeedSource` now reject symlinks, resolve real paths under trusted roots, and bound *actual* uncompressed ZIP bytes (not only declared `ZipEntry.size`). Regression tests added.
2. **`make smoke` journey-plan breakage** — `# pragma: allowlist secret` after a line-continuation `\` truncated the curl argv; fixed in `scripts/smoke.sh`.
3. **`make validate-aurora-gtfsrt` missing Python dep** — Makefile `ensure-aurora-gtfsrt-deps` installs pinned `scripts/requirements-aurora-gtfsrt.txt`.

### Commands run (actual)

| Command | Result |
| --- | --- |
| `make test` | PASS |
| `make verify` | PASS |
| `make smoke` | PASS (journey 503 UNAVAILABLE honest) |
| `make validate-aurora-gtfs` | PASS |
| `make validate-aurora-gtfsrt` | PASS |
| `make smoke-otp` | PASS WALK+B1 |
| Local `xcodebuild` | **NOT RUN** (Linux) |
| Live NTA | **NOT RUN** (disabled; no key used) |

### Human blockers

- NTA credentials + licence verification before live Ireland claims
- Reconfirm macOS `ios` CI on tip including T5-IOS / K/N fixes
- Production TLS / actuator exposure before non-loopback deploy

## In flight

- Land T6-QA (#19); T4-FAV, T6-OBS, T4-JRN (journey/vehicles SharedSdk)

## Capability set (honest)

Implemented: coverage, favourites_local, nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only.

## Next

1. Integrate QA / favourites / observability / journey PRs
2. Confirm tip ios green after K/N fixes
3. Complete RELEASE_CHECKLIST; human gates for main/live NTA/deploy
