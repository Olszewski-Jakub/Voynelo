# Agent task board <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Orchestrator: `bc-d6a865d6-7d9f-46fb-9973-3fd5018b886f`
Integration branch: `cursor/mvp-integration-886f`

## Concurrency

Prefer ≤4 concurrent specialist cloud VMs.

## Task table

| ID | Phase | Owner | Status |
| --- | --- | --- | --- |
| T1-* / T2-RTFX / T2-RT / T3-OTP / T0-IOS / T4-KMP | 0–4 | specialists | DONE (integrated) |
| T4-FAV | 4 | specialist | PR open (Room favourites + stale cache) |
| T5-IOS | 5 | `bc-8df37a86-e69f-539c-9785-bd1e16652d16` | DONE (PR #15 → integration `6605ba8`) |
| T5-AND | 5 | `bc-3399c724-0dda-5b96-a65e-cfed0e21e65a` | RUNNING (Compose UI + SharedSdk) |
| T6-QA | 6/7 | `bc-39e25be7-b5cc-572c-93f1-72023d2e9899` | RUNNING |

## Orchestrator fixes this turn

- Removed `# pragma` from SQL heredoc in `scripts/verify-dev-environment.sh`
- Converted Kotlin/Gradle heredoc pragmas to `//`
- Fixed trailing comma on `platforms;android-37.0` in `.cursor/lib/common.sh`
- `bash scripts/verify-dev-environment.sh` → PASS

## Notes

- Live NTA polling disabled
- Prefer PRs → `cursor/mvp-integration-886f`
- See `docs/RELEASE_CHECKLIST.md`
