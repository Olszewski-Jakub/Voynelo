# UX refinement notes <!-- pragma: allowlist secret -->

Inspired by Citymapper, Transit, and platform Maps transit modes — applied lightly <!-- pragma: allowlist secret -->
to Voynelo’s native shells without copying competitor branding. <!-- pragma: allowlist secret -->

## Principles <!-- pragma: allowlist secret -->

1. **Glanceable primary job** — Nearby map/list first; one primary action per screen. <!-- pragma: allowlist secret -->
2. **Five destinations max** — bottom navigation stays within Material 3 / iOS comfort
   (Nearby, Favourites, Search, Plan, Live). Coverage, vehicles, and alerts open from Live.
3. **Honest freshness** — SCHEDULED / LIVE_OPERATOR / PREDICTED / STALE / CANCELLED stay
   visually distinct; colour never carries meaning alone.
4. **Platform materials** — iOS uses Liquid Glass (`glassEffect`) on iOS 26+ SDKs with
   `.ultraThinMaterial` fallback; Android uses Material 3 navigation + filled icons
   (no letter glyphs or emoji stars). <!-- pragma: allowlist secret -->
5. **Maps are native** — Apple Maps on iOS, Google Maps on Android; list UI always works
   without a map key.
6. **No fabricated live** — empty/offline/keyless states say so. Nearby/search captions follow published provider ids: labelled synthetic packs stay labelled; operator snapshots are not called synthetic.

## Shipped (this tip) <!-- pragma: allowlist secret -->

- iOS: `LiquidGlass.swift` — `#if compiler(>=6.2)` + `#available(iOS 26, *)` for shaped
  overlays (selected-stop sheet, Live hub rows); tab bar prefers system chrome on iOS 26
  and material on earlier OS; Reduce Transparency → opaque fill. <!-- pragma: allowlist secret -->
- Android: Live hub tonal `surfaceContainerLow` sections; Favourites reorder uses
  Material arrow icons; Vehicles copy points at Nearby Google Maps (no MapLibre leftover). <!-- pragma: allowlist secret -->
- Nearby/search origin copy uses a fixed demo pin (not GPS). After results load, captions follow published provider ids. <!-- pragma: allowlist secret -->
- Plan can keep the labelled demo pins, pick a published stop from search, or use a one-shot device origin. Stops without coordinates cannot be selected. The default OTP graph remains the Aurora demo.
- Plan results show service alerts that match the itinerary route or stops. An unloaded alerts feed is labelled unavailable, not all-clear.

## Follow-ups <!-- pragma: allowlist secret -->

- Deeper transit live-map overlays (vehicles on map) once feed density justifies it.
- Device VoiceOver / TalkBack pass on physical hardware (NOT RUN on Linux agents).
