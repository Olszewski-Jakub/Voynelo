# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 **complete and merged** (#1 environment, #2 engineering foundation,
#3 CI hardening). Phase 1 wave 1 on `cursor/mvp-integration-886f`:
T1-REG and GTFS-RT fixtures are integrated; **T1-ING is integrating**. <!-- pragma: allowlist secret -->

Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`

See also: `docs/MVP_GOAL.md`, `docs/AGENT_TASKS.md`.

## Integration merge in progress (T1-ING → integration)

Combining `origin/cursor/phase-1-gtfs-ingestion-886f` into `cursor/mvp-integration-886f`,
which already contains T1-REG (attribution / feed-health) and Phase 2 GTFS-RT fixture packs. <!-- pragma: allowlist secret -->
Conflict resolution keeps both sides: registry health properties + schedule import/APIs.

OpenAPI contract version after resolve: `1.2.0-phase1-schedule`
(coverage, capabilities, feed-health, routing status, nearby/search/routes/departures).

Post-merge verification on the combined tree is **NOT RUN** in this conflict-resolution
step (orchestrator will commit and verify).

## T1-REG (integrated: `cursor/phase-1-registry-health-886f`)

### Scope completed

- Hardened `RegionManifestValidator`: HTTPS/file URL rules, `secretEnv` naming,
  realtime `staticFeedRef` + `proposedMaxAgeSeconds`, refresh/maxAge bounds,
  overlap live-mode precedence, required attribution/licenseStatus for enabled
  providers.
- Coverage + capabilities APIs surface attribution, `licenseStatus`, feed-level
  `liveVerification`, and honest `liveFeedsVerified` (false until verified live). <!-- pragma: allowlist secret -->
- `FeedImportStatusReporter` / `FeedHealthQuery` hooks; JDBC `FeedHealthService`
  with Micrometer counters/gauges; local-only `/v1/internal/feed-health`.
- Startup sync marks feeds `DISABLED` when live polling is inactive.
- ADR `docs/adr/0010-registry-health-and-attribution.md`.

### Commands / results (reported on T1-REG branch before integrate)

```bash
cd backend && ./gradlew :region-config:test :registry:test :persistence:test :api:test :app:test
# BUILD SUCCESSFUL — 27 tests, 0 failures (region-config 15, registry 3, app 9)
```

### Acceptance checklist

| Criterion | Status |
| --- | --- |
| Invalid manifests fail loudly in unit tests | YES |
| `ie.yaml` live-disabled; aurora synthetic enabled for demo | YES (unchanged manifests) |
| Attribution visible in API responses | YES (`/v1/coverage`, `/v1/capabilities`) |
| Health/readiness green when live polling disabled | YES (`/actuator/health`) |
| No ingestion/mobile/iOS edits | YES |

### Known limitations

- Health rows stay DISABLED/UNKNOWN until import reporters call in (T1-ING should wire `FeedImportStatusReporter`).
- Live NTA still unverified; licence strings are config metadata only.
- `/v1/internal/feed-health` must stay off outside local/dev.

## T1-ING — GTFS schedule ingestion + schedule APIs (integrating)

Branch: `cursor/phase-1-gtfs-ingestion-886f` → `cursor/mvp-integration-886f`

### Delivered on specialist branch

- Module `backend/ingestion` (parser, trusted local zip/dir source, atomic snapshot importer, schedule queries)
- Flyway `V3__gtfs_schedule.sql` (snapshots, agencies, stops+geography, routes, trips, stop_times, calendar, calendar_dates, shapes)
- REST: `GET /v1/stops/nearby`, `GET /v1/search`, `GET /v1/routes/{provider}/{feed}/{id}`, `GET /v1/stops/.../departures`
- Startup import discovers registry `file:` GTFS_SCHEDULE feeds (Aurora zip after T1-GTFS integrate)
- OpenAPI schedule paths; smoke extended; ADR 0009
- ITs: Testcontainers PostGIS + synthetic Aurora zip (overnight `25:15:00`, DST bridge `20260328`)  # pragma: allowlist secret

### Commands / results (reported on T1-ING branch before integrate)

```bash
cd backend && ./gradlew :ingestion:test :domain:test :app:test --no-daemon
# BUILD SUCCESSFUL

make smoke
# coverage ok; nearby ok (Aurora College Green); search B1; overnight 25:15:00 preserved
```

Consumes T1-GTFS pack under the synthetic aurora dist tree
(sha256 `a864261f774804a73c60e8ca64d3109268a720c8fe232063836ae2c9c49506c1`) without rewriting pack files.

### Handover / non-goals

- Does **not** rewrite T1-GTFS pack files; consumes `aurora-gtfs.zip` as published on integration
- No GTFS-RT / live polling ingestion (RT **fixtures** already on integration from Phase 2 pack work) <!-- pragma: allowlist secret -->
- Registry health metrics remain from T1-REG; keep `expose-feed-health-details` alongside `schedule-import`

## Phase 2 GTFS-RT fixtures (integrated) <!-- pragma: allowlist secret -->

Synthetic Aurora GTFS-RT protobuf packs are on the integration branch for later realtime work.
Fixtures only — no live polling and no claim that RT ingestion is implemented. <!-- pragma: allowlist secret -->

## Verified baseline (Phase 0 on `main`)

- Synthetic GTFS for `xx-aurora` complete; schedule ingest arriving via T1-ING integrate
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

**Live CI:** run [49821363346](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49821363346) <!-- pragma: allowlist secret -->
got a real `macos-latest` runner; steps through "Show runner and Xcode" succeeded, then
**cancelled** mid Kotlin/Native compile when an integrate push hit cancel-in-progress on.
Same pattern on sibling run [49821741328](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49821741328). <!-- pragma: allowlist secret -->

**Fix (orchestrator):** `.github/workflows/ios.yml` now leaves in-progress macOS jobs running
so long builds are not killed by every integration push.

## T1-GTFS — synthetic Aurora GTFS pack (integrated)

Branch: `cursor/phase-1-synthetic-gtfs-886f` → integrated into `cursor/mvp-integration-886f`

### Delivered

- Complete labelled SYNTHETIC/DEMO GTFS tables under the synthetic aurora gtfs tree:
  `agency`, `stops`, `routes`, `trips`, `stop_times`, `calendar`, `calendar_dates`,
  `shapes`, `feed_info`
- Modes: bus (`route_type=3`) + tram (`route_type=0`)
- Overnight times on trip `aurora:bus1:owl:out` (`25:15:00`)
- DST/calendar bridge on `20260328` documented in pack README
- Stops near College Green–style bbox; `LICENCE.md` states not NTA data
- Tiny OSM notes only — no download
- No GTFS-RT protobuf in this task (Phase 2 fixtures landed separately); no live NTA URLs enabled <!-- pragma: allowlist secret -->

### Commands run (Europe/Dublin session)

```bash
make validate-aurora-gtfs
# PASS  required tables present
# PASS  agencies=1 stops=5 routes=2 trips=7
# PASS  stop_times=22 shapes=20 calendar_dates=3
# PASS  referential integrity + overnight times + DST bridge row

make pack-aurora-gtfs
# Packed synthetic aurora dist zip (2549 bytes)
# sha256 a864261f774804a73c60e8ca64d3109268a720c8fe232063836ae2c9c49506c1

# Determinism: second pack produced identical sha256
# Negative check: injected broken stop_id → validator exited non-zero, then restored
```

### Known limitations (T1-GTFS)

- No OSM binary extract committed (sizes documented only)
- Live coverage: none claimed

## Orchestrator checkpoint (Europe/Dublin)

- T1-GTFS integrated @ `9f0c23e`; `xx-aurora` schedule URL points at the packed Aurora zip
- T1-REG integrated; Phase 2 GTFS-RT fixtures integrated <!-- pragma: allowlist secret -->
- T1-ING merge conflict resolution in progress on `cursor/mvp-integration-886f`
- T3-OTP specialist: `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39`
- Active after this integrate: finish T1-ING verify, T0-IOS, T3-OTP

## Next work

1. Complete T1-ING integrate commit; run `make test` / `make smoke` on combined tree (NOT RUN here)
2. Wire T1-ING import path to call `FeedImportStatusReporter` where appropriate
3. Review T3-OTP tiny graph when ready; keep iOS CI to green or honest blocker
4. Phase 2 realtime ingestion once schedule APIs + import are green on integration (fixtures already present) <!-- pragma: allowlist secret -->
