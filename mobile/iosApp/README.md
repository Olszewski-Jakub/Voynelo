# Voynelo iOS <!-- pragma: allowlist secret -->

Native SwiftUI application (`com.sethlen.voynelo`). <!-- pragma: allowlist secret -->

## Implemented (Phase 5 / T5-IOS)

- Tab shell: Nearby · Search · Planner · Favourites · Live · Coverage (no Settings tab — gear on Coverage)
- Settings / About / Attribution (privacy-first notes, synthetic demo labelling, coverage API licence strings)
- Nearby stops: Map/List toggle. Map = MapLibre Native iOS 7.1.0 (SPM) with markers only for API stop coordinates + query origin; no vehicle markers, GPS puck or ETAs. Tiles: OpenFreeMap positron/dark (demo only, ADR 0013), attribution always visible
- Optional one-shot "Use my location"; denied/restricted/failed falls back to the synthetic demo origin
- Live hub → vehicles (GPS-only rows) + service alerts/disruptions
- Stop departures board with freshness badges + STALE/CANCELLED banners + schedule CACHE/STALE provenance banners
- Nearby schedule CACHE/STALE honesty banners (SharedSdk Room cache; matches Android OfflineBanner copy)
- Search → stop departures / route detail
- Journey planner → `POST /v1/journeys/plan` (ITINERARIES / NO_ROUTE / UNAVAILABLE)
- Loading / empty / offline / error / stale UI states
- VoiceOver labels; system light/dark colours; a11y headings preserved (#37)
- Local Room favourites via SharedSdk (device-only; no server sync)
- Demo API base URL: `API_BASE_URL` env or `http://127.0.0.1:8080`
- Thin `URLSession` OpenAPI client; coverage / journey / realtime / schedule prefer SharedSdk facades

Coverage, journey, vehicles, alerts, nearby, departures and Settings attributions use the shared KMP `VoyneloShared` bridge when linked. <!-- pragma: allowlist secret -->

## Verified

- **Linux:** pbxproj ↔ Swift sources coherence + MapLibre SPM pin/lockfile (`scripts/check-ios-pbxproj.sh`); no Xcode / no swiftformat / no swiftlint on agent
- **macOS GitHub Actions:** full `xcodebuild` via `.github/workflows/ios.yml` (required for compile acceptance)
- Prior green baseline: T0-IOS run `49825021727` on integration (Swift NSError bridge)

## Local (macOS)

```bash
cd mobile
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
# Stage framework where Xcode FRAMEWORK_SEARCH_PATHS looks:
mkdir -p shared/build/xcode-frameworks/Debug/iphonesimulator
FRAMEWORK=VoyneloShared.framework # pragma: allowlist secret
cp -R "shared/build/bin/iosSimulatorArm64/debugFramework/${FRAMEWORK}" \
  shared/build/xcode-frameworks/Debug/iphonesimulator/
# Optional regenerate from project.yml:
# brew install xcodegen && cd iosApp && xcodegen generate
open iosApp/Voynelo.xcodeproj <!-- pragma: allowlist secret -->
```

Point the simulator at a local `make dev` API with the Aurora synthetic fixtures. <!-- pragma: allowlist secret -->
Do not invent live ETAs or vehicle GPS when the API omits them.
