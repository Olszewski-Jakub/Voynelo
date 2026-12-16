# ADR 0008 — Dependency versions

## Status

Accepted (Phase 0)

## Context

Environment pins JDK 21, Gradle 9.9.4, AGP 9.5.3, Compose BOM 2026.12.00,
Kotlin 2.5.0 (verified by toolchain probe).

## Decision

| Component | Version | Rationale |
| --- | --- | --- |
| Kotlin | 2.5.0 | Verified by environment compile probe |
| Spring Boot | 3.5.16 | Stable 3.5 line; Kotlin artifacts forced to 2.5.0 |
| AGP | 9.5.3 | Environment pin; Compose BOM compatible |
| Compose BOM | 2026.12.00 | Environment pin; requires compileSdk 37.1 |
| Ktor | 3.3.0 | Stable KMP client aligned with Kotlin 2.x |
| Koin | 4.1.0 | Stable DI for KMP |
| Control | 2.1.0 | Compatible KMP MVI library |
| Room | 2.8.5 | KMP runtime available |
| OTP | 2.10.0 | Pinned stable container |
| PostGIS image | 16-3.5 | Environment pin |
| springdoc | 2.8.14 | Boot 3.x OpenAPI UI |
| gtfs-realtime-bindings | 0.0.8 (MobilityData) | Pinned Java protobuf classes for GTFS-RT (T2-RT) |

Spring Boot 4.x was considered but deferred: Boot 3.5.16 is mature and
sufficient; Kotlin alignment is handled via resolution strategy.
