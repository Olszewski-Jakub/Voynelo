# Agent task board — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Tip: `499eec9`
Concurrency: **4/4** specialist cloud agents

| Task | Owner | Status | Branch / PR | Notes |
| --- | --- | --- | --- | --- |
| Vehicle observation history | orchestrator | DONE | tip | V4 + IT + smoke LIVE |
| T6-QA | bc-39e25be7 | DONE | #19 closed | feed bounds + RELEASE evidence |
| T4-JRN | bc-37364df7 | DONE | #21 closed | SharedSdk journey/vehicles |
| T4-FAV | bc-bb042459 | DONE | #20 closed | Room favourites + CACHE/STALE |
| T6-OBS | bc-5d7d81a3 | DONE | #22 closed | logging/readiness/metrics/runbook |
| JourneyService pbx (#23) | bc-37364df7 | DONE | closed; cherry-picked | + ExperimentalForeignApi OptIn |
| JourneyPlanIT | orchestrator | DONE | tip `499eec9` | OTP-off UNAVAILABLE + validation |
| Nearby STALE banner | orchestrator | DONE | tip `499eec9` | Android CACHE vs STALE |
| Tip CI | Actions | WATCH | PR #4 @ 499eec9 | backend green; ios queued behind stale e534173 run |
| T5-AND-RT | bc-2f65d228 | RUNNING | cursor/phase-5-android-rt-886f | vehicles + alerts Compose |
| T5-IOS-RT | bc-affb1e21 | RUNNING | cursor/phase-5-ios-rt-886f | vehicles + alerts SwiftUI |
| T5-IOS-FAV | bc-c3e6aae0 | RUNNING | cursor/phase-5-ios-fav-886f | SharedSdk Room favourites |
| T5-AND-FAV | bc-9c051aa6 | RUNNING | cursor/phase-5-android-fav-886f | Favourites tab/list |

## Human blockers

- NTA credentials + licence/`verify-before-publication`
- No merge to main / deploy / store publish without approval
- Cannot cancel Actions runs (integration 403)
