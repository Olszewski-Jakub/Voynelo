# Voynelo iOS <!-- pragma: allowlist secret -->

Native SwiftUI application (`com.sethlen.[REDACTED]`). <!-- pragma: allowlist secret -->

## Implemented (Phase 5 / T5-IOS)

- Tab shell: Nearby · Search · Planner · Favourites · Live · Coverage (no Settings tab — gear on Coverage)
- Settings / About / Attribution (privacy-first notes, synthetic demo labelling, coverage API licence strings)
- Nearby stops: Map/List toggle. Map currently MapLibre Native iOS 7.1.0 (SPM); markers only for API stop coordinates + query origin; no vehicle markers, GPS puck or invented ETAs. Migration to Apple Maps (MapKit) is in progress on the integration branch
- Optional one-shot "Use my location"; denied/restricted/failed falls back to the synthetic demo origin <!-- pragma: allowlist secret -->
- Live hub → vehicles (GPS-only rows) + service alerts/disruptions
- Stop departures board with freshness badges + STALE/CANCELLED banners + schedule CACHE/STALE provenance banners
- Nearby schedule CACHE/STALE honesty banners (SharedSdk Room cache; matches Android OfflineBanner copy)
- Search → stop departures / route detail
- Journey planner → `POST /v1/journeys/plan` (ITINERARIES / NO_ROUTE / UNAVAILABLE)
- Loading / empty / offline / error / stale UI states
- VoiceOver labels; system light/dark colours; a11y headings preserved (#37)
- Local Room favourites via SharedSdk (device-only; no server sync)
- Demo API base URL: `API_BASE_URL` env or `http://127.0.0.1:8080` (simulator → host loopback) <!-- pragma: allowlist secret -->
- Thin `URLSession` OpenAPI client; coverage / journey / realtime / schedule prefer SharedSdk facades <!-- pragma: allowlist secret -->

Coverage, journey, vehicles, alerts, nearby, departures and Settings attributions use the shared KMP `VoyneloShared` bridge when linked. <!-- pragma: allowlist secret -->

## Verified

- **Linux:** pbxproj ↔ Swift sources coherence + MapLibre SPM pin/lockfile (`scripts/check-ios-pbxproj.sh`); no Xcode / no swiftformat / no swiftlint on agent
- **macOS GitHub Actions:** full `xcodebuild` via `.github/workflows/ios.yml` (required for compile acceptance)
- Prior green baseline: T0-IOS run `49825021727` on integration (Swift NSError bridge)

## Local (macOS)

Xcode runs a **Stage VoyneloShared** pre-build script that links the KMP framework (if missing) and copies it into both unversioned and SDK-versioned search paths (`iphonesimulator` and `iphonesimulatorYY.Y`). That fixes `ld: framework 'VoyneloShared' not found` when `$(SDK_NAME)` expands to a versioned SDK. <!-- pragma: allowlist secret -->

```bash
# 1) Backend stack (PostGIS + API) from repo root
cp -n .env.example .env   # fill DB_PASSWORD if empty
make bootstrap
docker compose up -d --build api   # or: make stack
# API: http://127.0.0.1:8080/actuator/health

# 2) Open iOS (script stages the framework on first build)
cd mobile/iosApp
open Voynelo.xcodeproj   # pragma: allowlist secret
# Product → Destination → iPhone Simulator → Run
```

Manual framework stage (CI / debugging):

```bash
cd mobile
./iosApp/scripts/stage-shared-framework.sh
# Optional regenerate from project.yml:
# brew install xcodegen && cd iosApp && xcodegen generate
```

Point the simulator at the local API with Aurora synthetic packs (`API_BASE_URL` defaults to `http://127.0.0.1:8080`). <!-- pragma: allowlist secret -->
Do not invent live ETAs or vehicle GPS when the API omits them.

### Swift 6 / Sendable

`ScheduleFetchEnvelope` requires `Payload: Decodable & Sendable`. All API model payloads already conform; if you add a new envelope payload, mark it `Sendable`.
