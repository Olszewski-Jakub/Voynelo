# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f` @ `94a02aa`

## Concurrency

Active: **4 / 4**

## Task table

| ID | Phase | Owner | Status |
| --- | --- | --- | --- |
| T1-* | 1 | specialists | DONE (integrated) |
| T2-RTFX | 2 | orchestrator | DONE (integrated) |
| T2-RT | 2 | `bc-994749a7-83ad-57bd-8852-6a6562cf6741` | RUNNING (~65%, no PR yet) |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | DONE (integrated; smoke PASS) |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | DONE (green 49825021727) <!-- pragma: allowlist secret --> |
| T4-KMP | 4 | `bc-5d408553-c924-53dd-b6cb-ed23de37b0b0` | PR #13 OPEN (`cursor/phase-4-kmp-nearby-886f`) |
| T5-AND | 5 | `bc-3399c724-0dda-5b96-a65e-cfed0e21e65a` | RUNNING (~35%, no PR yet) |
| T5-IOS | 5 | `bc-8df37a86-e69f-539c-9785-bd1e16652d16` | RUNNING (launched) |

## Notes

- Live NTA polling disabled
- Prefer PRs → `cursor/mvp-integration-886f`

## T4-KMP notes (PR)

- Owns `mobile/shared` schedule surface + light Android wiring only
- In-memory last-fetched cache for nearby/departures; Room stubs for follow-up
- T5-AND should switch Android-local Ktor TODO onto `SharedSdk` / schedule use cases
