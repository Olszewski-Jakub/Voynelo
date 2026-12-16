# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36) on tip `6f673b9` — MapLibre 7.1.0 + OpenFreeMap; API stop markers only
- T5-A11Y accessibility + dark-mode polish (#37) conflict-resolved onto MapLibre tip (Compose FreshnessBadge/ContrastTest + SwiftUI accent/freshness colours)
- ios CI GREEN on tip `34f7a39` (K/N + xcodebuild) after SharedSdkHost fix (`fa40e0b`)
- #33 Hub-429 verify-dev + RELEASE checklist merged into tip
- CoverageRepositoryTest JSON sample fix on tip `95a777e` (local shared+android unit PASS)
- #28/#29 Settings; P0 Favourites + Vehicles/Alerts both platforms

## Verification (tip `91619ed`+)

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
| iOS MapLibre macOS xcodebuild | NOT RUN — Actions billing; Linux pbxproj/parse PASS |

## Human blockers

1. **GitHub Actions billing / spending limit** — clear Billing & plans, then re-run tip CI (incl. first MapLibre xcodebuild)
2. NTA credentials + licence/`verify-before-publication`
3. No merge to main / deploy / store publish without approval

## In flight

- T5-AND-MAP MapLibre Android (implementing; open PR on local evidence)

## T5-A11Y — accessibility + dark-mode polish (merged from #37)

- Android: explicit light/dark colour roles; `FreshnessBadge` + WCAG AA `ContrastTest`; state-view TalkBack headings/live regions
- iOS: adaptive `accent`/`onAccent`; contrast-safe freshness colours; VoiceOver favourite actions on Nearby list; Dynamic Type reflow on departures
- Residual: device TalkBack/VoiceOver NOT RUN; MapLibre map mode kept with a11y list enhancements

## Next

1. Human clears GitHub billing → reconfirm CI on tip (esp. ios after MapLibre SPM)
2. Integrate Android MapLibre when PR ready
