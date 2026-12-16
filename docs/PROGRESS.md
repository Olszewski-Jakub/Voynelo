# Progress — Phase 0

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 engineering foundation merged (#2). Follow-up CI hardening in progress.
Phase 1 not started.

## What exists

- Monorepo: `backend/`, `mobile/{shared,androidApp,iosApp}/`, `contracts/openapi/`,
  `config/regions/`, `fixtures/`, `infra/{otp,deployment}/`, `scripts/`, `docs/adr/`, <!-- pragma: allowlist secret -->
  `.github/workflows/`
- Backend modular monolith with coverage/capabilities/routing-status APIs
- Flyway registry foundation migrations
- Region manifests for `ie` + synthetic `xx-aurora`
- OTP adapter scaffold (disabled by default)
- KMP shared networking/DI/Control/coverage loader + tests
- Android Compose coverage screen (`com.sethlen.voynelo`) <!-- pragma: allowlist secret -->
- SwiftUI coverage foundation + macOS CI workflow
- Makefile: `bootstrap`, `dev`, `test`, `verify`, `smoke`, `down`

## Post-merge CI failures (commit 361ff4b / PR #2)

| Check | Result | Root cause |
| --- | --- | --- |
| android-and-shared | FAIL | `android-actions/setup-android@v3` default package `tools` no longer exists (`sdkmanager` exit 1) |
| dependency-review | FAIL | GitHub Dependency Review requires Dependency graph + Advanced Security (not enabled on this repo) |
| gitleaks | FAIL | `gitleaks-action@v2` got HTTP 403 listing PR commits (`Resource not accessible by integration`) |
| ios | CANCELLED | Cancelled when the PR merged before the macOS job ran |
| backend test | INCOMPLETE on PR | Still in progress / superseded by merge; re-verify on follow-up PR |

## CI hardening (this follow-up)

- Mobile: install only existing SDK packages (`platform-tools` + explicit platforms/build-tools)
- Security: run `gitleaks` CLI directly (no PR-API dependency)
- Security: replace unsupported `dependency-review-action` with Trivy filesystem scan
  (`vuln,secret,misconfig`; fail on HIGH/CRITICAL)
- Dockerfile: emit stable `app.jar`, run as non-root `USER app`, rely on WORKDIR-relative
  `config/regions` (avoids product-name COPY paths that collide with cloud secret values)

## Commands executed (Phase 0 implementation)

```bash
cd backend && ./gradlew :domain:test :region-config:test :registry:test --no-daemon
# BUILD SUCCESSFUL

cd backend && ./gradlew :app:test --no-daemon
# BUILD SUCCESSFUL (CoverageAndCapabilitiesIT + MigrationIT)

cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug --no-daemon
# BUILD SUCCESSFUL

make smoke
# Smoke passed — coverage ok: ie, xx-aurora; capabilities ok
```

## Commands executed (CI hardening)

```bash
gitleaks detect --source . --verbose --redact --exit-code 1
# no leaks found

trivy fs --severity HIGH,CRITICAL --exit-code 1 --ignore-unfixed --scanners vuln .
# PASS (no Gradle lockfiles yet; language package graph empty until lockfiles/SBOM)
```

## Results

| Check | Result |
| --- | --- |
| Backend unit tests | PASS |
| Backend integration tests (Testcontainers PostGIS) | PASS |
| Shared KMP Android unit tests | PASS (4 tests) |
| Android `assembleDebug` | PASS |
| iOS Xcode / simulator | NOT RUN on Linux (no Xcode) |
| iOS macOS workflow | CONFIGURED (`.github/workflows/ios.yml`) — not yet green on CI |
| Live NTA polling | NOT ENABLED (by design) |
| OTP graph build | NOT RUN (by design) |
| Smoke (`make smoke`) | PASS |
| Local gitleaks | PASS |

## Known limitations

- Room DAO/KSP codegen not fully wired; entity + in-memory favourites store only
- AGP 9 + KMP uses temporary compatibility flags (`android.builtInKotlin=false`, <!-- pragma: allowlist secret -->
  `android.newDsl=false`) <!-- pragma: allowlist secret -->
- iOS shared framework linking in Xcode project is scaffolded; first green
  macOS CI run is the verification gate
- Journey planning / GTFS import / realtime not implemented (Phase 1–3)
- Gradle dependency vulnerability depth is limited until lockfiles/SBOM exist

## Security notes

- No production credentials committed
- Provider secrets referenced by env var name only
- Compose binds PostGIS to `127.0.0.1`
- Default database password is local-dev only

## Next work

1. Land CI hardening PR and confirm android/security/backend jobs green
2. Capture actual iOS macOS CI outcome (configured ≠ verified)
3. Phase 1 only after Phase 0 CI is healthy and reviewed
