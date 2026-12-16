# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `39e8627` (ios regression) → fix on `cursor/ios-realtime-swift-fix-fb30`

## P0 native UI — complete on tip

| Surface | Android | iOS |
| --- | --- | --- |
| Favourites | #24 | #26 |
| Vehicles + alerts | #27 | #25 |

## Tip ios regression (post T5-AND-RT / SharedSdk Room)

- Failed run: https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49837203186 <!-- pragma: allowlist secret -->
- Head: `39e8627` <!-- pragma: allowlist secret -->
- Step: **Xcode build (iOS Simulator)** exit 65
- Cause in `RealtimeService.swift`: <!-- pragma: allowlist secret -->
  1. Still called `SharedSdk.start(apiBaseUrl:)` without `databaseBuilder` (Kotlin default not optional in Swift export after Room land). <!-- pragma: allowlist secret -->
  2. Callback `KotlinException?` passed into `resumeJSON(..., error: Error?)` — not Swift `Error`-convertible.
- Fix: route vehicles/alerts through `SharedSdkIos` / `SharedSdkHost` (same Room-backed host as coverage/journey/favourites) and wrap bridge errors as `NSError` via `Any?`. <!-- pragma: allowlist secret -->

## Next

1. Land ios Swift bridge fix; confirm tip ios green
2. P1: Settings/attribution; map/location optional
3. Humans: licence / NTA; no merge to main
