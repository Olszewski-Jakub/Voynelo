# ADR 0001 — Modular monolith

## Status

Accepted (Phase 0)

## Context

Voynelo needs clear ownership boundaries without microservice operational cost. <!-- pragma: allowlist secret -->

## Decision

Use a Spring Boot modular monolith with Gradle modules for domain, region
config, registry, persistence, routing, API and app assembly.

## Consequences

- Simple local Compose topology (PostGIS + optional OTP + backend)
- Clear dependency direction for later extraction if needed
- Avoids Kafka/NATS/Kubernetes for MVP
