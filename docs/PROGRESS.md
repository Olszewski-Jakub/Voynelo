# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- ios CI GREEN on tip `34f7a39` (K/N + xcodebuild) after SharedSdkHost fix (`fa40e0b`)
- #33 Hub-429 verify-dev + RELEASE checklist merged into tip
- CoverageRepositoryTest JSON sample fix (pragma comments inside JSON broke kotlinx.serialization)
- #28/#29 Settings; P0 Favourites + Vehicles/Alerts both platforms

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) |
| tip backend test @ 34f7a39 | PASS |
| tip android-and-shared @ 34f7a39 | FAIL CoverageRepositoryTest — fixed locally; shared+android unit PASS |
| make smoke | PASS (LIVE vehicle+alert) earlier this session |

## In flight

- T5-AND-MAP / T5-IOS-MAP MapLibre nearby
- T5-A11Y polish

## Next

1. Tip CI reconfirm after CoverageRepositoryTest + #33 merge
2. Integrate MapLibre/a11y PRs when ready
3. Humans: licence/NTA; no merge to main
