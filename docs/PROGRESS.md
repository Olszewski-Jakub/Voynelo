# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36) — MapLibre 7.1.0 + OpenFreeMap; API stop markers only
- T5-A11Y accessibility + dark-mode polish (#37)
- Android MapLibre nearby map/list (#38) — MapLibre Native 13.8.0 Compose; stop markers from API only; GPS vehicles only when LIVE_OPERATOR + finite coords
- ios CI GREEN on tip `34f7a39` after SharedSdkHost fix; CoverageRepositoryTest fixed on `95a777e`
- #33 Hub-429 verify-dev + RELEASE; Settings #28/#29; P0 Favourites + Vehicles/Alerts

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) <!-- pragma: allowlist secret --> |
| tip @ 3b30c1d (post MapLibre+a11y) | ios FAIL run 49844782449 — extraneous `}` in `NearbyStopsScreen.swift` after mode switch; other 5 checks PASS (billing cleared) <!-- pragma: allowlist secret --> |
| `make test` / `smoke` / `verify` / `smoke-otp` | PASS locally historically |
| Android MapLibre emulator | NOT RUN — no KVM on agent |

## Human blockers

1. NTA credentials + licence/`verify-before-publication`
2. No merge to main / deploy / store publish without approval

## Next

1. Land NearbyStopsScreen brace fix; confirm tip ios green
2. Production tile licensing review (OpenFreeMap is demo-only)
