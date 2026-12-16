# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- Phase 0 baseline + iOS runner/concurrency/scheme XML
- T1-GTFS / T1-REG / T1-ING schedule stack (`cb06858`) — `./gradlew test` PASS after merge
- T2 synthetic GTFS-RT packs — `make validate-aurora-gtfsrt` PASS <!-- pragma: allowlist secret -->
- iOS Swift `KotlinException`→`NSError` bridge + arm64 CI staging (from PR #11)

## In flight

- T3-OTP PR #10 (rebased) — need graph smoke before integrate
- T2-RT adapter specialist launched
- T4-KMP nearby clients: PR from `cursor/phase-4-kmp-nearby-886f`
- iOS CI awaiting green on Swift bridge fix

## Next

1. Land PR #11 code on integration (this merge)
2. OTP smoke → integrate
3. RT adapter PRs
4. Integrate T4-KMP; T5-AND rebases onto shared schedule APIs
5. Android/iOS product UI, ops, QA

## T4-KMP — shared schedule clients (this PR)

Branch: `cursor/phase-4-kmp-nearby-886f` → `cursor/mvp-integration-886f`

### Scope completed

- Ktor clients + kotlinx.serialization models for `/v1/stops/nearby`, `/v1/search`,
  `/v1/routes/{provider}/{feed}/{id}`, `/v1/stops/.../departures` (OpenAPI 1.2.0 shapes)
- Use cases: `GetNearbyStopsUseCase`, `GetStopDeparturesUseCase`, `SearchScheduleUseCase`,
  `GetRouteDetailUseCase`
- Control-compatible `Nearby` / `Departures` controllers + loaders for native ViewModels
- Koin wiring via `sharedModule` / `SharedSdk` accessors (no provider keys in binaries)
- Typed `AppError` (+ `NotFound`, `Offline`); no Ireland-hardcoded providers
- Offline cache: `InMemoryScheduleCache` for last-fetched nearby + departures; Room entity
  stubs reserved (`ScheduleCacheEntities`) — Room DAO/KSP follow-up
- Shared unit tests with MockEngine OpenAPI-shaped JSON (incl. overnight `25:15:00`)
- Light Android wiring: `NearbyScreen` + nav from coverage using SYNTHETIC demo coords <!-- pragma: allowlist secret -->
  (Aurora College Green canvas); T5-AND owns Compose polish / real location

### Commands / results

```bash
cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:assembleDebug --no-daemon
# BUILD SUCCESSFUL in 2m 7s — assembleDebug OK
cd mobile && ./gradlew :shared:testDebugUnitTest --no-daemon
# BUILD SUCCESSFUL — 13 tests, 0 failures (CoverageRepositoryTest + ScheduleRepositoryTest)
```

### Acceptance checklist

| Criterion | Status |
| --- | --- |
| `:shared` tests PASS | YES (13 tests, 0 failures) |
| Android still compiles | YES (`:androidApp:assembleDebug`) |
| Clear API surface for native UIs | YES (`SharedSdk` + Control controllers) |
| No live/invented data | YES (demo base URL + synthetic fixtures) | <!-- pragma: allowlist secret -->
| No backend rewrites | YES |

### Known limitations / follow-up

- Room KMP persistence for schedule cache not wired (in-memory only)
- Android nearby uses fixed demo lat/lon — not device GPS (T5-AND) <!-- pragma: allowlist secret -->
- Journey planning / live viewport use cases deferred to later Phase 4 slices
