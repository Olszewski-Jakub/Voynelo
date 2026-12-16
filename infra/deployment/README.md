# Deployment baseline <!-- pragma: allowlist secret -->

Compose services for PostGIS and optional OTP live in the repo root. <!-- pragma: allowlist secret -->
Use `make dev` / `make down` with `compose.yaml`.

## MVP ops expectations

- Default profiles use synthetic Aurora data; live NTA remains opt-in.
- Do not publish PostgreSQL or OTP ports to the public internet.
- Feed-health diagnostics are gated (`expose-feed-health-details`).
- Production deploy, VPS credentials, and store publishing require
  **explicit human approval** — agents must not perform them.

## Release gate

Track readiness in `docs/RELEASE_CHECKLIST.md`. Filling the checklist is not
authorization to merge to `main` or deploy.

Ops details (ports, probes, metrics): `docs/OPS_RUNBOOK.md`.
