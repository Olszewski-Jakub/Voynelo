# Voynelo Ireland MVP — release readiness checklist <!-- pragma: allowlist secret -->

**Status:** DRAFT — do not treat as production approval.  
**Integration tip:** `a78aa45` (`origin/cursor/mvp-integration-886f`) — MapLibre #36/#38 + a11y #37 + docs checkpoint  
**QA evidence base:** T7-QA-MAP orchestrator refresh + tip CI (MapLibre ios @ 8df1476; mobile @ d89f1e5)  
**Updated:** 16 December 2026 (Europe/Dublin)

This checklist records what must be true before humans approve merge to `main`,
store submission, or production deploy. Agents must not merge to `main`, deploy,
or publish apps without explicit human approval.

## A. Reproducible local path

- [x] `make bootstrap` on a clean checkout (document OS prerequisites) — documented in `docs/ENVIRONMENT.md`; not re-run end-to-end this session (toolchain already present)
- [x] `make test` PASS (backend + shared KMP + Android unit) — T7-QA-FINAL 16 Dec 2026 Europe/Dublin; log `/opt/cursor/artifacts/t7-make-test.log`
- [x] `make verify` PASS — T7-QA-FINAL after Hub-429 resilient envcheck (landed via PR #33); log `/opt/cursor/artifacts/t7-make-verify-rerun.log`
- [x] `make smoke` PASS against synthetic Aurora (PostGIS + schedule APIs + honest journey status + GPS-only vehicles + alerts) — log `/opt/cursor/artifacts/t7-make-smoke.log`
- [x] `make validate-aurora-gtfs` PASS — log `/opt/cursor/artifacts/t7-validate-aurora-gtfs.log`
- [x] `make validate-aurora-gtfsrt` PASS (auto-installs pinned `gtfs-realtime-bindings` when missing) — log `/opt/cursor/artifacts/t7-validate-aurora-gtfsrt.log`
- [x] `make build-otp-graph-aurora` (via smoke-otp) + `make smoke-otp` PASS WALK+B1 — log `/opt/cursor/artifacts/t7-smoke-otp.log`
- [x] `make down` cleans Compose services — T7-QA-FINAL; PostGIS restarted afterward with `make dev`

## B. CI gates (PR #4 / integration tip `3b30c1d`)

- [x] backend `test` green on tip `d89f1e5` — https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846622332 (also historically @ 34f7a39) <!-- pragma: allowlist secret -->
- [x] `android-and-shared` / mobile green on tip `d89f1e5` after CoverageRepositoryTest + MapLibre + #42 — https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846622427 <!-- pragma: allowlist secret -->
- [x] `ios` green after MapLibre + brace fix on tip `8df1476` — https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846080054 (first MapLibre SPM xcodebuild SUCCESS); prior green @ 34f7a39: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722571 <!-- pragma: allowlist secret -->
- [x] `gitleaks` + `dependency-scan` / security green on tip `3b30c1d` — https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49844782551 <!-- pragma: allowlist secret -->
- [x] No required check disabled to force green

## C. Product surfaces (MVP)

- [x] Nearby stops (distance-sorted) from published schedule snapshot — smoke + ITs
- [x] Search + route detail + schedule departures (overnight >24:00 preserved) — smoke
- [x] Live departures merge (schedule + RT) with freshness/provenance — synthetic only; Live NTA off
- [x] Vehicle markers only when GPS present — never invent coordinates — `VehicleQueryService` omits null position; SharedSdk `hasGps` filter; smoke: `1 with GPS`; Aurora RT pack includes no-gps entity omitted
- [x] Disruptions/alerts from RT when present — smoke: `1 freshness LIVE_OPERATOR`
- [x] Journey plan returns real OTP legs or explicit NO_ROUTE/UNAVAILABLE — smoke: HTTP 503 UNAVAILABLE with OTP disabled; `make smoke-otp` PASS WALK+B1
- [x] Favourites local-only on **both** apps — Android Room + Favourites tab (#24); iOS `DeviceFavouritesStore` via SharedSdk Room (#26); comments state no server sync
- [x] Offline/empty/error/stale state views present on primary screens — Android CACHE + STALE nearby banners + shared StateViews; iOS empty/offline/error + RT stale banner + schedule CACHE/STALE provenance banners via SharedSdk `ScheduleService` (T5-IOS-OFFLINE)
- [x] Live vehicles + disruptions/alerts product surfaces on both apps — iOS SwiftUI Live tab (#25); Android Compose (#27)
- [x] Settings / About / Attribution on both apps — #28 iOS, #29 Android
- [x] Native Android Compose + SwiftUI UIs (not shared UI kits) for nearby/search/departures/route/journey/coverage/favourites/live/settings
- [x] MapLibre nearby map/list on **iOS** (#36) — MapLibre 7.1.0 + OpenFreeMap; API stop markers only; macOS xcodebuild pending billing
- [x] MapLibre nearby map/list on **Android** (#38) — MapLibre 13.8.0 Compose; API stop markers; GPS vehicles only when LIVE_OPERATOR + finite coords; emulator NOT RUN

## D. Data provenance and Ireland coverage

- [x] `xx-aurora` labelled SYNTHETIC/DEMO <!-- pragma: allowlist secret -->; not claimed as live Ireland coverage
- [x] `config/regions/ie.yaml` documents NTA feeds with `enabledInLiveMode` off by default (parsed: all four NTA feeds `off`; Irish Rail/Luas providers disabled)
- [x] Live NTA validation is opt-in, credentialed, quota-limited, reported honestly — **NOT RUN** this session; no `NTA_API_KEY` used; `enable-live-polling` remains off in default/local profiles
- [ ] Licence/attribution strings present; redistribution of bulk external data verified before commit — **HUMAN**: `licenseStatus: verify-before-publication` still required for NTA/Irish Rail/Luas
- [x] No hardcoded Ireland rules inside reusable modules — `xx-aurora` loads as non-IE region

## E. Security and ops

**T7-SEC residual audit** (base tip `d89f1e5` / prior `3b30c1d` MapLibre landings; Europe/Dublin 16 Dec 2026).
Fix shipped: iOS `MapStyleConfig` rejects URL userinfo (parity with Android) + `scripts/check-ios-pbxproj.sh` structural assert.

- [x] No production secrets in repo or CI logs — only local/dev defaults + empty `NTA_API_KEY=` / `MAP_PUBLIC_TOKEN=` / `ADMIN_DEV_TOKEN=` / `DB_PASSWORD=` in `.env.example` <!-- pragma: allowlist secret -->
- [x] Admin/feed-health endpoints gated; no public DB/OTP ports — `/v1/internal/feed-health` 404 unless `expose-feed-health-details`; Compose binds `127.0.0.1` only (`ComposeLocalhostPortsTest`) <!-- pragma: allowlist secret -->
- [x] Trusted local feed roots; SSRF/zip bounds for imports — hardened (symlink reject + actual uncompressed zip bounds + regression tests); GTFS-RT same pattern (`TrustedRtFeedSource`)
- [x] Deployment compose documented; production deploy requires human approval (`infra/deployment/`)
- [x] Retention policy for historical vehicle observations — `vehicle_observation_history` (Flyway V4), default 14-day retention, purge-on-startup; public samples only; null GPS preserved

### E.1 T7-SEC audit findings (MapLibre residual)

| Check | Result | Evidence |
| --- | --- | --- |
| MapLibre / OpenFreeMap credential leakage | PASS (after fix) | Defaults are keyless HTTPS OpenFreeMap; Android rejects cleartext + userinfo (`NearbyMapModelTest`); iOS now rejects userinfo; `MAP_PUBLIC_TOKEN` empty and unused in mobile |
| Unsafe map style URL loading | PASS | Android `MapStyleConfig.isTrustedStyleUrl`; iOS `isTrusted` https or loopback http only; structural check in `check-ios-pbxproj.sh` |
| Cleartext tile risks | PASS (tiles) / residual (API) | Tile styles require https (Android) or https/loopback (iOS); Android `usesCleartextTraffic=true` remains for emulator API `10.0.2.2` — tighten before store release | <!-- pragma: allowlist secret -->
| SSRF / zip bounds (GTFS + RT) | PASS | `GtfsFeedSourceTest`, `TrustedRtFeedSourceTest` — remote URLs rejected; symlink + size bounds |
| Feed-health gating | PASS | `CoverageAndCapabilitiesIT` → 404 unless `expose-feed-health-details` |
| Structured logging redaction | PASS | `StructuredRequestLoggingFilterTest` strips query; no Auth/Cookie/body |
| `.env.example` secrets | PASS | Provider/map/admin tokens empty; no production values |
| Actuator vs loopback binding | PASS (residual noted) | Default compose publishes PostGIS/OTP/backend on `127.0.0.1` only; no remote exposure in default compose. Actuator still unauthenticated on loopback — see E.2 | <!-- pragma: allowlist secret -->
| Provider keys in SharedSdk / mobile binaries | PASS | No `NTA_API_KEY` / map tokens in `mobile/shared` or BuildConfig defaults; map URLs are public OpenFreeMap only |
| `make test` | PASS | T7-SEC 16 Dec 2026 — log `/opt/cursor/artifacts/t7-sec-make-test.log` |
| gitleaks (local, CI-equivalent v8.24.3) | PASS | `gitleaks detect --source . --redact --exit-code 1` — no leaks; log `/opt/cursor/artifacts/t7-sec-gitleaks.log` |
| Live NTA | NOT RUN | Intentionally disabled; no credentials used |
| macOS `xcodebuild` MapStyleConfig | NOT RUN | Linux host; structural `check-ios-pbxproj.sh` PASS |

### E.2 Residual notes (not blockers for synthetic MVP)

- Actuator exposes `health,info,prometheus,metrics` without an auth filter. Acceptable while services bind to loopback; tighten before any non-loopback deploy. No code change: default compose has no remote exposure.
- TLS: local smoke uses `http://127.0.0.1`. Production must terminate TLS at the edge; do not disable TLS checks in clients. <!-- pragma: allowlist secret -->
- Android cleartext traffic enabled for local emulator API only; MapLibre tile URLs remain HTTPS-validated.
- Production tile licensing (OpenFreeMap demo-only) remains a human release blocker (unchanged).

## F. Explicit non-goals until human approval

- Merge to `main`
- Production VPS / store publish
- Enabling live NTA polling in default profiles
- Spending beyond authorized limits

## G. Accessibility notes (lightweight, screens present)

### iOS (SwiftUI — T5-IOS)

- Shared state views (`LoadingView`, `EmptyStateView`, `ErrorStateView`) combine accessibility elements; retry buttons carry hints.
- Nearby refresh control has `accessibilityLabel("Refresh nearby stops")`; demo origin caption is combined.
- `DemoBannerView` exposes the synthetic/demo banner via `accessibilityLabel`.
- Settings gear / attribution controls labelled.
- Gaps: VoiceOver pass on device/simulator **NOT RUN** (Linux host; needs macOS CI / human). Dynamic Type stress not measured. T5-A11Y (#37) landed on tip.

### Android (Compose)

- Nearby/Coverage/Favourites/Vehicles/Alerts/Settings screens use Material 3 scaffold + explicit Loading/Empty/Error components + contentDescription on primary controls.
- Demo copy labels synthetic coordinates; device GPS not assumed.
- Gaps: TalkBack pass on device **NOT RUN** this session. T5-A11Y (#37) landed on tip.

## H. Human / tip blockers

| Item | Why |
| --- | --- |
| macOS CI `ios` green on tip `34f7a39` | **DONE** — run 49839722571 success |
| MapLibre nearby map/list | **DONE** on tip (#36 iOS, #38 Android); emulator/device render NOT RUN |
| Tip ios MapLibre @ `8df1476` | **DONE** — run 49846080054 success; reconfirm later tip SHAs as they finish |
| `NTA_API_KEY` + provider quota/terms confirmation | Required before any live Ireland feed enablement |
| Licence / redistribution verification | `ie.yaml` feeds marked `verify-before-publication` |
| Production TLS + actuator lockdown | Before non-loopback deploy |
| Explicit approval | Merge to `main`, deploy, store publish |
| VoiceOver / TalkBack | Device a11y passes **NOT RUN** |

## Evidence log (T7-QA-FINAL + tip `34f7a39` 16 Dec 2026 Europe/Dublin)

| Gate | Command / URL | Result | Date (Europe/Dublin) |
| --- | --- | --- | --- |
| Integration tip | `34f7a39` | SharedSdkHost + Settings | 16 Dec 2026 |
| `make test` | `make test` | PASS (T7) | 16 Dec 2026 |
| `make verify` | `make verify` | PASS (T7; Hub-429 via #33) | 16 Dec 2026 |
| `make smoke` | `make smoke` | PASS (journey 503 UNAVAILABLE; 1 GPS vehicle; 1 alert) | 16 Dec 2026 |
| Aurora GTFS | `make validate-aurora-gtfs` | PASS | 16 Dec 2026 |
| Aurora GTFS-RT | `make validate-aurora-gtfsrt` | PASS | 16 Dec 2026 |
| OTP smoke | `make smoke-otp` | PASS WALK+B1 | 16 Dec 2026 |
| `make down` | `make down` then `make dev` | PASS | 16 Dec 2026 |
| CI test @ 34f7a39 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722481 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI android-and-shared @ 34f7a39 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722478 | failure (CoverageRepositoryTest JSON comments); fix on tip | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI gitleaks/dependency-scan @ 34f7a39 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722506 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI ios @ 34f7a39 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722571 | **success** | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI ios MapLibre @ 8df1476 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846080054 | **success** | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI ios @ 39e8627 (superseded) | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49837203186 | failure (RealtimeService); fixed on tip | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| tip `make verify` @ a78aa45 | `make verify` | PASS | 16 Dec 2026 |
| tip `make smoke` | `/opt/cursor/artifacts/tip-cd218b1-make-smoke.log` | PASS (1 GPS LIVE_OPERATOR; 1 alert) | 16 Dec 2026 |
| tip `make smoke-otp` | `/opt/cursor/artifacts/tip-cd218b1-make-smoke-otp.log` | PASS WALK+B1 | 16 Dec 2026 |
| tip `make test` | `/opt/cursor/artifacts/tip-d89f1e5-make-test.log` | PASS EXIT=0 | 16 Dec 2026 |
| CI mobile @ d89f1e5 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846622427 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI backend @ d89f1e5 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846622332 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| CI security @ d89f1e5 | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49846622364 | success | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| Local `xcodebuild` | — | **NOT RUN** — Linux host | 16 Dec 2026 |
| Live NTA | — | **NOT RUN** — intentionally disabled; no credentials used | 16 Dec 2026 |
| VoiceOver / TalkBack | — | **NOT RUN** | 16 Dec 2026 |
| Feed-health gating | `CoverageAndCapabilitiesIT` + controller | 404 unless exposed | 16 Dec 2026 |
| Secrets logging | `StructuredRequestLoggingFilterTest` | PASS (query stripped) | 16 Dec 2026 |
