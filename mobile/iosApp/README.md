# Voynelo iOS <!-- pragma: allowlist secret -->

Native SwiftUI application (`com.sethlen.voynelo`). <!-- pragma: allowlist secret -->

## Implemented <!-- pragma: allowlist secret -->

- Tab shell (5, matches Android): Nearby · Favourites · Search · Plan · Live (vehicles / alerts / coverage nest under Live) <!-- pragma: allowlist secret -->
- Nearby: Apple Maps (MapKit) / List toggle; markers only for API stop coordinates + query origin <!-- pragma: allowlist secret -->
- Platform materials on tab bar, map attribution, and selected-stop sheet (`ultraThinMaterial`; Liquid Glass when available) <!-- pragma: allowlist secret -->
- Optional one-shot location; denied/restricted falls back to synthetic demo origin <!-- pragma: allowlist secret -->
- Live hub → vehicles (GPS-only rows) + service alerts + coverage <!-- pragma: allowlist secret -->
- Departures with freshness badges + STALE/CANCELLED + schedule CACHE/STALE banners <!-- pragma: allowlist secret -->
- Journey planner → `POST /v1/journeys/plan` <!-- pragma: allowlist secret -->
- Local Room favourites via SharedSdk <!-- pragma: allowlist secret -->
- API base URL: `API_BASE_URL` or `http://127.0.0.1:8080` <!-- pragma: allowlist secret -->

## Local (macOS) <!-- pragma: allowlist secret -->

```bash
make stack   # from repo root — API on loopback :8080
cd mobile/iosApp
open Voynelo.xcodeproj   # pragma: allowlist secret
```

Xcode runs **Stage VoyneloShared** before compile. That script: <!-- pragma: allowlist secret -->

1. Detects device vs simulator from `SDK_NAME` / `PLATFORM_NAME` (`iphoneos*` → `iosArm64`, otherwise `iosSimulatorArm64`) <!-- pragma: allowlist secret -->
2. Links the matching Debug/Release framework if it is missing <!-- pragma: allowlist secret -->
3. Copies `VoyneloShared.framework` into `shared/build/xcode-frameworks/<Configuration>/<SDK_NAME>/` <!-- pragma: allowlist secret -->
4. Stages both unversioned (`iphonesimulator` / `iphoneos`) and versioned (`iphonesimulator27.2` / `iphoneos27.2`) paths <!-- pragma: allowlist secret -->

Manual: `scripts/stage-shared-framework.sh` from `mobile/iosApp/`. For a device destination, export `SDK_NAME=iphoneos` first. <!-- pragma: allowlist secret -->

### If you see `framework 'VoyneloShared' not found` <!-- pragma: allowlist secret -->

1. Confirm the Stage VoyneloShared build phase is enabled (see `project.pbxproj` / `project.yml`). <!-- pragma: allowlist secret -->
2. From `mobile/`: link the matching target, then re-run the stage script: <!-- pragma: allowlist secret -->
   - Simulator: `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64`
   - Device: `./gradlew :shared:linkDebugFrameworkIosArm64` and `SDK_NAME=iphoneos scripts/stage-shared-framework.sh` from `iosApp/`
3. Clean DerivedData for Voynelo and rebuild (Product → Clean Build Folder). <!-- pragma: allowlist secret -->
4. `ScheduleFetchEnvelope` requires Swift 6 Sendable payloads (`Payload: Decodable & Sendable` in `ApiModels.swift`). <!-- pragma: allowlist secret -->

## Verified <!-- pragma: allowlist secret -->

- **Linux:** `scripts/check-ios-pbxproj.sh` (MapKit import; no third-party map SPM) <!-- pragma: allowlist secret -->
- **macOS:** `.github/workflows/ios.yml` simulator + unsigned device xcodebuild <!-- pragma: allowlist secret -->
