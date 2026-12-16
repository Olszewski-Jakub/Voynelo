# ADR 0005 — Regional configuration

## Status

Accepted (Phase 0)

## Context

Ireland is first, but modules must remain country-agnostic.

## Decision

Declarative YAML manifests under `config/regions/` with validated schema.
Synthetic `xx-aurora` proves non-Ireland loading. Live polling remains opt-in.

## Consequences

- Invalid manifests fail fast at startup/validation
- Provider credentials referenced by env name, never committed
