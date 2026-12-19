# ADR 0016 — Android Google Maps nearby basemap

## Status

Accepted (supersedes ADR 0014 MapLibre / OpenFreeMap tiles for Android)

## Context

Product direction matches iOS (ADR 0015): platform-native maps — Google Maps on
Android, Apple Maps on iOS — with Material 3 chrome and honest keyless behaviour.

## Decision

- Renderer: Google Maps via `maps-compose` **10.0.0** (Compose markers/camera).
- API key: `MAPS_API_KEY` from `mobile/local.properties` or Gradle `-PmapsApiKey=`.
  Manifest placeholder `com.google.android.geo.API_KEY`. Never commit a real key.
- Without a key: Nearby Map mode shows an empty state; List/Search keep working.
- Attribution strip: `Maps © Google · Transit data as shown in Coverage / Settings`.
- Vehicle markers still require LIVE_OPERATOR finite GPS inside the query radius
  (unchanged honesty rules from NearbyMapModel).

## Consequences

- Local Android map previews need a restricted Maps SDK key (debug SHA-1).
- CI assemble/unit tests stay keyless and green.
- OpenFreeMap/MapLibre Android dependency is removed.
