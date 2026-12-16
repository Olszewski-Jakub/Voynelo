# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `34f7a39`

## Landed

- ios RealtimeService → SharedSdkHost (`fa40e0b`) after tip xcodebuild fail on `39e8627`
- #28 iOS Settings/About/Attribution (Coverage gear)
- #29 Android Settings/About/Attribution
- P0 native UI: Favourites + Vehicles/Alerts both platforms

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ `34f7a39` | PASS — https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722571 <!-- pragma: allowlist secret --> |
| tip android-and-shared @ `34f7a39` | FAIL — CoverageRepositoryTest (2) in https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49839722478 <!-- pragma: allowlist secret --> |
| tip backend test @ `34f7a39` | PASS |
| tip security @ `34f7a39` | PASS |
| prior tip ios @ `39e8627` | FAIL xcodebuild (RealtimeService missing databaseBuilder; fixed) |
| make smoke | PASS (LIVE vehicle+alert) historically |
| pbxproj check | PASS 23 Swift sources historically |

## Next

1. Android owner: fix CoverageRepositoryTest failures on tip
2. Integrate T7-QA RELEASE update
3. Humans: licence/NTA; no merge to main
