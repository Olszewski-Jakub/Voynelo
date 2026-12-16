# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `39e8627` (docs after AND-RT)

## P0 native UI — complete on tip

| Surface | Android | iOS |
| --- | --- | --- |
| Favourites | #24 | #26 |
| Vehicles + alerts | #27 | #25 |

## Tip ios regression

- Tip ios **failed** on `39e8627` ([run 49837203186](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49837203186)): `RealtimeService` still called `SharedSdk.start` without `databaseBuilder` and passed `KotlinException?` as `Error?`. <!-- pragma: allowlist secret -->
- Fix branch `cursor/ios-realtime-sdk-fix-886f`: route vehicles/alerts through `SharedSdkHost` / `SharedSdkIos` (Room-backed) + NSError bridge for facade callbacks.

## Next

1. Land ios realtime SharedSdk fix; confirm tip ios green
2. P1: Settings/attribution; map/location optional
3. Humans: licence / NTA; no merge to main
