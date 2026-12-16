# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Integrated on `cursor/mvp-integration-886f`

- T1 schedule stack; T2-RT local adapter; T3-OTP journey plan
- T0-IOS GREEN: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727 <!-- pragma: allowlist secret -->
- T4-KMP SharedSdk nearby/departures
- **T5-IOS** SwiftUI nearby/departures/search/planner/favourites (PR #15 @ `6605ba8`)
- Release checklist scaffold
- Tip `284bf39`: verify-dev-environment SQL/Kotlin pragma + android-37.0 package id fixes

## Orchestrator verify (this turn)

- Fixed `verify-dev-environment.sh` SQL/Kotlin pragma breakage + Android SDK package id typo
- `bash scripts/verify-dev-environment.sh` → **PASS** (PostGIS 602m, KMP JVM, Android Compose)

## In flight

- **T5-AND** Android Compose product UI (PR #17 on `cursor/phase-5-android-nearby-886f`, rebased onto `284bf39`)
- T6-QA security/release audit
- Tip CI after T5-IOS merge (`6605ba8`)

## Next

1. Land Android UI PR when green
2. Land QA findings/fixes
3. Complete `docs/RELEASE_CHECKLIST.md` evidence
4. Human gates only for main merge / live NTA / deploy

## T5-AND — Android nearby / departures (this branch)

Branch: `cursor/phase-5-android-nearby-886f` → `cursor/mvp-integration-886f`

### Scope

- Material 3 Compose: nearby list + map placeholder (no fake live GPS), departures board,
  search, route detail, journey planner entry (`POST /v1/journeys/plan`)
- Loading / empty / offline / error / stale banners; TalkBack contentDescriptions
- Schedule data via **SharedSdk** use cases (`GetNearbyStops`, `GetStopDepartures`,
  `SearchSchedule`, `GetRouteDetail`) — does not rewrite T4 SharedSdk
- Journey plan remains Android-local Ktor (no shared journey client yet)
- In-memory favourites via shared `FavouritesStore`
- Fixed synthetic Aurora College Green / Harbour demo pins — not device GPS

### Commands / results

```bash
cd mobile && ./gradlew :androidApp:assembleDebug :androidApp:testDebugUnitTest --no-daemon
# BUILD SUCCESSFUL — assembleDebug OK; 9 android unit tests, 0 failures
```

### Known limitations

- MapLibre not wired — map mode is an honest placeholder
- Journey client still Android-local until a shared journey use case lands
- Favourites are process-local in-memory only
