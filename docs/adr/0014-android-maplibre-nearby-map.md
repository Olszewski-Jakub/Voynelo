# ADR 0014 — Android MapLibre Native nearby map

## Status

Accepted (Phase 5, T5-AND-MAP)

## Context

MVP_SPEC requires a Nearby map/list toggle with visible attribution and a neutral basemap.
ADR 0013 chose MapLibre Native and OpenFreeMap styles for iOS; Android should match so both
clients show the same basemap and attribution, without shipping API keys.

## Decision

| Item | Choice | Rationale |
| --- | --- | --- |
| Renderer | MapLibre Native Android **13.8.0** (`org.maplibre.gl:android-sdk`) | Latest stable on Maven Central (Dec 2026); minSdk compatible with app minSdk 26; hosted in Compose via `AndroidView` (no shared UI) |
| Tiles (demo/dev) | OpenFreeMap `positron` (light) / `dark` (dark theme) | Same as iOS (ADR 0013); no key; OSM data, OpenMapTiles schema |
| Attribution | Always-visible text strip under the map + MapLibre "i" button and logo | `© OpenStreetMap contributors · © OpenMapTiles · OpenFreeMap · MapLibre` |
| Config | BuildConfig `MAP_STYLE_URL_LIGHT` / `MAP_STYLE_URL_DARK` / `MAP_ATTRIBUTION`, overridable with Gradle `-PmapStyleUrlLight=… -PmapStyleUrlDark=… -PmapAttribution=…` | Region/deployment can change the tile host without UI changes; only `https://` URLs without userinfo are accepted, otherwise the map is disabled with an explanatory empty state |
| Dark mode | Style picked from `VoyneloTheme` colour scheme luminance | Follows system dark mode and any explicit theme override | <!-- pragma: allowlist secret -->

Markers:

- **Stops**: only `GET /v1/stops/nearby` rows with finite, in-range `lat`/`lon`. Rows without
  coordinates stay list-only and the map says how many were omitted.
- **Demo pin**: the synthetic `DemoPins` origin, labelled "Demo pin (not your location)".
  No device location is requested on Android yet.
- **Vehicles**: fetched once when map mode opens (no polling) from the existing demo vehicle
  feed. A marker is drawn only for `LIVE_OPERATOR` rows with finite, in-range coordinates within
  the nearby radius. A STALE feed, missing GPS, PREDICTED/UNKNOWN/STALE rows or a failed request
  produce no markers and an explicit status line.

## Consequences

- Production release still needs a licensed or self-hosted tile service (same blocker as ADR 0013).
- The map itself is not unit-testable on the JVM; marker filtering, bounds and config validation
  live in pure functions with unit tests. Emulator/instrumented map checks need a KVM-capable host.
- Unlike iOS, Android can show vehicle markers, but only under the gating above.
