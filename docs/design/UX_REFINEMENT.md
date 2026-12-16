# UX refinement notes <!-- pragma: allowlist secret -->

Inspired by Citymapper, Transit, and platform Maps transit modes — applied lightly <!-- pragma: allowlist secret -->
to Voynelo’s native shells without copying competitor branding. <!-- pragma: allowlist secret -->

## Principles <!-- pragma: allowlist secret -->

1. **Glanceable primary job** — Nearby map/list first; one primary action per screen. <!-- pragma: allowlist secret -->
2. **Five destinations max** — bottom navigation stays within Material 3 / iOS comfort
   (Nearby, Favourites, Search, Plan, Live). Coverage, vehicles, and alerts open from Live.
3. **Honest freshness** — SCHEDULED / LIVE_OPERATOR / PREDICTED / STALE / CANCELLED stay
   visually distinct; colour never carries meaning alone.
4. **Platform materials** — iOS tab bar uses ultra-thin material; Android uses Material 3
   navigation + filled icons (no letter glyphs or emoji stars).
5. **Maps are native** — Apple Maps on iOS, Google Maps on Android; list UI always works
   without a map key.
6. **No fabricated live** — empty/offline/keyless states say so; demo/synthetic banners stay.

## Follow-ups

- Optional Liquid Glass APIs behind `#available` when the deployment target rises past iOS 17.
- Device VoiceOver / TalkBack pass on physical hardware (NOT RUN on Linux agents).
