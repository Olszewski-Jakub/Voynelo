# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- ios RealtimeService → SharedSdkHost (`fa40e0b`) after tip xcodebuild fail on `39e8627`
- #28 iOS Settings/About/Attribution (Coverage gear)
- #29 Android Settings/About/Attribution
- P0 native UI: Favourites + Vehicles/Alerts both platforms

## Verification

| Gate | Result |
| --- | --- |
| tip backend test @ 39e8627 | PASS |
| tip android-and-shared @ 39e8627 | PASS |
| tip ios @ 39e8627 | FAIL xcodebuild (fixed on tip; reconfirm) |
| shared+android after Settings merge | PASS locally |
| make smoke | PASS (LIVE vehicle+alert) |
| pbxproj check | PASS 23 Swift sources |

## Next

1. Tip ios CI green on tip after fix+settings
2. Integrate T7-QA RELEASE update
3. Humans: licence/NTA; no merge to main

## Hotfix — CoverageRepositoryTest JSON mock body (tip CI)

- Tip `34f7a39` failed `android-and-shared`: `// pragma` comments were inside the
  `SUCCESS_JSON` string and broke kotlinx.serialization parsing of `attributions`.
- Fix: move allowlist pragma to `.trimIndent()`; keep JSON comment-free; omit
  `liveFeedsVerified` so the model default applies.
- Verify: `:shared:testDebugUnitTest` CoverageRepositoryTest + `:androidApp:assembleDebug` PASS

