# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36); a11y (#37); Android MapLibre (#38)
- Tip `8df1476`: iOS NearbyStopsScreen brace fix, Android location denial fallback, backup/privacy/secrets + OTP rollback docs, ios cancel-in-progress disabled
- T6-COV Phase 6 coverage honesty (#39): `docs/IRELAND_COVERAGE.md`, `make coverage-report`, registry honesty tests — no live NTA HTTP

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (pre-MapLibre SharedSdkHost) |
| tip CI @ 3b30c1d | backend/mobile/security PASS; ios FAIL (brace — fixed on tip) |
| tip CI @ 8df1476 | IN FLIGHT after brace + location + ops |
| T6-COV `make coverage-report` | PASS offline (exit 0; networkCalls=0) |
| T6-COV `:registry:test` honesty | PASS |
| Android location unit | PASS (`NearbyViewModelTest` incl. setOrigin) |
| Live NTA | NOT VERIFIED — human-gated |

## Human blockers

1. NTA credentials + licence/`verify-before-publication`
2. Production tile licensing review (OpenFreeMap is demo-only)
3. No merge to main / deploy / store publish without approval

## Next

1. Await tip ios green after brace fix (MapLibre SPM xcodebuild)
2. Integrate T7-QA-MAP / T7-SEC / T5-IOS-OFFLINE PRs when ready
3. Hold live Ireland validation until NTA key + licence confirmation
