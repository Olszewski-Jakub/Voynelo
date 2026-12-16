# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f` @ `0f12eb0`

## Concurrency

Active: **4 / 4**

## Task table

| ID | Phase | Owner | Status |
| --- | --- | --- | --- |
| T1-* | 1 | specialists | DONE (integrated) |
| T2-RTFX | 2 | orchestrator | DONE (integrated) |
| T2-RT | 2 | `bc-994749a7-83ad-57bd-8852-6a6562cf6741` | RUNNING (PR #14) |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | DONE (integrated; smoke PASS) |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | DONE (green 49825021727) <!-- pragma: allowlist secret --> |
| T4-KMP | 4 | `bc-5d408553-c924-53dd-b6cb-ed23de37b0b0` | RUNNING (PR #13) |
| T5-AND | 5 | `bc-3399c724-0dda-5b96-a65e-cfed0e21e65a` | RUNNING |
| T5-IOS | 5B | `bc-8df37a86-e69f-539c-9785-bd1e16652d16` | PR OPEN (#15 → integration; await macOS CI) |

## Notes

- Prefer PRs → `cursor/mvp-integration-886f`
- Live NTA polling disabled
- ADRs: 0009 ingest, 0010 registry, 0011 OTP tiny graph
- T5-IOS uses thin URLSession against OpenAPI until T4-KMP shared use cases land (`TODO(T4-KMP)` in `VoyneloApiClient.swift`) <!-- pragma: allowlist secret -->
