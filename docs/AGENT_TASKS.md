# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: integrating T5-AND-FAV (#24)
Concurrency: **3/4** after AND-FAV lands (slot frees)

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Vehicle observation history | orchestrator | DONE | tip | V4 + IT + smoke LIVE |
| T6-QA | bc-39e25be7 | DONE | #19 closed | feed bounds + RELEASE evidence |
| T4-JRN | bc-37364df7 | DONE | #21 closed | SharedSdk journey/vehicles |
| T4-FAV | bc-bb042459 | DONE | #20 closed | Room favourites + CACHE/STALE |
| T6-OBS | bc-5d7d81a3 | DONE | #22 closed | logging/readiness/metrics/runbook |
| JourneyService pbx (#23) | bc-37364df7 | DONE | closed; cherry-picked | + ExperimentalForeignApi OptIn |
| JourneyPlanIT | orchestrator | DONE | tip | OTP-off UNAVAILABLE + validation |
| Nearby STALE banner | orchestrator | DONE | tip | Android CACHE vs STALE |
| T5-AND-FAV | bc-9c051aa6 | DONE | #24 integrating | Favourites tab + reorder |
| Tip CI | Actions | WATCH | PR #4 | ios after OptIn + cancel-in-progress |
| T5-AND-RT | bc-2f65d228 | RUNNING | cursor/phase-5-android-rt-886f | vehicles + alerts Compose |
| T5-IOS-RT | bc-affb1e21 | RUNNING | cursor/phase-5-ios-rt-886f | vehicles + alerts SwiftUI |
| T5-IOS-FAV | bc-c3e6aae0 | RUNNING | cursor/phase-5-ios-fav-886f | SharedSdk Room favourites |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
