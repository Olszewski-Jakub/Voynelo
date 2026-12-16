# Phase prompts for Cursor Cloud Agents

Use these after the initial master prompt, each from current main after the preceding PR is reviewed and merged. Avoid concurrent work on contracts or shared architecture. Once stable, Android and iOS UI tasks can run in parallel on separate branches; mark ownership.

## 0. Bootstrap / environment
Read AGENTS.md and MVP spec. Set up pinned JDK 21, Gradle wrappers/version catalog, backend and KMP projects, Xcode project, Compose, local PostGIS, minimal health endpoint, tests, Make targets and Linux/macOS GitHub Actions. Check .cursor scripts under actual Cursor environment. Build from a clean checkout. Return tool versions, exact commands and tests (iOS only with actual macOS result). No live credentials.

## 1. Feed registry and schedules
Implement schema and registry validation, synthetic GTFS fixture and tiny test geography, GTFS parser/validator, atomic snapshot import, canonical IDs, PostGIS indexes, service calendars and 24+ hour times/DST tests. Build nearest stop/search/route/timetable endpoints. Add licence/attribution metadata and feed health metrics. No duplicate overlapping sources. Run integration and smoke tests. <!-- pragma: allowlist secret -->

## 2. Realtime, departures and history
Implement GTFS-RT adapter supporting trip updates, vehicles and alerts where supplied. Match static revision/trip instance, reject stale or out-of-order data, distinguish cancellations and unknown status, handle missing GPS, TTL/backoff/errors and quotas. Tests with synthetic protobuf messages/recorded permitted fixtures. Implement departure API merging schedule and official predictions, simple explicitly marked estimation only if justified; partition/retain public vehicle history. Add provider source timestamps. Live NTA validation is opt-in and requires real credentials; unavailable coverage must be reported honestly. <!-- pragma: allowlist secret -->

## 3. Routing
Implement pinned OTP graph build/serve from small fixture and optional full Ireland snapshots with OSM and deduplicated GTFS. Use private GraphQL adapter, versioned REST journey API, real itinerary legs, walking/transfer paths, arrive-by/depart-at, unsupported region and no-route handling. Verify GTFS-RT ID matching and update lifecycle, avoid sending raw key to clients. Test fixture route end-to-end; document full graph memory/build duration as measurements only if actually tested. <!-- pragma: allowlist secret -->

## 4. Shared mobile foundation
Create typed KMP network/domain/storage/state modules (Ktor, Koin, Room KMP, Control compatibility) and use cases for nearby, departures, routes, journey planning, search, live viewport, favourites, settings. Offline cache semantics and location permission abstractions. Stable API contract, common tests and typed errors. No hardcoded providers, no secrets.

## 5A. Android native UI
Own mobile/androidApp and its Android tests; coordinate changes to shared contracts through review. Build Material 3 native screens, MapLibre map, permission fallback, nearby/departures, planner and result detail, route/trip/vehicle details, favourites, alerts, offline states, accessibility and dark mode. Run compile and unit tests; emulator screenshots/interaction tests if supported. Use synthetic server mode and prevent fake live data.

## 5B. iOS native UI
Own mobile/iosApp and its iOS tests. Build SwiftUI screens, MapLibre map, location permission, native adaptive materials, journey/stop/vehicle details, favourites, offline/empty/error states, accessibility, dark mode. Do not claim Linux builds iOS: configure macOS runner and obtain real xcodebuild/simulator checks. Keep platform-specific UI separate; reuse KMP domain.

## 6. Ireland validation and release candidate
Validate official NTA catalogue, licence, fair-use quota, actual auth/header/payload and static/realtime matching with dev key only, bounded sampling. Generate coverage report by operator/mode/region/capability. Prioritise Dublin, Galway, Cork, Limerick, Waterford and intercity validation. Add supplementary Irish Rail/Luas only when proven needed; prevent duplicate schedules/positions. Document verified/unverified coverage. Prepare deployment Compose, health checks, protected data services, backups and restoration, retention, privacy and source attribution. Test stale/offline/disruption/denied-location states and final app CI. Produce release checklist, NOT production deployment.

## 7. Quality / bug fixing agent
Audit every requirement and execute clean checkout bootstrap, deterministic smoke tests, typechecks, backend/Android/KMP tests and macOS CI if available. Identify false LIVE claims, incorrect time conversion, duplicate sources, malformed payload risks, broken native screens, missing attribution and secrets leakage. Fix highest-priority issues with regression tests. Report measured results and blockers. Do not expand scope. <!-- pragma: allowlist secret -->
