# Voynelo iOS <!-- pragma: allowlist secret -->

Native SwiftUI application (`com.sethlen.[REDACTED]`). <!-- pragma: allowlist secret -->

## Implemented

- Tab shell: Nearby · Search · Planner · Favourites · Live · Coverage (Settings via Coverage gear)
- Nearby: Apple Maps (MapKit) / List toggle; markers only for API stop coordinates + query origin
- Materials on tab bar, map attribution, and selected-stop sheet (`ultraThinMaterial`)
- Optional one-shot location; denied/restricted falls back to synthetic demo origin
- Live hub → vehicles (GPS-only rows) + service alerts
- Departures with freshness badges + STALE/CANCELLED + schedule CACHE/STALE banners
- Journey planner → `POST /v1/journeys/plan`
- Local Room favourites via SharedSdk
- API base URL: `API_BASE_URL` or `http://127.0.0.1:8080` <!-- pragma: allowlist secret -->

## Local (macOS)

```bash
make stack   # from repo root — API on loopback :8080
cd mobile/iosApp
open Voynelo.xcodeproj   # pragma: allowlist secret
```

Xcode runs **Stage VoyneloShared** before compile (versioned + unversioned SDK paths). <!-- pragma: allowlist secret -->
Manual: `scripts/stage-shared-framework.sh`.

## Verified

- **Linux:** `scripts/check-ios-pbxproj.sh` (MapKit import; no third-party map SPM)
- **macOS:** `.github/workflows/ios.yml` xcodebuild
