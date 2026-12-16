# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36) on tip `6f673b9` — MapLibre 7.1.0 + OpenFreeMap; API stop markers only
- ios CI GREEN on tip `34f7a39` (K/N + xcodebuild) after SharedSdkHost fix (`fa40e0b`)
- #33 Hub-429 verify-dev + RELEASE checklist merged into tip
- CoverageRepositoryTest JSON sample fix on tip `95a777e` (local shared+android unit PASS)
- #28/#29 Settings; P0 Favourites + Vehicles/Alerts both platforms

## Verification (tip `91619ed`)

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) |
| tip backend test @ 34f7a39 | PASS |
| tip android-and-shared @ 34f7a39 | FAIL CoverageRepositoryTest — fixed on `95a777e` |
| `make test` @ `91619ed` | PASS locally (log `/opt/cursor/artifacts/tip-make-test-91619ed.log`) |
| `make smoke` @ `91619ed` | PASS locally (LIVE vehicle+alert; journey 503 UNAVAILABLE) |
| `make verify` @ `6c09bbf` | PASS locally (Hub-429 envcheck + KMP/Android compile) |
| `make smoke-otp` @ `6c09bbf` | PASS locally WALK+B1 |
| tip CI @ 95a777e+ | **BLOCKED** — GitHub billing/spending limit |

## Human blockers

1. **GitHub Actions billing / spending limit** — clear Billing & plans, then re-run tip CI
2. NTA credentials + licence/`verify-before-publication`
3. No merge to main / deploy / store publish without approval

## In flight

- T5-AND-MAP MapLibre nearby (implementing; open PR on local evidence)
- T5-IOS-MAP (`cursor/phase-5-ios-maplibre-886f`): MapLibre Native iOS 7.1.0 (SPM exact pin + `Package.resolved`), Nearby Map/List toggle, markers only for finite API stop coordinates + query origin, opt-in one-shot location (denial → demo origin), OpenFreeMap tiles with visible attribution (ADR 0013). Linux: `scripts/check-ios-pbxproj.sh` PASS (26 sources), OpenStep pbxproj parse PASS, `swiftc -parse` 26/26 PASS. macOS `xcodebuild` NOT RUN — Actions billing block. Limitations: no vehicles on map; demo tile host only; no simulator screenshots
- T5-A11Y polish — PR #37 open on `cursor/phase-5-a11y-polish-886f` (see section below)

## T5-A11Y — accessibility + dark-mode polish (branch `cursor/phase-5-a11y-polish-886f`)

Scope: primary Compose + SwiftUI surfaces; rebased onto iOS MapLibre #36 (`687247f`) with map mode preserved. `NearbyStopsMapView` / `MapStyleConfig` untouched.

- Android: explicit light/dark colour roles (no M3 baseline purple in nav bar / banners / containers);
  `FreshnessBadge` with human labels (`Live (operator)`, not `LIVE_OPERATOR`) and WCAG AA colours;
  state views are one TalkBack stop with heading + polite live region; screen titles and section
  headings marked `heading()`; `onClickLabel` on rows; duplicate announcements removed
  (bottom-nav glyph, nested time labels, container descriptions); search field keeps its label.
- iOS: adaptive `accent`/`onAccent` (aqua in dark — deep teal on black was ~1.6:1);
  contrast-safe adaptive freshness/stale colours; tertiary captions moved to secondary;
  error/empty titles are headers; removed label overrides that hid content; favourite toggle exposed
  as a VoiceOver action on Nearby rows; departure rows reflow vertically at accessibility type sizes.

| Gate | Result |
| --- | --- |
| `./gradlew :androidApp:assembleDebug :androidApp:testDebugUnitTest --rerun-tasks` | PASS (19 tests incl. 3 new `ContrastTest`) |
| `ContrastTest` mutation check (bad pair injected) | FAILS as expected, reverted |
| `scripts/check-ios-pbxproj.sh` | PASS (23 sources; no new Swift files) |
| iOS compile (xcodebuild) | NOT RUN — Linux VM; Actions billing-blocked |
| TalkBack / VoiceOver device pass | NOT RUN — no device/emulator session on Linux |

Residual gaps: bottom-nav still uses letter glyphs (no icon dependency added); live-region
announcement timing unverified on device; iOS Dynamic Type only reflowed on departure rows;
`spotlessCheck` has pre-existing ktlint `function-naming` findings for `@Composable` names (not a CI gate).

## Next

1. Human clears GitHub billing → reconfirm CI on tip
2. Integrate MapLibre/a11y PRs when ready
