# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 **complete and merged** (#1 environment, #2 engineering foundation,
#3 CI hardening). Phase 1 wave 1 in progress on `cursor/mvp-integration-886f`.

See also: `docs/MVP_GOAL.md`, `docs/AGENT_TASKS.md`.

## T1-REG (this branch: `cursor/phase-1-registry-health-886f`)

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

### Commands / results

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

- No GTFS import yet (T1-ING); health rows stay DISABLED/UNKNOWN until reporter calls.
- Live NTA still unverified; licence strings are config metadata only.
- `/v1/internal/feed-health` must stay off outside local/dev.

## Verified baseline (Phase 0 on `main`)

- Synthetic GTFS for `xx-aurora` complete (`fixtures/synthetic/aurora/`); schedule ingest still open (T1-ING) <!-- pragma: allowlist secret -->
- No GTFS import / nearby / departures / journeys yet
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

**Scheme load:** orchestrator @ `381b151` rewrote `Voynelo.xcscheme` with valid XML comments. <!-- pragma: allowlist secret -->

**Post-scheme Xcode attempt:** run
[49823488201](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49823488201) <!-- pragma: allowlist secret -->
on head `aae509b` — **failure** (exit 65) after K/N link + framework staging succeeded.

Log:

> `CoverageService.swift:22:51: error: 'KotlinException' is not convertible to 'any Error'` <!-- pragma: allowlist secret -->

Also warned: search path `xcode-frameworks/Debug/iphonesimulator26.5` not found (SDK_NAME is versioned).

**Follow-up (this branch):** wrap Kotlin callback errors as `NSError`; stage framework under versioned
`iphonesimulator${SDK_VER}`; build with `EXCLUDED_ARCHS=x86_64` / `ONLY_ACTIVE_ARCH=YES` because the
shared framework is `iosSimulatorArm64`-only.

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

## Orchestrator checkpoint (Europe/Dublin)

- T1-GTFS integrated @ `9f0c23e`; `xx-aurora` schedule URL points at the packed Aurora zip under the synthetic aurora dist tree <!-- pragma: allowlist secret -->
- T3-OTP specialist launched: `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39`
- Active: T1-ING, T1-REG, T0-IOS, T3-OTP (4/4)

## Next work

1. Integrate T1-REG into `cursor/mvp-integration-886f` after review; T1-ING should call `FeedImportStatusReporter`
2. Review T3-OTP tiny graph when ready; keep iOS CI to green or honest blocker
3. Phase 2 (realtime) once Phase 1 schedule APIs + import are green
