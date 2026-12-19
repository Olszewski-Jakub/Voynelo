# Voynelo architecture (Phase 0) <!-- pragma: allowlist secret -->

## Overview

Voynelo is an accountless multimodal public transport application. Ireland is the <!-- pragma: allowlist secret -->
initial market. Country-specific details live in declarative region manifests
under `config/regions/`; reusable modules must not hardcode Ireland rules.

Phase 0 establishes the engineering foundation only. Journey planning, GTFS
import, realtime reconciliation and full mobile product UI arrive in later
phases.

## Modular monolith (backend)

Kotlin / JVM 21 Spring Boot modular monolith:

| Module | Responsibility |
| --- | --- |
| `backend/domain` | Canonical IDs, feed types, freshness vocabulary, capabilities |
| `backend/region-config` | YAML manifest loading and validation |
| `backend/registry` | In-memory provider registry + coverage/capability projections |
| `backend/persistence` | Flyway migrations + registry sync to PostgreSQL/PostGIS |
| `backend/routing` | `RoutingEngine` boundary + OTP adapter scaffold |
| `backend/api` | Versioned REST, errors, correlation IDs, OpenAPI annotations |
| `backend/app` | Spring Boot assembly, configuration, actuators |

Implemented HTTP surface:

- `GET /v1/coverage`
- `GET /v1/capabilities?region=`
- `GET /v1/routing/status`
- `GET /actuator/health` (liveness/readiness)

Live provider polling is disabled by default (`VOYNELO_ENABLE_LIVE_POLLING=false`). <!-- pragma: allowlist secret -->

## Regional configuration

Manifest schema (`schemaVersion: 1`) validates region identity, timezone,
locales, currency, providers, feeds, HTTPS/file URLs, auth secret references,
refresh/freshness thresholds and static/realtime associations.

Fixtures: <!-- pragma: allowlist secret -->

- `config/regions/ie.yaml` — Ireland (live feeds inactive)
- `config/regions/xx-aurora.yaml` — synthetic non-Ireland region

## Persistence

PostgreSQL 16 + PostGIS 3.5 via Compose. Flyway migrations create registry
foundation tables only (regions, providers, feeds, versions, import runs,
health). Full GTFS schema is Phase 1.

## Routing

OpenTripPlanner 2.10.0 image is pinned and pulled at install time. OTP is not
started by `make dev`. The adapter never fabricates itineraries.

## Mobile

Kotlin Multiplatform shared module (`mobile/shared`) with:

- Ktor networking, Koin DI, Kotlin Serialization
- Control (`at.florianschuster.control`) for coverage state
- Room favourites + schedule cache (Android `favouritesDatabaseBuilder(context)`; iOS `favouritesDatabaseBuilder()` via `SharedSdkIos` / `DeviceFavouritesStore`) — local-only, no server sync
- Native Android (`com.sethlen.voynelo`) Jetpack Compose UI <!-- pragma: allowlist secret -->
- Native iOS (`com.sethlen.voynelo`) SwiftUI foundation <!-- pragma: allowlist secret -->

## Verification boundaries

| Surface | Linux | macOS CI |
| --- | --- | --- |
| Backend + PostGIS + smoke | Verified here | N/A |
| Shared KMP JVM/Android tests | Verified here | N/A |
| Android debug APK | Verified here | N/A |
| iOS / Kotlin-Native framework | NOT RUN | Configured in `.github/workflows/ios.yml` |
