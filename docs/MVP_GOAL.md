# Voynelo Ireland MVP — durable goal <!-- pragma: allowlist secret -->

**Status:** ACTIVE
**Orchestrator:** principal engineering agent (`bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`)
**Integration branch:** `cursor/mvp-integration-886f`
**Base:** `main` @ `72242af` (Phase 0 env + engineering foundation + CI hardening)
**Updated:** 16 December 2026 (Europe/Dublin) — tip `187ef6f`

## Latest checkpoint

- Vehicle history + LIVE smoke; #19–#22 integrated; #23 JourneyService pbx landed
- Room iOS `ExperimentalForeignApi` OptIn (unblocks macOS K/N after FAV)
- RELEASE_CHECKLIST restored; favourites/vehicles UI gaps marked honest
- Tip CI: backend + android green on `abff2c7`; reconfirm on `187ef6f` incl. ios
- Wave: T5-AND-RT, T5-IOS-RT, T5-IOS-FAV, T5-AND-FAV (4/4) for P0 native gaps
- Remaining: integrate P0 UI PRs; tip ios green; human licence/NTA; no main merge

## Objective

Autonomously deliver the complete Ireland MVP: nearby stops, schedules, live
departures, supported vehicle tracking, disruptions, route details, journey
planning, favourites, offline states, and native Android/iOS apps — with
reproducible startup, honest CI, provenance, and a release-readiness checklist.

Do **not** merge to `main`, deploy production, publish apps, or spend beyond
authorized limits. Ask the human only for credentials, permissions, legal/
licensing, irreversible decisions, or genuine blockers.

## Non-negotiables (from AGENTS.md / MVP_SPEC / MASTER_PROMPT)

- Ireland-only MVP; expansion-ready config-driven architecture
- No hardcoded Ireland rules in reusable modules
- OTP2 via adapter only; no custom routing algorithm
- Native SwiftUI + Jetpack Compose; KMP for shared logic
- Deterministic synthetic demo GTFS by default; live NTA opt-in only <!-- pragma: allowlist secret -->
- Never fabricate GPS, ETAs, coverage, or passing tests
- Verify Android + backend on Linux; iOS via macOS CI

## Phase checklist

| Phase | Scope | Status |
| --- | --- | --- |
| 0 | Environment + engineering foundation | DONE (merged #1–#3); iOS macOS CI historically GREEN |
| 1 | Registry, GTFS ingest, canonical model, schedules | DONE |
| 2 | GTFS-RT, departures, vehicles, freshness, history | DONE (synthetic + local RT; history V4) |
| 3 | OTP multimodal planning + graph lifecycle | DONE (tiny Aurora OTP + smoke) <!-- pragma: allowlist secret --> |
| 4 | KMP shared architecture depth | DONE on tip (#20 favourites + #21 journey/vehicles; reconfirm CI) |
| 5 | Native Android + iOS product UI | IN PROGRESS (core screens; vehicles/alerts/fav surfaces in flight) |
| 6 | Irish provider validation, ops, security, observability | PARTIAL (ops #22 done; live NTA human-gated) |
| 7 | Full QA / regression / a11y / security audit | IN PROGRESS (tip CI + RELEASE checklist honesty) |

## Orchestration rules

- Concurrency initially capped at **4** specialist cloud agents
- Isolated branches: `cursor/<task>-886f`; integrate into `cursor/mvp-integration-886f`
- Explicit ownership, acceptance criteria, tests; no duplicate work
- Update `docs/PROGRESS.md` and `docs/AGENT_TASKS.md` on every wave
- Final deliverable: reviewable PR `cursor/mvp-integration-886f` → `main`

## Resume instructions

1. Read this file, `docs/PROGRESS.md`, `docs/AGENT_TASKS.md`
2. `git fetch origin` and check out `cursor/mvp-integration-886f`
3. Inspect open worker PRs / branches; resume incomplete tasks
4. Continue the autonomous loop until acceptance criteria are met
