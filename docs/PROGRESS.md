# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `39e8627` (`cursor/mvp-integration-886f`)

## P0 native UI — complete on tip

| Surface | Android | iOS |
| --- | --- | --- |
| Favourites | #24 | #26 |
| Vehicles + alerts | #27 | #25 |

## P1 Settings / attribution (Android)

Branch: `cursor/phase-5-android-settings-886f` → PR #29 into `cursor/mvp-integration-886f`

- Coverage top-app-bar **About** opens Settings / attribution (not a new bottom-nav tab).
- Privacy note for local-only favourites; synthetic labelling from coverage API fields (`xx-aurora`, licence/policy strings).
- Attributions + `licenseStatus` / `liveFeedsVerified` from `/v1/coverage`; capabilities + licence rows from `/v1/capabilities?region=` per coverage region id (no hardcoded Ireland rules in SharedSdk).
- Empty / error / offline states; Material 3; content descriptions.
- Live NTA not enabled.

### Verification (this branch)

```text
cd mobile && ./gradlew :shared:testDebugUnitTest :androidApp:testDebugUnitTest :androidApp:assembleDebug --no-daemon
# BUILD SUCCESSFUL
# SettingsViewModelTest: 4 tests, 0 failures
# CapabilitiesRepositoryTest: 3 tests, 0 failures
# CoverageRepositoryTest: 4 tests, 0 failures
```

## Next

1. Tip CI green including ios on integration tip
2. Merge Android settings PR into mvp-integration (do not merge to main)
3. iOS Settings/attribution; map/location optional
4. Humans: licence / NTA; no merge to main
