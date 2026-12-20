# ADR 0015 — Apple Maps (MapKit) for iOS Nearby

## Status
Accepted (supersedes ADR 0013 MapLibre / OpenFreeMap tiles for iOS)

## Context
The MVP asked for native maps: Apple Maps on iOS and Google Maps on Android.
MapLibre + OpenFreeMap was a temporary keyless basemap. Product direction is
platform-native rendering with Liquid Glass / system materials on iOS.

## Decision
- Use SwiftUI `Map` + MapKit for the Nearby map.
- Markers only for API-published stop coordinates and the query origin.
- Never invent vehicle GPS, live puck tracking, or ETAs on the map.
- Attribution names Apple Maps; transit attribution remains from the coverage API.
- Remove the MapLibre SPM dependency from the iOS target.

## Consequences
- No third-party tile URL or map token on iOS.
- Linux agents still cannot `xcodebuild`; macOS CI / local Xcode verifies compile.
- Android maps remain a separate decision (Google Maps; see follow-on ADR).
