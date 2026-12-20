# ADR 0013 — iOS MapLibre Native and demo tile source

## Status

Accepted (Phase 5, T5-IOS-MAP)

## Context

MVP_SPEC requires a Nearby map/list toggle rendered with MapLibre Native and visible
attribution. API keys must not ship in app binaries, and the README notes that public OSM
tile servers are not a production tile service.

## Decision

| Item | Choice | Rationale |
| --- | --- | --- |
| Renderer | MapLibre Native iOS **7.1.0** | Latest stable SPM tag; Swift API unchanged from 6.x (`import MapLibre`); min iOS 15.5 ≤ app target 17.0 |
| Distribution | SPM `maplibre-gl-native-distribution`, `exactVersion` 7.1.0, revision `51a47dd173ffa4218826e1631b560bb1143f528a` | Pinned in `project.pbxproj` + `Package.resolved`; `scripts/check-ios-pbxproj.sh` fails on drift |
| Tiles (demo/dev) | OpenFreeMap `positron` (light) / `dark` (dark mode) styles | No key or account; OpenStreetMap data, OpenMapTiles schema; neutral basemap per MVP_SPEC |
| Attribution | Always-visible bar under the map + MapLibre "i" button + Settings › Map | "OpenFreeMap © OpenMapTiles · Data © OpenStreetMap contributors" with OSM copyright link |
| Override | Process env `MAP_STYLE_URL` / `MAP_STYLE_URL_DARK` | Accepts `https` or loopback `http` only; rejects URL userinfo (`user:pass@host`); anything else falls back to defaults |

Map markers are limited to stop coordinates published by `GET /v1/stops/nearby` (finite,
in range) plus the query origin. No vehicles, device-GPS puck or ETAs are drawn on the map.
Device location is opt-in and one-shot; denial keeps the synthetic demo origin.

## Consequences

- Production release needs a licensed or self-hosted tile service and a review of
  OpenFreeMap/OSM terms; this is recorded as a release blocker, not solved here.
- Full compile verification requires macOS `xcodebuild` (ADR 0007); Linux checks are
  structural only (pbxproj coherence/parse, `swiftc -parse`).
