# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36) — MapLibre 7.1.0 + OpenFreeMap; API stop markers only
- T5-A11Y accessibility + dark-mode polish (#37)
- Android MapLibre nearby map/list (#38) — MapLibre Native 13.8.0 Compose; stop markers from API only; GPS vehicles only when LIVE_OPERATOR + finite coords
- Tip docs checkpoint `3b30c1d`; MapLibre merge commit `07cf281`
- ios CI GREEN on tip `34f7a39` after SharedSdkHost fix; CoverageRepositoryTest fixed on `95a777e`

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) |
| `make test` / `smoke` / `verify` / `smoke-otp` | PASS locally on tip |
| Android MapLibre local gradle | PASS (assembleDebug + Nearby/Contrast tests) |
| tip CI @ 3b30c1d | **IN FLIGHT** — security success; backend/mobile/ios in progress |
| Android MapLibre emulator | NOT RUN — no KVM on agent |
| Live NTA | NOT RUN — credentials/licence human-gated |

## Human blockers

1. NTA credentials + licence/`verify-before-publication`
2. Production tile licensing review (OpenFreeMap is demo-only)
3. No merge to main / deploy / store publish without approval

## Next

1. Await tip CI @ `3b30c1d` (esp. ios MapLibre SPM xcodebuild + android MapLibre)
2. T6 coverage honesty report (config + demo data only) + T7 QA refresh <!-- pragma: allowlist secret -->
3. Hold live Ireland validation until NTA key + licence confirmation
