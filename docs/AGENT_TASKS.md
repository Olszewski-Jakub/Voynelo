# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `a78aa45` on `cursor/mvp-integration-886f` — synthetic MVP gates PASS; human blockers remain

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip CI @ 3b30c1d | Actions | PARTIAL | PR #4 | backend+mobile+security PASS; ios FAIL brace — fixed |
| Tip ios @ 8df1476 | Actions | DONE | PR #4 | MapLibre xcodebuild PASS 49846080054 |
| T5-IOS-MAP | bc-1e4141fd | DONE | #36 → tip | MapLibre 7.1.0 nearby |
| T5-AND-MAP | bc-a7dafc88 | DONE | #38 → tip | MapLibre Android 13.8.0 |
| T5-AND-GRADLE-PRAGMA | T5-AND | IN PR | `cursor/fix-android-gradle-pragma-e65a` | Fix `# pragma` Kotlin DSL break on tip `0ee7bf3` |
| T5-A11Y | bc-a2cb0abe | DONE | #37 → tip | contrast/a11y polish |
| T6-OPS-LOC | orchestrator | DONE | #40 → tip | iOS brace + Android location + ops docs |
| T6-COV | bc-537c821e | DONE | #39 → tip | Offline coverage honesty; `make coverage-report` PASS |
| T7-QA-MAP | bc-191eeeda | DONE | stood down (no PR) | Serial gates PASS on 4333596; tip evidence already present |
| T7-SEC | bc-2a6a4f36 | IN PR | `cursor/phase-7-security-residual-886f` | Residual MapLibre audit; iOS userinfo reject; checklist E; base tip `d89f1e5` |
| T5-IOS-OFFLINE | bc-c5f28aca | DONE | #42 → tip `5954976` | CACHE/STALE via SharedSdk; pbxproj+ScheduleFetchJsonTest PASS |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- Production tile licensing (OpenFreeMap demo-only)
- Device TalkBack/VoiceOver + emulator map screenshots
- No merge to main / deploy / store publish without approval
