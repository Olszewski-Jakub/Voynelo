# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `95a777e`

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip ios @ 34f7a39 | Actions | DONE | PR #4 | PASS 49839722571 |
| CoverageRepositoryTest | orchestrator | FIXED | tip `95a777e` | local unit PASS; CI reconfirm blocked by billing |
| Tip CI @ 95a777e | Actions | BLOCKED | PR #4 | GitHub billing/spending limit — HUMAN |
| T5-AND-MAP | bc-a7dafc88 | PR OPEN | #38 `cursor/phase-5-android-maplibre-886f` | MapLibre Android 13.8.0 nearby map/list; local assemble + unit PASS; emulator NOT RUN (no KVM) |
| T5-IOS-MAP | bc-1e4141fd | PR OPEN | #36 `cursor/phase-5-ios-maplibre-886f` | MapLibre 7.1.0 nearby map/list; Linux pbxproj+parse PASS; xcodebuild NOT RUN (billing block) |
| T5-A11Y | bc-a2cb0abe | RUNNING | a11y polish | continue offline of CI |
| ios docs #34 | bc-5c404bbd | CLOSED | #34 | duplicate; tip docs already updated |

## Human blockers

- **GitHub Actions billing / spending limit** (blocks all CI starts)
- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
