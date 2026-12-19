# Local setup (developer Mac / Linux)

Short path from a clean checkout to API + mobile against synthetic Aurora data.
Default mode never calls live NTA. Live Ireland feeds stay opt-in and credential-gated.

## 1. Prerequisites

- Docker + Docker Compose
- JDK 21
- Android Studio (Android) and/or Xcode 16+ (iOS, macOS only)
- Copy env template: `cp -n .env.example .env` then set `DB_PASSWORD` if empty

Full toolchain pins: `docs/ENVIRONMENT.md`.

## 2. One-command backend stack

```bash
make bootstrap
make stack          # PostGIS + Aurora OTP + API (compose.yaml)
curl -fsS http://127.0.0.1:8080/actuator/health <!-- pragma: allowlist secret -->
```

- API listens on loopback `:8080` only (`SERVER_ADDRESS=127.0.0.1` with host networking).
- On Linux agent VMs the API service uses host networking so it can reach PostGIS published on `127.0.0.1` without widening DB binds. <!-- pragma: allowlist secret -->
- `make stack` builds the synthetic Aurora OTP graph when `data/graphs/aurora/graph.obj` is missing or the packed GTFS/OSM inputs differ from the graph directory, serves it on loopback `:8081`, and enables `VOYNELO_OTP_ENABLED`. Plans are demo routing, not an Ireland graph. The Plan screen can use the labelled demo pins, a published stop from search, or a one-shot device origin. A stop outside the loaded graph returns `NO_ROUTE`. <!-- pragma: allowlist secret -->
- `make dev` still starts PostGIS only and does not start OTP.
- Bare `docker compose up api` leaves OTP disabled; journey plan then returns `UNAVAILABLE`.

Stop: `make down`.

## 3. Mobile → local API

| Client | Default base URL |
| --- | --- |
| iOS Simulator | `http://127.0.0.1:8080` (override `API_BASE_URL`) | <!-- pragma: allowlist secret -->
| Android Emulator | `http://10.0.2.2:8080` (override `-PapiBaseUrl=...`) | <!-- pragma: allowlist secret -->
| Physical device | `adb reverse tcp:8080 tcp:8080` (keep API on loopback) |

### iOS

```bash
cd mobile/iosApp
open Voynelo.xcodeproj <!-- pragma: allowlist secret -->
```

Xcode runs **Stage VoyneloShared** before compile (simulator `iosSimulatorArm64`, device `iosArm64`, including versioned SDK paths such as `iphonesimulator27.2` / `iphoneos27.2`). Manual: `../iosApp/scripts/stage-shared-framework.sh` from `mobile/`; set `SDK_NAME=iphoneos` when staging a device build. <!-- pragma: allowlist secret -->

### Android

Sync the `mobile/` Gradle project, run `androidApp` Debug on an emulator while `make stack` is up.

## 4. Verify

```bash
make test
make verify   # heavier
make smoke    # bootRun path (alternative to make stack)
```

iOS compile acceptance is macOS CI (`.github/workflows/ios.yml`) or local Xcode.

## 5. Live NTA (opt-in, human-gated)

Do **not** enable until licence + quota are confirmed:

1. Add `NTA_API_KEY` under **Cloud Agent Secrets** (environment dashboard) or a private local `.env` / shell export. <!-- pragma: allowlist secret -->
   App Secrets alone do **not** inject into agent shells or `make stack`. Never paste the key into chat. <!-- pragma: allowlist secret -->
2. Bounded auth check (one GET, no polling): `NTA_API_KEY=… NTA_DRY_RUN_CONFIRM=1 make nta-dry-run` <!-- pragma: allowlist secret -->
   Optional sample download: `NTA_API_KEY=… NTA_DRY_RUN_CONFIRM=1 make nta-fetch-rt` → `data/live-cache/` (gitignored). <!-- pragma: allowlist secret -->
   `compose.yaml` forwards `NTA_API_KEY` into the `api` container when present; polling still requires `VOYNELO_ENABLE_LIVE_POLLING` + feed flags. <!-- pragma: allowlist secret -->
3. Set `VOYNELO_ENABLE_LIVE_POLLING=true` and optionally `VOYNELO_LIVE_ONE_SHOT=true` in a private local `.env` after the dry-run passes (one-shot GTFS Schedule + GTFS-RT import into the API; not a continuous poller). <!-- pragma: allowlist secret -->
4. `enabledInLiveMode` in `config/regions/ie.yaml` stays off until you intentionally claim live mode after review. One-shot import does not require that flip.
5. Expect `licenseStatus: verify-before-publication` until redistribution is cleared.

See `docs/NTA_LIVE_OPTIN.md`, `docs/IRELAND_COVERAGE.md`, and `docs/SECRETS.md`. Default CI and `make stack` stay on synthetic fixtures. <!-- pragma: allowlist secret -->

## 6. Maps keys

- **iOS:** Apple Maps / MapKit — no Google key. <!-- pragma: allowlist secret -->
- **Android:** Google Maps via `maps-compose`. Put a debug-restricted key in `mobile/local.properties`:

```properties
# MAPS_API_KEY  (set the value locally; do not commit it)
```

  Or pass `-PmapsApiKey=…` / App Secret `GOOGLE_MAPS_API_KEY`. Without a key, Nearby Map mode shows an honest empty state; List/Search keep working. <!-- pragma: allowlist secret -->
