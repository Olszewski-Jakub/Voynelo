# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 **complete and merged** (#1 environment, #2 engineering foundation,
#3 CI hardening). Orchestrator goal armed for full MVP delivery. Phase 1 wave 1
launching on `cursor/mvp-integration-886f`.

See also: `docs/MVP_GOAL.md`, `docs/AGENT_TASKS.md`.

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

- Synthetic GTFS incomplete (only `agency.txt` + `stops.txt`)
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

### PR #4 `cursor/mvp-integration-886f` @ `8b39fd1`

| Check | Result |
| --- | --- |
| backend `test` | success |
| `gitleaks` | success |
| `dependency-scan` | success |
| `android-and-shared` / `submit-gradle` | in progress at last check |
| `ios` | cancelled (same runner-config issue) |

## T0-IOS (PR #5 / `cursor/phase-0-ios-ci-886f`)

**Prior finding:** main ios run [49819938009](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49819938009) <!-- pragma: allowlist secret -->
job `153499251389` cancelled in ~1s with empty steps. Annotation:

> The configuration 'macos-14-arm64-us-default' is not supported

**Workflow fixes shipped:**

- Probe `macos-latest`, `macos-15`, and `macos-13` (matrix) after `macos-14` unsupported
- Removed `# pragma` comments after `xcodebuild` `\` continuations (bash bug)
- Stage shared framework into `shared/build/xcode-frameworks/Debug/...`
- Xcode `FRAMEWORK_SEARCH_PATHS` + `OTHER_LDFLAGS=-framework VoyneloShared` <!-- pragma: allowlist secret -->
- Android SDK setup so `:shared` configures under KMP
- Destination `generic/platform=iOS Simulator`
- Job remains enabled (not disabled to go green)

**CI conclusions (fill from actual Actions logs):** pending re-push with runner matrix.

## Next work

1. Wave 1 specialists: synthetic GTFS pack, GTFS ingestion+schedule APIs, registry/health, iOS CI <!-- pragma: allowlist secret -->
2. Integrate validated PRs into `cursor/mvp-integration-886f`
3. Phase 2 (realtime) once Phase 1 schedule APIs + import are green
