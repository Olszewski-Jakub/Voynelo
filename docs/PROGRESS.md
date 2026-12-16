# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Tip ios regression (fixed on tip)

- `39e8627` ios: K/N compile PASS; xcodebuild FAIL — `RealtimeService` missing `databaseBuilder` + KotlinException bridge
- Fix: route vehicles/alerts through `SharedSdkHost` / `SharedSdkIos` (Room-backed) like coverage/journey/favourites

## P0 native UI

Favourites #24/#26, Vehicles+Alerts #27/#25 on tip.

## Next

1. Confirm tip ios green after realtime fix
2. Integrate #28/#29 Settings
3. Humans: licence/NTA; no merge to main
