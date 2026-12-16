# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: integrating a11y #37 onto MapLibre tip

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Tip ios @ 34f7a39 | Actions | DONE | PR #4 | PASS 49839722571 |
| CoverageRepositoryTest | orchestrator | FIXED | tip `95a777e` | local unit PASS; CI blocked by billing |
| Tip CI reconfirm | Actions | BLOCKED | PR #4 | GitHub billing/spending limit — HUMAN |
| T5-IOS-MAP | bc-1e4141fd | DONE | #36 → tip | MapLibre 7.1.0 nearby; pbxproj PASS; macOS xcodebuild pending billing |
| T5-AND-MAP | bc-a7dafc88 | PR OPEN | #38 `cursor/phase-5-android-maplibre-886f` | MapLibre Android 13.8.0 nearby map/list; local assemble + unit PASS; emulator NOT RUN (no KVM) |
| T5-A11Y | bc-a2cb0abe | MERGING | #37 | conflict-resolved with MapLibre tip |

## Human blockers

- **GitHub Actions billing / spending limit** (blocks all CI starts)
- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
