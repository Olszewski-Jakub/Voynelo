# Voynelo Ireland MVP — durable goal <!-- pragma: allowlist secret -->

**Status:** ACTIVE — synthetic MVP agent-deliverable scope complete; human blockers remain
**Orchestrator:** principal engineering agent (`bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`)
**Integration branch:** `cursor/mvp-integration-886f`
**Base:** `main` @ `72242af` (Phase 0 env + engineering foundation + CI hardening)
**Updated:** 16 December 2026 (Europe/Dublin) — tip `a78aa45` (synthetic MVP ready for human review)

## Latest checkpoint

- Tip `a78aa45`: MapLibre both platforms + a11y + location denial + coverage honesty + CACHE/STALE + T7-SEC
- Verified: `make test` / `verify` / `smoke` / `smoke-otp` PASS; ios MapLibre CI PASS @ `8df1476`; mobile/backend/security PASS @ `d89f1e5`
- Autonomous agent scope for synthetic Ireland MVP is ready for human review on PR #4
- Remaining **human** blockers only: NTA licence/credentials, production tile licensing, device TalkBack/VoiceOver, explicit main-merge/deploy approval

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
| 5 | Native Android + iOS product UI | DONE for MVP surfaces (MapLibre both platforms + a11y + CACHE/STALE; device a11y NOT RUN) |
| 6 | Irish provider validation, ops, security, observability | PARTIAL — ops+coverage+security residual done; **live NTA human-gated** |
| 7 | Full QA / regression / a11y / security audit | PARTIAL — local+CI gates green for synthetic path; device a11y NOT RUN; T7-QA specialist finishing formal PR |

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
