# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `abff2c7`
Concurrency cap: 4 specialist cloud agents

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Vehicle observation history | orchestrator | DONE | tip | V4 + IT + smoke LIVE |
| T6-QA | bc-39e25be7 | DONE | #19 closed | feed bounds + RELEASE evidence |
| T4-JRN | bc-37364df7 | DONE | #21 closed | SharedSdk journey/vehicles |
| T4-FAV | bc-bb042459 | DONE | #20 closed | Room favourites + CACHE/STALE |
| T6-OBS | bc-5d7d81a3 | DONE | #22 closed | logging/readiness/metrics/runbook |
| Tip CI (backend/android/security) | Actions | IN PROGRESS | PR #4 @ abff2c7 | gitleaks+dependency-scan green |
| Tip CI ios | macOS Actions | PENDING | PR #4 run 49834020863 | waiting; stale e534173 still holds runner (cancel 403) |
| T5-AND-RT | launching | QUEUED | cursor/phase-5-android-rt-886f | vehicles + alerts Compose screens |
| T5-IOS-RT | launching | QUEUED | cursor/phase-5-ios-rt-886f | vehicles + alerts SwiftUI screens |
| T5-IOS-FAV | launching | QUEUED | cursor/phase-5-ios-fav-886f | wire SharedSdk Room favourites; drop ephemeral store |
| T5-AND-FAV | specialist | DONE (PR) | cursor/phase-5-android-fav-886f | Favourites tab + remove/reorder; assemble+shared tests PASS |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
- Cannot cancel Actions runs (integration 403) — tip ios queued behind stale run
