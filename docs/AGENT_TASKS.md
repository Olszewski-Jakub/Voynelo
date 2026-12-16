# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `34f7a39` (hold tip pushes until ios CI concludes)

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip CI | Actions | WATCH | PR #4 @ 34f7a39 | backend test PASS; ios K/N in progress; android pending |
| T7 Hub-429 verify | orchestrator | READY | `cursor/phase-7-verify-hub429-886f` | merge after tip ios; then close #32 |
| T7-QA-FINAL | bc-febb3492 | IDLE | #32 CONFLICTING | cherry-pick RELEASE after tip ios; drop duplicate SharedSdk |
| T5-AND-MAP | bc-a7dafc88 | RUNNING | `cursor/phase-5-android-maplibre-886f` | MapLibre nearby |
| T5-IOS-MAP | bc-1e4141fd | RUNNING | `cursor/phase-5-ios-maplibre-886f` | MapLibre nearby |
| T5-A11Y | bc-a2cb0abe | RUNNING | `cursor/phase-5-a11y-polish-886f` | a11y/dark polish; no MapLibre |
| T5-IOS-SET | bc-53478393 | DONE | #28 | Settings SwiftUI |
| T5-AND-SET | bc-8bc2efdd | DONE | #29 | Settings Compose |
| ios RealtimeService fix | orchestrator | DONE | tip `fa40e0b` | SharedSdkHost Room start |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
