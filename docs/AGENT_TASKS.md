# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `3b30c1d` on `cursor/mvp-integration-886f`

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip ios @ 34f7a39 | Actions | DONE | PR #4 | PASS 49839722571 |
| CoverageRepositoryTest | orchestrator | FIXED | tip `95a777e` | local unit PASS |
| Tip CI reconfirm @ 3b30c1d | Actions | IN FLIGHT | PR #4 | security PASS; backend/mobile/ios running (billing cleared) |
| T5-IOS-MAP | bc-1e4141fd | DONE | #36 → tip | MapLibre 7.1.0 nearby |
| T5-AND-MAP | bc-a7dafc88 | DONE | #38 → tip `07cf281` | MapLibre Android 13.8.0; stood down |
| T5-A11Y | bc-a2cb0abe | DONE | #37 → tip | contrast/a11y polish; stood down |
| T6-COV | bc-537c821e | IN FLIGHT | `cursor/phase-6-coverage-report-886f` | Config + demo data honesty (no live NTA) <!-- pragma: allowlist secret --> |
| T7-QA-MAP | bc-191eeeda | IN FLIGHT | `cursor/phase-7-qa-maplibre-886f` | Fresh local gates + RELEASE after MapLibre |
| T7-SEC | bc-2a6a4f36 | IN FLIGHT | `cursor/phase-7-security-residual-886f` | MapLibre/security residual audit |
| T5-IOS-OFFLINE | bc-c5f28aca | IN FLIGHT | `cursor/phase-5-ios-offline-stale-886f` | CACHE/STALE banners parity |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- Production tile licensing (OpenFreeMap demo-only)
- Device TalkBack/VoiceOver + emulator map screenshots
- No merge to main / deploy / store publish without approval
