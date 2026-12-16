# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Prefer ≤4 concurrent specialist cloud VMs.

## Task table

| ID | Phase | Owner | Status |
| --- | --- | --- | --- |
| T1-* | 1 | specialists | DONE (integrated) |
| T2-RTFX | 2 | orchestrator | DONE (integrated) |
| T2-RT | 2 | `bc-994749a7-83ad-57bd-8852-6a6562cf6741` | PR #14 integrating |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | DONE (integrated) |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | DONE (green 49825021727) <!-- pragma: allowlist secret --> |
| T4-KMP | 4 | `bc-5d408553-c924-53dd-b6cb-ed23de37b0b0` | DONE (integrated, PR #13) |
| T5-AND | 5 | `bc-3399c724-0dda-5b96-a65e-cfed0e21e65a` | RUNNING |
| T5-IOS | 5 | `bc-8df37a86-e69f-539c-9785-bd1e16652d16` | RUNNING |

## Notes

- Live NTA polling disabled; synthetic Aurora GTFS / GTFS-RT packs only
- Prefer PRs → `cursor/mvp-integration-886f`
- See `docs/RELEASE_CHECKLIST.md`
- Capability surface on integration: schedule + `journey_planning` (OTP) + local RT (`live_vehicles`, `disruptions`, merged departures)

## T2-RT notes (integrating)

- Module `backend/realtime`: trusted local GTFS-RT parse, freshness vs `proposedMaxAgeSeconds`,
  departures merge, vehicles (no invented GPS), alerts; ADR 0012
- OpenAPI `1.4.0-phase2-realtime` (schedule + journeys + feed-health + RT paths)
- Keep coexist with T3-OTP journey plan and T4-KMP SharedSdk clients
