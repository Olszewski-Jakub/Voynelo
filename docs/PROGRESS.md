# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: integration base + T5-IOS-FAV branch `cursor/phase-5-ios-fav-886f`

## Integrated

- T1–T3 schedule/RT/OTP; T4-KMP + T4-JRN (#21) + T4-FAV (#20)
- T5-IOS / T5-AND native product surfaces
- Vehicle observation history (Flyway V4, 14-day retention)
- T6-QA (#19) feed bounds + smoke/deps hardening
- T6-OBS (#22): structured HTTP logs, readiness, Micrometer, OPS_RUNBOOK

## T5-IOS-FAV (this branch)

### Design

- iOS `SharedSdkIos.start` always passes `favouritesDatabaseBuilder()` (Room file under Documents).
- Swift `SharedSdkHost` + `DeviceFavouritesStore` observe/mutate via `FavouritesIosFacade`.
- `FavouritesScreen`, Nearby star toggles, Departures toolbar star all use `DeviceFavouritesStore`.
- Ephemeral `LocalFavouritesStore` removed. Coverage + Journey start through the same Room-backed host so a later `SharedSdk.start` does not drop persistence.
- Privacy: favourites never leave the device / no server sync.

### Verification

| Gate | Result |
| --- | --- |
| `./gradlew :shared:testDebugUnitTest --tests '*FavouritesRepositoryTest*'` | PASS |
| iOS xcodebuild / simulator | NOT RUN — Linux cannot compile iOS; macOS CI (`.github/workflows/ios.yml`) required |
| JourneyService + ExperimentalForeignApi on `DatabaseBuilder.ios.kt` | Preserved (pbx + OptIn untouched) |

## Verification (local, prior tip)

| Gate | Result |
| --- | --- |
| VehicleHistoryIT + GtfsRt* + feed-source + ops tests | PASS |
| `make smoke` | PASS — 1 LIVE vehicle, 1 LIVE alert, journey 503 UNAVAILABLE |
| Shared + Android after #20/#21 | PASS |

## Capability set (honest)

Implemented: coverage, favourites_local (Android Room + **iOS Room facade wired**), nearby_stops, search, departures,
journey_planning, live_vehicles, disruptions (local/synthetic RT only).
Live NTA polling remains disabled. `xx-aurora` is SYNTHETIC/DEMO only. <!-- pragma: allowlist secret -->
Android Favourites tab still out of scope (T5-AND-FAV).

## Next

1. Land T5-IOS-FAV into `cursor/mvp-integration-886f` after review/CI
2. Humans: licence / NTA key before live enablement; no merge to main
