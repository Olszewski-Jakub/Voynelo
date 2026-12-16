# Progress — Phase 0

Updated: 16 December 2026 (Europe/Dublin)

## Milestone

Phase 0 engineering foundation — implementation complete pending PR review.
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

## Commands executed (this run)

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

## Results

| Check | Result |
| --- | --- |
| Backend unit tests | PASS |
| Backend integration tests (Testcontainers PostGIS) | PASS |
| Shared KMP Android unit tests | PASS (4 tests) |
| Android `assembleDebug` | PASS |
| iOS Xcode / simulator | NOT RUN on Linux (no Xcode) |
| iOS macOS workflow | CONFIGURED (`.github/workflows/ios.yml`) — awaiting CI run |
| Live NTA polling | NOT ENABLED (by design) |
| OTP graph build | NOT RUN (by design) |
| Smoke (`make smoke`) | PASS |

## Known limitations

- Room DAO/KSP codegen not fully wired; entity + in-memory favourites store only
- AGP 9 + KMP uses temporary compatibility flags (`android.builtInKotlin=false`, <!-- pragma: allowlist secret -->
  `android.newDsl=false`) <!-- pragma: allowlist secret -->
- iOS shared framework linking in Xcode project is scaffolded; first green
  macOS CI run is the verification gate
- Journey planning / GTFS import / realtime not implemented (Phase 1–3)

## Security notes

- No production credentials committed
- Provider secrets referenced by env var name only
- Compose binds PostGIS to `127.0.0.1`
- Default fixture password is local-dev only <!-- pragma: allowlist secret -->

## Next work (Phase 1)

Feed registry validation hardening, synthetic GTFS import, PostGIS stop/search
endpoints — only after Phase 0 PR review.
