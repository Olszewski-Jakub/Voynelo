# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Prefer ≤4 concurrent specialist cloud VMs.

## Task table

| ID | Phase | Owner | Branch | Status | Depends on | Acceptance |
| --- | --- | --- | --- | --- | --- | --- |
| T1-GTFS | 1 | `bc-ceed9552-56a5-5b70-a3ac-db5c5b35ef2a` | synthetic-gtfs | DONE | T0 | Synthetic GTFS <!-- pragma: allowlist secret --> |
| T1-REG | 1 | `bc-167f672f-a28c-5ac2-a4f9-ec50e27b0f5e` | registry-health | DONE (integrated) | T0 | Feed health + attribution |
| T1-ING | 1 | `bc-b98accac-818b-55ea-aa76-f92e540bf01c` | gtfs-ingestion | DONE (integrated) | T1-GTFS | Schedule APIs <!-- pragma: allowlist secret --> |
| T2-RTFX | 2 | orchestrator | gtfsrt packs | DONE (integrated) | T1-GTFS | Synthetic RT packs <!-- pragma: allowlist secret --> |
| T2-RT | 2 | `bc-994749a7-83ad-57bd-8852-6a6562cf6741` | phase-2-gtfsrt-adapter-886f | RUNNING | T1-ING + T2-RTFX | RT adapter + merged departures |
| T3-OTP | 3 | `bc-5a3f1c29-a120-57ed-8b96-d9d944c38f39` | phase-3-otp-tiny-graph-886f | DONE (integrated) | T1-GTFS | Tiny OTP + plan smoke |
| T0-IOS | 0/5 | `bc-5c404bbd-6956-5382-b892-fd018b78fb30` | ios-swift-fix | DONE — green [49825021727](https://github.com/Olszewski-Jakub/Voynelo/actions/runs/49825021727) <!-- pragma: allowlist secret --> | T0 | Xcode green (PR #11 @ 20cb64d) |
| T4-KMP | 4 | `bc-5d408553-c924-53dd-b6cb-ed23de37b0b0` | phase-4-kmp-nearby-886f | RUNNING | T1-ING | Shared nearby/departures clients |

## Notes

- Prefer PRs → `cursor/mvp-integration-886f`
- Live NTA polling disabled
- ADRs: 0009 ingest, 0010 registry, 0011 OTP tiny graph
