# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `39e8627` (integration); specialist branch `cursor/phase-5-ios-settings-886f`

## P0 native UI — complete on tip

| Surface | Android | iOS |
| --- | --- | --- |
| Favourites | #24 | #26 |
| Vehicles + alerts | #27 | #25 |

## P1 Settings / attribution (this branch — iOS)

- SwiftUI `SettingsScreen`: About, synthetic demo honesty, privacy (local favourites), metric/system prefs, attributions + `licenseStatus` / `liveFeedsVerified` from coverage API via `CoverageService`
- Reachable from Coverage toolbar gear (no extra tab)
- Shared KMP `CoverageRegion.attributions`, `CoverageProvider.licenseStatus` / `liveFeedsVerified` for honest licence display
- `project.pbxproj` registers `SettingsScreen.swift` as id `…17` (RealtimeService=`…12`, SharedSdkHost=`…16` preserved)
- Linux check: `scripts/check-ios-pbxproj.sh` — **xcodebuild NOT RUN** (Linux agent; requires macOS CI)

## Next

1. Tip CI green including ios on integration tip
2. Android Settings/attribution specialist (mirror intent)
3. Humans: licence / NTA; no merge to main
