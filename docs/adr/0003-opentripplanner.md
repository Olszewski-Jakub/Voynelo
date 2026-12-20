# ADR 0003 — OpenTripPlanner behind an adapter

## Status

Accepted (Phase 0)

## Context

Routing must use a real engine; inventing itineraries is forbidden.

## Decision

Expose `RoutingEngine` and ship an OTP2 adapter scaffold using pinned image
`opentripplanner/opentripplanner:2.10.0`. Disable by default. Return
`Unavailable` when OTP is off or unreachable.

## Consequences

- No nationwide OSM download during routine startup
- Journey GraphQL planning implemented in Phase 3 (see ADR 0011)
