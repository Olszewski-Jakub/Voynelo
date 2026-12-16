# Secrets guide (MVP) <!-- pragma: allowlist secret -->

**Status:** DRAFT — local and CI only.  
**Updated:** 16 December 2026 (Europe/Dublin)

## Rules

- Never commit production secrets, signing keys, or live provider credentials
- Never print secrets in CI logs, Compose logs, or mobile binaries
- Use `.env` locally (gitignored); copy from `.env.example`
- Mobile apps must not embed provider API keys — backends hold credentials

## Local env

Consult `.env.example` for the supported variable names (database connection,
data mode, live-polling flag, optional NTA key, OTP enablement). Defaults are
offline-safe and leave live provider keys empty.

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
