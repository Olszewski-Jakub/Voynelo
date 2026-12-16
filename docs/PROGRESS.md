# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Integration tip audited: `39e8627`
QA branch: `cursor/phase-7-qa-final-886f`

## P0 native UI — complete on tip

| Surface | Android | iOS |
| --- | --- | --- |
| Favourites | #24 | #26 |
| Vehicles + alerts | #27 | #25 |

## T7-QA-FINAL (this run)

### Linux gates (re-run on tip + QA fixes)

| Gate | Result |
| --- | --- |
| `make test` | PASS |
| `make verify` | PASS (Hub-429 resilient docker envcheck) |
| `make smoke` | PASS (503 UNAVAILABLE; GPS-only vehicles; alerts) |
| `make validate-aurora-gtfs` / `gtfsrt` | PASS |
| `make smoke-otp` | PASS WALK+B1 |
| `make down` | PASS |

### Audit highlights

- No fabricated GPS (API omit + SharedSdk filter + smoke evidence)
- Favourites local-only (Room / DeviceFavouritesStore; no server sync)
- Journey honesty: OTP-off → HTTP 503 `UNAVAILABLE`
- Feed-health gated (404 unless expose flag); Compose `127.0.0.1` binds
- Request logs strip query strings; empty `NTA_API_KEY=`
- Live NTA still disabled (all IE feeds have `enabledInLiveMode` off; confirmed via YAML parse)

### Critical tip defect (filed + fixed on QA branch)

- CI `ios` **FAIL** on `39e8627`: `RealtimeService.swift` still called pre-Room `SharedSdk.start` and mistyped Kotlin exception bridging.
- Fix: `SharedSdkIos` vehicle/alerts helpers + `SharedSdkHost` + `RealtimeService` aligned with Coverage/Journey.
- **Blocker until** macOS CI green after integrate into tip.

### Explicit NOT RUN

- Local `xcodebuild` (Linux)
- VoiceOver / TalkBack
- Live NTA (no credentials; intentionally off)

## Next

1. Merge QA PR into `cursor/mvp-integration-886f`; confirm `ios` green
2. P1: Settings/attribution; map/location optional
3. Humans: licence / NTA; no merge to main
