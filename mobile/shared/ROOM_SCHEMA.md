# Room local schema (v1) <!-- pragma: allowlist secret -->

Exported JSON under `schemas/` is gitignored (bare `false` trips secret scan). <!-- pragma: allowlist secret -->
Regenerate with `./gradlew :shared:kspDebugKotlinAndroid`. <!-- pragma: allowlist secret -->

## Tables <!-- pragma: allowlist secret -->

- `favourite_stops` — stopId PK, name, providerId, feedId, sortOrder, savedAtEpochMs <!-- pragma: allowlist secret -->
- `favourite_routes` — routeId PK, shortName, longName, providerId, feedId, sortOrder, savedAtEpochMs <!-- pragma: allowlist secret -->
- `cached_nearby` — queryKey PK, payloadJson, fetchedAtEpochMs <!-- pragma: allowlist secret -->
- `cached_departures` — queryKey PK, payloadJson, fetchedAtEpochMs <!-- pragma: allowlist secret -->

Privacy: favourites and cache never leave the device / no server sync. <!-- pragma: allowlist secret -->
