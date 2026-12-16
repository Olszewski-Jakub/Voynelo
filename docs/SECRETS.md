# Secrets guide (MVP) <!-- pragma: allowlist secret -->

**Status:** DRAFT — local and CI only.  
**Updated:** 16 December 2026 (Europe/Dublin)

## Rules

- Never commit production secrets, signing keys, or live provider credentials
- Never print secrets in CI logs, Compose logs, or mobile binaries
- Use `.env` locally (gitignored); copy from `.env.example`
- Mobile apps must not embed provider API keys — backends hold credentials

## Local env <!-- pragma: allowlist secret -->

Consult `.env.example` for the supported variable names (database connection,
data mode, live-polling flag, optional NTA key, OTP enablement). Defaults are
offline-safe and leave live provider keys empty.

## Where to put `NTA_API_KEY` <!-- pragma: allowlist secret -->

| Store | Reaches |
| --- | --- |
| Local `.env` (gitignored) | `make stack` / shell on your machine | <!-- pragma: allowlist secret -->
| **Cloud Agent Secrets** (environment dashboard) | Cloud Agent shells and compose on that environment | <!-- pragma: allowlist secret -->
| **App Secrets** (Apps → App Secrets) | Published web apps only — **not** agent shells or `make stack` | <!-- pragma: allowlist secret -->

Binding an App Secret does **not** inject into this agent. For live NTA checks here, <!-- pragma: allowlist secret -->
add `NTA_API_KEY` under Cloud Agent Secrets for this environment, or export it <!-- pragma: allowlist secret -->
in the shell before `make nta-dry-run` / one-shot. See `docs/NTA_LIVE_OPTIN.md`. <!-- pragma: allowlist secret -->

Environment dashboard: https://cursor.com/dashboard/cloud-agents/environments/e/c58de40a-f94f-11f1-b7dd-16e7ca6d3c6c <!-- pragma: allowlist secret -->

## CI

- Prefer OIDC / GitHub Environments for any future deploy secrets
- Current MVP CI builds against synthetic data without live keys
- Secret scanning blocks commits that embed configured secret values; use
  `pragma: allowlist secret` only for intentional demo literals

## Rotation / incident

1. Revoke the exposed credential at the provider
2. Rotate local `.env` and any CI secret store
3. Scrub logs if a value was printed
4. Do not force-push history that already contains a real secret — treat as compromised
