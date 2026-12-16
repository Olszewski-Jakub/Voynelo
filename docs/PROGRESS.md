# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)

## Landed

- iOS MapLibre nearby map/list (#36) — MapLibre 7.1.0 + OpenFreeMap; API stop markers only
- T5-A11Y accessibility + dark-mode polish (#37)
- Android MapLibre nearby map/list (#38) — MapLibre Native 13.8.0 Compose; stop markers from API only; GPS vehicles only when LIVE_OPERATOR + finite coords
- ios CI GREEN on tip `34f7a39` after SharedSdkHost fix; CoverageRepositoryTest fixed on `95a777e`
- #33 Hub-429 verify-dev + RELEASE; Settings #28/#29; P0 Favourites + Vehicles/Alerts
- **T6-COV** Phase 6 coverage honesty (offline): `docs/IRELAND_COVERAGE.md`, `make coverage-report` / `scripts/generate-coverage-report.py`, registry unit assertions that `xx-aurora` is SYNTHETIC and IE live feeds default off — **no live NTA HTTP**, no `NTA_API_KEY`

## Verification

| Gate | Result |
| --- | --- |
| tip ios @ 34f7a39 | PASS (run 49839722571) |
| `make test` / `smoke` / `verify` / `smoke-otp` | PASS locally on tip |
| Android MapLibre local gradle | PASS (29 androidApp tests per #38; reconfirm on merge) |
| tip CI after Coverage/MapLibre | **BLOCKED** — GitHub billing/spending limit |
| iOS MapLibre macOS xcodebuild | NOT RUN — billing |
| Android MapLibre emulator | NOT RUN — no KVM on agent |
| T6-COV `make coverage-report` | PASS offline (exit 0; `networkCalls=0`) |
| T6-COV `:registry:test` honesty | PASS locally (IE live off; Aurora labelled synthetic) |
| Live NTA / city timetable validation | **NOT VERIFIED** — human-gated; intentionally not run |

## Human blockers

1. **GitHub Actions billing / spending limit**
2. NTA credentials + licence/`verify-before-publication`
3. No merge to main / deploy / store publish without approval

## Next

1. Human clears GitHub billing → reconfirm tip CI (esp. ios MapLibre SPM + android MapLibre)
2. Production tile licensing review (OpenFreeMap is demo-only)
3. After credentials/licence confirmation: opt-in bounded live NTA sampling (separate from T6-COV offline report)
