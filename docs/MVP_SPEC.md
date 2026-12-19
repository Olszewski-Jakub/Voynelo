# MVP specification

## Product
Voynelo, developed by Sethlen. Tagline: Go anywhere. Know when. Independent of transport operators. Ireland is the initial region; avoid implying NTA or government endorsement. Product name provisional until EU trademark/domain checks completed. <!-- pragma: allowlist secret -->

## User journeys
1. Launch without authentication; explain location permission once, provide manual place/stop search if denied.
2. Nearby screen: map/list toggle, current location (if given), nearby stops sorted by distance, countdown and exact departure time, route/headsign/platform when available, explicit source/live state and stale indicator.
3. Journey planner: origin/destination from search or location, leave now / depart at / arrive by, alternatives, leg-by-leg travel timeline, walking, transfers, total duration, route/mode, disruptions, no-route/error states. Do not invent fares.
4. Stops/routes: route search, stop details, departure boards and timetables, stop sequence and route geometry.
5. Live tracking: viewport-bound vehicle markers and route filtering only when fresh actual positions exist; show timestamp; offline/stale state visible.
6. Favourites: locally save/delete/reorder stops, routes and destinations; persist across launches; cached departure information visibly timestamped.
7. Settings: language-ready strings, metric units, accessibility, data sources and attribution/privacy information. Dark mode and native accessibility.
8. Operator disruption list: use real structured alerts where supported. No alert capability shown as unavailable, not as "all clear".

## Architecture / API contract
Back end modules: configuration, registry, ingestion, canonical domain, storage, realtime, departures, routing, search, monitoring, API. Standard DTOs independent of provider identifiers and mobile platforms. PostGIS for geographic query; indexed effective service times and trip references. Start with no cache dependency; add only after evidence.

Endpoints (versioned and documented via OpenAPI):
- GET /v1/coverage
- GET /v1/capabilities?region=ie
- GET /v1/stops/nearby?lat=...&lon=...&radiusM=...
- GET /v1/stops/{id}
- GET /v1/stops/{id}/departures
- GET /v1/routes/{id}
- GET /v1/trips/{id}
- GET /v1/vehicles?bbox=...
- GET /v1/search?q=...
- GET /v1/disruptions
- POST /v1/journeys/plan
- GET /actuator/health (readiness/liveness scoped)
- Protected diagnostics or local dev-only feed health UI.

API fields: namespaced/canonical ID, route, mode, destination/headsign, operating timezone, planned and estimated time as ISO timestamps, data origin, observed/update timestamps, freshness, cancellation, optional uncertainty range, geometry. Fields requiring unavailable data must be nullable or absent. Define clear error envelope and bounded request sizes. Use exact lat/lon order and documented time interpretation.

## Data
Use NTA GTFS static catalog + validated realtime matching source. The UI shall reflect verified provider capabilities; static schedules can cover operators without realtime. Do not ingest overlapping all-operators and realtime-compatible GTFS blindly. Establish deterministic per-agency precedence/matching and static revision associations. OTP must use matching IDs and load a deduplicated graph from an approved snapshot. For the Ireland release test Dublin, Galway, Cork, Limerick, Waterford and an intercity journey against known timetables; report actual documented operator coverage. Add supplemental Irish Rail/Luas only if gaps justify it and reliable reconciliation is achieved.

Official source references (verify each endpoint, licences, formats, auth and current quota before live access):
- https://developer.nationaltransport.ie/
- https://developer.nationaltransport.ie/GTFS
- https://www.transportforireland.ie/transitData/Data/GTFS_All.zip
- https://www.transportforireland.ie/transitData/Data/GTFS_Realtime.zip
- https://api.nationaltransport.ie/gtfsr/v2/TripUpdates
- https://api.nationaltransport.ie/gtfsr/v2/Vehicles
- https://api.irishrail.ie/realtime/
- https://data.gov.ie/dataset/luas-forecasting-api
- https://gtfs.org/
- https://docs.opentripplanner.org/en/latest/
- https://download.geofabrik.de/europe/ireland-and-northern-ireland.html

## UI design
Native iOS: SwiftUI navigation stack, tab bar, map/sheet, system typography, adaptive materials including Liquid Glass where OS version permits, fallback on older supported versions. Native Android: Material 3 Expressive where stable and compatible, adaptive layout, bottom navigation, dynamic colour with Voynelo fallback. Use shared semantic theme tokens, system iconography where suitable and accessible text contrast; show live vs scheduled in text and colour. Brand deep teal #073F3C, aqua #5EEAD4; use neutral map/background. No custom replicas of Google Maps/Citymapper/TFI Live. Mockups are illustrative visual direction, not a source of real transit information. All lists need loading, empty, offline, stale and error states. <!-- pragma: allowlist secret -->

## Definition of MVP done
- From clean checkout, documented fixture setup and deterministic E2E smoke works with no secrets. <!-- pragma: allowlist secret -->
- Live NTA ingestion performed in explicitly enabled dev environment after credential/terms confirmation; actual coverage report, source attribution and stale fallback verified. No claim of live verification when key absent.
- Route planner, nearby, departure board, map, details and favourites work in both mobile clients. Native iOS is built on a real macOS CI runner; Android APK/debug build and appropriate tests produced.
- No crash on location denial, unsupported area, offline network, canceled trip, missing vehicle data, or stale data.
- Postgres migrations, graph build/version/rollback, bounded history retention, health diagnostics, CI, backup/restore runbook, config validation, secrets guide, manual release checklist and privacy gaps documented.
- Production readiness is a separate review: actual full-Ireland graph memory, provider quota and format, data terms, maps licensing, app signing and store requirements.
