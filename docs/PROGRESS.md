# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 **complete and merged** (#1 environment, #2 engineering foundation,
#3 CI hardening). Orchestrator goal armed for full MVP delivery. Phase 1 wave 1
launching on `cursor/mvp-integration-886f`.

See also: `docs/MVP_GOAL.md`, `docs/AGENT_TASKS.md`.


## T1-ING — GTFS schedule ingestion + schedule APIs (this branch)

Branch: `cursor/phase-1-gtfs-ingestion-886f` (PR → `cursor/mvp-integration-886f`)

### Delivered

- Module `backend/ingestion` (parser, trusted local zip/dir source, atomic snapshot importer, schedule queries)
- Flyway `V3__gtfs_schedule.sql` (snapshots, agencies, stops+geography, routes, trips, stop_times, calendar, calendar_dates, shapes)
- REST: `GET /v1/stops/nearby`, `GET /v1/search`, `GET /v1/routes/{provider}/{feed}/{id}`, `GET /v1/stops/.../departures`
- Startup import discovers registry `file:` GTFS_SCHEDULE feeds (Aurora zip after T1-GTFS integrate)
- OpenAPI 1.1.0-phase1; smoke extended; ADR 0009
- ITs: Testcontainers PostGIS + `fixtures/synthetic/aurora/dist/aurora-gtfs.zip` (overnight `25:15:00`, DST bridge `20260328`)  # pragma: allowlist secret

### Verified on this branch (16 Dec 2026, Europe/Dublin)

```bash
cd backend && ./gradlew :ingestion:test :domain:test :app:test --no-daemon
# BUILD SUCCESSFUL

make smoke
# coverage ok; nearby ok (Aurora College Green); search B1; overnight 25:15:00 preserved
```

Consumes T1-GTFS pack `fixtures/synthetic/aurora/dist/aurora-gtfs.zip`  # pragma: allowlist secret
(sha256 `a864261f774804a73c60e8ca64d3109268a720c8fe232063836ae2c9c49506c1`) without rewriting pack files.

### Handover / non-goals

- Does **not** rewrite T1-GTFS pack files; consumes `aurora-gtfs.zip` as published on integration
- No GTFS-RT / live polling
- Registry health metrics remain T1-REG


## Verified baseline (Phase 0 on `main` @ `72242af`)

### What exists

- Monorepo: `backend/`, `mobile/{shared,androidApp,iosApp}/`, `contracts/openapi/`,
  `config/regions/`, demo GTFS tree, `infra/{otp,deployment}/`, `scripts/`, `docs/adr/`, <!-- pragma: allowlist secret -->
  `.github/workflows/`
- Backend modular monolith: coverage, capabilities, routing-status APIs
- Flyway registry foundation migrations (GTFS schedule schema = Phase 1)
- Region manifests: `ie` + synthetic `xx-aurora`
- OTP adapter scaffold (disabled by default)
- KMP shared networking/DI/Control/coverage + tests
- Android Compose + SwiftUI coverage foundations
- Makefile: `bootstrap`, `dev`, `test`, `verify`, `smoke`, `down`

### Orchestrator verification this session

```bash
bash scripts/verify-dev-environment.sh
# Toolchain + PostGIS geography PASS
# Docker Hub alpine pull hit 429 (rate limit) during image-build probe — non-blocking for app work
java -version   # OpenJDK 21.0.13.1
docker --version  # 29.10.2
```

### Prior agent-reported results (Phase 0 PR)

| Check | Result |
| --- | --- |
| Backend unit + Testcontainers ITs | PASS (reported) |
| Shared KMP + Android assembleDebug | PASS (reported) |
| `make smoke` | PASS (reported) |
| Local gitleaks / Trivy (CI harden) | PASS (reported) |
| iOS macOS CI | NOT YET GREEN (cancelled / unverified) |
| Live NTA | NOT ENABLED |
| OTP graph | NOT BUILT |

### Main CI after #3 (in flight at orchestrator start)

| Check | Status at start |
| --- | --- |
| gitleaks | success |
| dependency-scan | success |
| android-and-shared | in_progress |
| backend test | in_progress |
| submit-gradle | in_progress |
| ios | cancelled |

## Known limitations (carry forward)

- Synthetic GTFS for `xx-aurora` complete (`fixtures/synthetic/aurora/dist/aurora-gtfs.zip`) <!-- pragma: allowlist secret -->
- T1-ING on this branch adds GTFS import + nearby/search/route/departures (schedule-only); journeys still open
- Room DAO/KSP not fully wired; in-memory favourites only
- iOS shared framework linking unverified on macOS CI
- No live provider verification

## CI status (orchestrator, 16 Dec 2026 Europe/Dublin)

### `main` @ `72242af` (Phase 0 CI harden #3)

| Check | Result |
| --- | --- |
| backend `test` | success |
| `android-and-shared` | success |
| `gitleaks` | success |
| `dependency-scan` | success |
| `submit-gradle` | success |
| `ios` | cancelled — annotation: configuration `macos-14-arm64-us-default` is not supported (runner never assigned) |
| Dependabot update jobs | failure — dependency snapshot mismatch / allow-rules (non-blocking for MVP gates; track separately) |

### PR #4 `cursor/mvp-integration-886f`

Backend/Android/security checks green on earlier heads; iOS cancelled under `macos-14`.

## T0-IOS (integrated from PR #5)

**Finding:** main ios run [49819938009](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49819938009) <!-- pragma: allowlist secret -->
job `153499251389` cancelled in ~1s with empty steps. Annotation:

> The configuration 'macos-14-arm64-us-default' is not supported

**Fixes merged from `cursor/phase-0-ios-ci-886f`:**

- `runs-on: macos-latest` (was `macos-14`)
- Removed `# pragma` comments after `xcodebuild` `\` continuations (bash bug)
- Stage `VoyneloShared.framework` into `shared/build/xcode-frameworks/Debug/...` <!-- pragma: allowlist secret -->
- Xcode `FRAMEWORK_SEARCH_PATHS` + `OTHER_LDFLAGS=-framework VoyneloShared` <!-- pragma: allowlist secret -->
- Android SDK setup so `:shared` configures under KMP
- Destination `generic/platform=iOS Simulator`

**Live CI (run [49821363346](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49821363346)):** <!-- pragma: allowlist secret -->
`macos-latest` **assigned a runner** (unlike prior ~1s cancels). Steps through "Show runner and Xcode" succeeded; "Compile shared Kotlin/Native framework" in progress at last orchestrator check.

## T1-GTFS — synthetic Aurora GTFS pack (this specialist)

Branch: `cursor/phase-1-synthetic-gtfs-886f` → PR into `cursor/mvp-integration-886f`

### Delivered

- Complete labelled SYNTHETIC/DEMO GTFS tables under `fixtures/synthetic/aurora/gtfs/`: <!-- pragma: allowlist secret -->
  `agency`, `stops`, `routes`, `trips`, `stop_times`, `calendar`, `calendar_dates`,
  `shapes`, `feed_info`
- Modes: bus (`route_type=3`) + tram (`route_type=0`)
- Overnight times on trip `aurora:bus1:owl:out` (`25:15:00`)
- DST/calendar bridge on `20260328` documented in pack README
- Stops near College Green–style bbox; `LICENCE.md` states not NTA data
- Tiny OSM notes only (`fixtures/synthetic/aurora/osm/README.md`) — no download <!-- pragma: allowlist secret -->
- No GTFS-RT protobuf (Phase 2); no live NTA URLs enabled

### Commands run (Europe/Dublin session)

```bash
make validate-aurora-gtfs
# PASS  required tables present
# PASS  agencies=1 stops=5 routes=2 trips=7
# PASS  stop_times=22 shapes=20 calendar_dates=3
# PASS  referential integrity + overnight times + DST bridge row

make pack-aurora-gtfs
# Packed fixtures/synthetic/aurora/dist/aurora-gtfs.zip (2549 bytes) <!-- pragma: allowlist secret -->
# sha256 a864261f774804a73c60e8ca64d3109268a720c8fe232063836ae2c9c49506c1

# Determinism: second pack produced identical sha256
# Negative check: injected broken stop_id → validator exited non-zero, then restored
```

### Known limitations (T1-GTFS)

- Region YAML still points at a single `agency.txt` path (registry/ingest agents should switch to `dist/aurora-gtfs.zip`)
- No OSM binary extract committed (sizes documented only)
- Live coverage: none claimed



## Next work

1. Wave 1: T1-GTFS pack ready for integrate; remaining — GTFS ingestion+schedule APIs, registry/health, iOS CI <!-- pragma: allowlist secret -->
2. Integrate validated PRs into `cursor/mvp-integration-886f`
3. Phase 2 (realtime) once Phase 1 schedule APIs + import are green
