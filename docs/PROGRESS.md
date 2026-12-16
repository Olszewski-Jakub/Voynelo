# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- ios CI GREEN on tip `34f7a39` (K/N + xcodebuild) after SharedSdkHost fix (`fa40e0b`)
- #33 Hub-429 verify-dev + RELEASE checklist merged into tip
- CoverageRepositoryTest JSON sample fix pushed as tip `95a777e` (local shared+android unit PASS)
- #28/#29 Settings; P0 Favourites + Vehicles/Alerts both platforms

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) |
| tip backend test @ 34f7a39 | PASS |
| tip android-and-shared @ 34f7a39 | FAIL CoverageRepositoryTest — fixed on `95a777e`; local retest PASS |
| tip CI @ 95a777e | **NOT STARTED** — GitHub billing/spending-limit (all jobs) |

## Human blockers

1. **GitHub Actions billing / spending limit** — tip `95a777e` and PR #34 jobs annotated: payments failed or spending limit needs increase. Blocks CI reconfirm (android after CoverageRepositoryTest fix, MapLibre PR checks, ios re-runs).
2. NTA credentials + licence/`verify-before-publication`
3. No merge to main / deploy / store publish without approval

## In flight

- T5-AND-MAP / T5-IOS-MAP MapLibre nearby
- T5-A11Y polish

## Next

1. Human clears GitHub Billing & plans / spending limit, then re-run tip CI on `95a777e`
2. Integrate MapLibre/a11y PRs when ready (+ CI when billing restored)
