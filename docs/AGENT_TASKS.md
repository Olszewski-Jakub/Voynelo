# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `6f673b9` (iOS MapLibre #36 merged)

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip ios @ 34f7a39 | Actions | DONE | PR #4 | PASS 49839722571 |
| CoverageRepositoryTest | orchestrator | FIXED | tip `95a777e` | local unit PASS; CI blocked by billing |
| Tip CI reconfirm | Actions | BLOCKED | PR #4 | GitHub billing/spending limit — HUMAN |
| T5-IOS-MAP | bc-1e4141fd | DONE | #36 → tip | MapLibre 7.1.0 nearby; pbxproj PASS |
| T5-AND-MAP | bc-a7dafc88 | RUNNING | MapLibre Android | awaiting PR |
| T5-A11Y | bc-a2cb0abe | PR OPEN | #37 | rebased on `687247f`; local androidApp assemble+unit PASS (ContrastTest); pbxproj OK; iOS compile + TalkBack/VoiceOver device pass NOT RUN (Linux, CI billing-blocked) |

## Human blockers

- **GitHub Actions billing / spending limit** (blocks all CI starts)
- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
