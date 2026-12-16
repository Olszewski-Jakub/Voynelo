# Voynelo Ireland MVP — release readiness checklist <!-- pragma: allowlist secret -->

**Status:** DRAFT — do not treat as production approval.  
**Integration branch:** `cursor/mvp-integration-886f` (tip `abff2c7`)  
**QA branch:** `cursor/phase-7-qa-security-886f`  
**Updated:** 16 December 2026 (Europe/Dublin)

This checklist records what must be true before humans approve merge to `main`,
store submission, or production deploy. Agents must not merge to `main`, deploy,
or publish apps without explicit human approval.

## A. Reproducible local path

- [x] `make bootstrap` on a clean checkout (document OS prerequisites) — documented in `docs/ENVIRONMENT.md`; not re-run end-to-end this session (toolchain already present)
- [x] `make test` PASS (backend + shared KMP + Android unit) — 16 Dec 2026 Europe/Dublin
- [x] `make verify` PASS — 16 Dec 2026 Europe/Dublin
- [x] `make smoke` PASS against synthetic Aurora (PostGIS + schedule APIs + honest journey status) — after smoke.sh continuation fix
- [x] `make validate-aurora-gtfs` PASS
- [x] `make validate-aurora-gtfsrt` PASS (auto-installs pinned `gtfs-realtime-bindings` when missing)
- [x] `make build-otp-graph-aurora` + `make smoke-otp` PASS when OTP profile is exercised
- [ ] `make down` cleans Compose services — **NOT RUN this session** (left PostGIS up for continued local testing); script is `docker compose down`

## B. CI gates (PR #4 / integration tip)

- [ ] backend `test` green on tip `abff2c7` — in progress on PR #4
- [ ] `android-and-shared` green on tip `abff2c7` — in progress on PR #4
- [ ] `ios` green on tip `abff2c7` (historical green on `82a1058` run 49830866156; **must reconfirm after FAV/JRN/OBS**) <!-- pragma: allowlist secret -->
- [x] `gitleaks` + `dependency-scan` green on tip `abff2c7` (PR #4 security workflow)
- [x] No required check disabled to force green

## C. Product surfaces (MVP)

- [x] Nearby stops (distance-sorted) from published schedule snapshot — smoke + ITs
- [x] Search + route detail + schedule departures (overnight >24:00 preserved) — smoke
- [x] Live departures merge (schedule + RT) with freshness/provenance — T2-RT on integration tip; synthetic only
- [x] Vehicle markers only when GPS present — never invent coordinates — RT adapter + Aurora no-GPS vehicle pack <!-- pragma: allowlist secret -->
- [x] Disruptions/alerts from RT when present — synthetic service_alerts pack
- [x] Journey plan returns real OTP legs or explicit NO_ROUTE/UNAVAILABLE — smoke: HTTP 503 UNAVAILABLE with OTP disabled; `make smoke-otp` PASS WALK+B1
- [ ] Favourites local-only on **both** apps — Android Room favourites exist (star toggles; **no Favourites tab**); iOS `FavouritesScreen` still uses ephemeral `LocalFavouritesStore` (SharedSdk Room facade unused)
- [x] Offline/empty/error/stale state views present on primary screens — Android CACHE + STALE nearby banners + shared StateViews; iOS empty/offline/error + RT stale banner; schedule CACHE/STALE not yet shared on iOS
- [ ] Live vehicles + disruptions/alerts product surfaces on both apps — iOS SwiftUI Live tab (T5-IOS-RT / PR #25); Android Compose still pending (T5-AND-RT)
- [x] Native Android Compose + SwiftUI UIs (not shared UI kits) for nearby/search/departures/route/journey/coverage

## D. Data provenance and Ireland coverage

- [x] `xx-aurora` labelled SYNTHETIC/DEMO <!-- pragma: allowlist secret -->; not claimed as live Ireland coverage
- [x] `config/regions/ie.yaml` documents NTA feeds with `enabledInLiveMode` off by default
- [x] Live NTA validation is opt-in, credentialed, quota-limited, reported honestly — **not enabled this run**
- [ ] Licence/attribution strings present; redistribution of bulk external data verified before commit — **HUMAN**: `licenseStatus: verify-before-publication` still required for NTA/Irish Rail/Luas
- [x] No hardcoded Ireland rules inside reusable modules — `xx-aurora` loads as non-IE region

## E. Security and ops

- [x] No production secrets in repo or CI logs — only local/dev defaults + empty `NTA_API_KEY=` in `.env.example`
- [x] Admin/feed-health endpoints gated; no public DB/OTP ports — `/v1/internal/feed-health` 404 unless `expose-feed-health-details`; Compose binds `127.0.0.1` only
- [x] Trusted local feed roots; SSRF/zip bounds for imports — hardened this PR (symlink reject + actual uncompressed zip bounds + regression tests)
- [x] Deployment compose documented; production deploy requires human approval (`infra/deployment/`)
- [x] Retention policy for historical vehicle observations — `vehicle_observation_history` (Flyway V4), default 14-day retention, purge-on-startup; public samples only; null GPS preserved

### E.1 Residual notes (not blockers for synthetic MVP)

- Actuator exposes `health,info,prometheus,metrics` without an auth filter. Acceptable while services bind to loopback; tighten before any non-loopback deploy.
- TLS: local smoke uses `http://127.0.0.1`. Production must terminate TLS at the edge; do not disable TLS checks in clients.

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
- Gaps: VoiceOver pass on device/simulator **NOT RUN** (Linux host; needs macOS CI / human). Dynamic Type stress not measured.

### Android (Compose — landing)

- Nearby/Coverage screens use Material 3 scaffold + explicit Loading/Empty/Error components.
- Demo copy labels synthetic coordinates; device GPS not assumed.
- Gaps: TalkBack pass and content-description audit on interactive rows **NOT RUN** this session (T5-AND polish still in flight).

## H. Human blockers

| Item | Why |
| --- | --- |
| `NTA_API_KEY` + provider quota/terms confirmation | Required before any live Ireland feed enablement |
| Licence / redistribution verification | `ie.yaml` feeds marked `verify-before-publication` |
| macOS CI reconfirm of `ios` job on tip including T5-IOS / K/N fixes | Linux cannot run `xcodebuild` |
| Production TLS + actuator lockdown | Before non-loopback deploy |
| Explicit approval | Merge to `main`, deploy, store publish |

## Evidence log (fill as gates pass)

| Gate | Command / URL | Result | Date (Europe/Dublin) |
| --- | --- | --- | --- |
| Integration tip base | `82a1058` (rebased from `284bf39` audit) | rebased | 16 Dec 2026 |
| `make test` | `make test` | PASS (backend + shared + Android unit) | 16 Dec 2026 |
| `make verify` | `make verify` | PASS (backend check + assembleDebug + verify-dev-environment) | 16 Dec 2026 |
| `make smoke` | `make smoke` | PASS (coverage/nearby/search/route/departures; journey 503 UNAVAILABLE) | 16 Dec 2026 |
| Aurora GTFS | `make validate-aurora-gtfs` | PASS | 16 Dec 2026 |
| Aurora GTFS-RT | `make validate-aurora-gtfsrt` | PASS (deps via `ensure-aurora-gtfsrt-deps`) | 16 Dec 2026 |
| OTP smoke | `make smoke-otp` | PASS WALK+B1 | 16 Dec 2026 |
| Feed-source security tests | `./gradlew :ingestion:test :realtime:test` (new unit tests) | PASS | 16 Dec 2026 |
| verify-dev-environment | `bash scripts/verify-dev-environment.sh` | PASS (via `make verify`) | 16 Dec 2026 |
| T5-IOS / T5-AND integrated | PR #15 / #17 | landed on tip | 16 Dec 2026 |
| iOS local `xcodebuild` | — | **NOT RUN** — Linux host; use macOS CI | 16 Dec 2026 |
| Live NTA | — | **NOT RUN** — intentionally disabled; no credentials used | 16 Dec 2026 |
| iOS macOS CI (historical) | https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 | success (reconfirm tip) | 16 Dec 2026 | <!-- pragma: allowlist secret -->
| Ops observability | docs/OPS_RUNBOOK.md + OpsObservabilityIT | landed #22 | 16 Dec 2026 |
| Vehicle history | Flyway V4 + VehicleHistoryIT + smoke LIVE vehicles/alerts | PASS | 16 Dec 2026 |
| JourneyPlanIT | ./gradlew :app:test --tests JourneyPlanIT | PASS (3) OTP-off UNAVAILABLE | 16 Dec 2026 |
