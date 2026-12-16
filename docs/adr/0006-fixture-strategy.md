# ADR 0006 — Development fixture strategy <!-- pragma: allowlist secret -->

## Status

Accepted (Phase 0)

## Context

Default development/CI must not hit live provider APIs. <!-- pragma: allowlist secret -->

## Decision

`VOYNELO_DATA_MODE=fixture` by default. Synthetic fixtures under `fixtures/` <!-- pragma: allowlist secret -->
and synthetic region YAML. Live NTA access remains opt-in with credentials.

## Consequences

- Deterministic tests without secrets
- Honest coverage/capability reporting
