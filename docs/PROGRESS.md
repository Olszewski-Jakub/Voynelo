# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 16 December 2026 (Europe/Dublin)
Tip: `97215c4`

## Just integrated

- #25 T5-IOS-RT: Live tab, GPS-only vehicles, service alerts, RealtimeIosFacade
- #26 T5-IOS-FAV: DeviceFavouritesStore + SharedSdk Room; LocalFavouritesStore removed
- pbxproj: SharedSdkHost id 16 (avoid collision with RealtimeService 12)

## Remaining P0

- T5-AND-RT Android vehicles/alerts Compose
- Tip macOS ios CI green on `97215c4`

## Verification

| Gate | Result |
| --- | --- |
| pbxproj source coherence | PASS (22 Swift sources) |
| FavouritesRepositoryTest + RealtimeRepositoryTest | PASS |
| xcodebuild | NOT RUN — Linux; macOS CI |
