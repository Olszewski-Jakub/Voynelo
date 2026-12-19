# Development environment <!-- pragma: allowlist secret -->

Day-to-day local API + mobile steps: [`docs/LOCAL_SETUP.md`](LOCAL_SETUP.md).

Cloud agents use the repository-managed setup in `.cursor/environment.json`.

| Phase | Command | When it runs |
| --- | --- | --- |
| Base install | `bash .cursor/base-install.sh` | Once per environment build, before `install` |
| Install | `bash .cursor/install.sh` | Every environment build, after checkout |
| Start | `bash .cursor/start.sh` | Every agent boot |

Both install scripts are idempotent. They skip downloads that are already present and verified. Start brings Docker and the fixture database up only when they are not already running. <!-- pragma: allowlist secret -->

The default data mode is `VOYNELO_DATA_MODE=fixture`. Live provider polling stays off. No API key is required. <!-- pragma: allowlist secret -->

## System requirements

- Ubuntu 24.04 x86_64 with passwordless `sudo`
- About 8 GB free disk for the JDK, Android SDK, Gradle cache, and the two pinned container images
- No systemd. The scripts start `dockerd` directly
- No KVM. Android compilation does not need an emulator

This was verified on Ubuntu 24.04.5 with 12 GB used after installation on a 254 GB disk. <!-- pragma: allowlist secret -->

## Pinned tools

Versions below are the ones installed and checked on 16 December 2026 (Europe/Dublin).

| Tool | Version |
| --- | --- |
| OpenJDK | 21.0.13.1 (21.0.13.1+2-1-24.04.1-Ubuntu), `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` |
| Gradle | 9.9.4 at `/opt/gradle/gradle-9.9.4` |
| Python | 3.12.3 |
| Git | 2.43.0 |
| curl | 8.5.0 |
| jq | 1.7 |
| Make | 4.3 |
| UnZip | 6.00 |
| PostgreSQL client | 16.16 (`psql`) | <!-- pragma: allowlist secret -->
| Docker Engine | 29.10.2 |
| containerd | 2.4.3 |
| Docker Buildx | 0.39.1 |
| Docker Compose | 5.8.1 |
| Android command-line tools | 24.0 (`commandlinetools-linux-17093898`) |
| Android CLI reported by `sdkmanager --version` | 1.1.17205650 |
| Android platform-tools | 37.0.3 |
| Android platforms | `platforms;android-36`, `platforms;android-37.0` |
| Android build-tools | 36.0.0 and 37.0.0 |
| PostGIS image | `postgis/postgis:16-3.5` (`sha256:94146ac37bc61e2322f88016056c5920729cb8c64c8542ed590af8fc2abdac07`) |
| PostGIS in that image | 3.5.2 with PostgreSQL 16.9 |
| OpenTripPlanner image | `opentripplanner/opentripplanner:2.10.0` (`sha256:8d54e5c589186707ee365417f2202dc878c451fa3001b8edff07019531100933`) |

Gradle and the Android command-line tools zip are checked with SHA-256 before they are unpacked. Docker Engine packages are pinned to the Ubuntu 24.04 stable repository versions above. Image tags are stable releases, not moving snapshot tags.

The compile probe in `scripts/verify-dev-environment.sh` uses Kotlin 2.5.0, Android Gradle Plugin 9.5.3, and Compose BOM `2026.12.00`. AGP 9.6.0 is not on Google Maven yet (`9.6.0-rc01` is the latest 9.6 build). AGP 9.0 and newer apply Kotlin themselves, so a project should not also apply `org.jetbrains.kotlin.android`.

## Caches

Login shells load `/etc/profile.d/voynelo-dev.sh`. <!-- pragma: allowlist secret -->

| Cache | Path |
| --- | --- |
| Gradle user home, with `org.gradle.caching=true` | `/opt/caches/gradle` |
| Gradle distribution | `/opt/gradle/gradle-9.9.4` |
| Android SDK | `/opt/android-sdk` |
| Docker images and BuildKit | `/var/lib/docker` (storage driver `fuse-overlayfs`) |

`/usr/local/bin` provides `gradle`, `sdkmanager`, `android`, and `adb`. The `android` wrapper passes `--no-metrics`. <!-- pragma: allowlist secret -->

## What start runs

`make dev` starts PostGIS only. Use `make stack` for PostGIS + API together (see below). The database name, user, and password default as documented in `compose.yaml`. That password is a local default, not a production credential. Override it with `DB_USER`, `DB_PASSWORD`, `DB_NAME`, or `DB_PORT` if needed. <!-- pragma: allowlist secret -->

The `otp` Compose profile is not started. Install pulls the OTP 2.10.0 image and does not download OpenStreetMap data or build a graph. `--build` stays off unless someone passes it explicitly. This command only prints the CLI and exits:

```bash
docker compose --profile otp run --rm --no-deps otp --help
```

OTP 2.10.0 reports version `2.10.0`, commit `521cd5d8acaae628878f43bf5946f4942c118548`.

## Verification

From the repository root, after `bash .cursor/start.sh`:

```bash
bash scripts/verify-dev-environment.sh
```

The script checks the tools and SDK packages, confirms the OTP container is not running, inserts a synthetic College Green stop, measures a PostGIS geography distance, rolls the insert back, builds and runs a small image, compiles a Kotlin Multiplatform JVM target, and compiles an Android Compose library.

On the checked machine the synthetic stop measured 602 metres and the script exited 0. Set `VOYNELO_VERIFY_COMPILE=0` to skip the two Gradle compiles. <!-- pragma: allowlist secret -->

Idempotence was checked by running `bash .cursor/base-install.sh` twice, `bash .cursor/install.sh` twice, and `bash .cursor/start.sh` twice through a login shell (`bash -l`) from the workspace root, using the same `cd` guard as `.cursor/environment.json`. Each run exited 0. The second start left the existing PostGIS container healthy.


### Full local stack (PostGIS + API) <!-- pragma: allowlist secret -->

`compose.yaml` defines an `api` service (Spring Boot from `backend/Dockerfile`) that depends on healthy PostGIS, mounts synthetic packs + `config/regions`, and binds the API process to `127.0.0.1:8080` only. <!-- pragma: allowlist secret -->

```bash
cp -n .env.example .env   # set DB_PASSWORD if empty
make bootstrap
make stack                # PostGIS + Aurora OTP + API; builds the synthetic graph if missing
# API uses host networking so it can reach PostGIS on 127.0.0.1 without widening DB binds. <!-- pragma: allowlist secret -->
# OTP stays on loopback 127.0.0.1:8081. The graph is Aurora demo routing, not Ireland.
curl -fsS http://127.0.0.1:8080/actuator/health <!-- pragma: allowlist secret -->
```

Live NTA polling stays off by default. Do not set `VOYNELO_ENABLE_LIVE_POLLING` or `NTA_API_KEY` unless you have a licence and quota confirmation. <!-- pragma: allowlist secret -->
Opt-in steps: `docs/NTA_LIVE_OPTIN.md`. **App Secrets** feed published web apps only; agent/`make stack` need **Cloud Agent Secrets** or a local `.env` / shell export. <!-- pragma: allowlist secret -->

## Mobile apps → localhost API <!-- pragma: allowlist secret -->

| Client | Default base URL | Notes |
| --- | --- | --- |
| iOS Simulator | `http://127.0.0.1:8080` | Override with process env `API_BASE_URL`. ATS allows local networking. | <!-- pragma: allowlist secret -->
| Android Emulator | `http://10.0.2.2:8080` | Host loopback alias. Override: `./gradlew :androidApp:installDebug -PapiBaseUrl=http://10.0.2.2:8080` | <!-- pragma: allowlist secret -->
| Physical device | host via adb reverse | Prefer `adb reverse tcp:8080 tcp:8080` so the API can stay on loopback. Do not expose admin/DB/OTP. | <!-- pragma: allowlist secret -->

iOS: open `mobile/iosApp/Voynelo.xcodeproj` after `make stack`. The **Stage VoyneloShared** build phase links/stages the KMP framework (simulator `iosSimulatorArm64`, device `iosArm64`, including versioned SDK paths). <!-- pragma: allowlist secret -->

Android Studio: sync `mobile/`, run the `androidApp` debug configuration against the emulator while `make stack` is up.

Google Maps (Android): set `MAPS_API_KEY` in `mobile/local.properties` or `-PmapsApiKey=` for the Nearby map. Keyless builds keep List/Search. iOS uses Apple Maps / MapKit (no Google key).


## Limits

- Linux cannot compile or run the iOS app. Do not install Xcode here. Native iOS verification is `.github/workflows/ios.yml` on macOS runners (and local Xcode on developer Macs). <!-- pragma: allowlist secret -->
- `/dev/kvm` is not present, and the environment does not request nested virtualization. Android compilation and JVM tests work. Emulator and instrumented device tests are not part of this setup.
- `NTA_API_KEY` is not required. The National Transport feed URLs in `config/regions/ie.yaml` stay disabled for live mode. <!-- pragma: allowlist secret -->
- The Ireland and Northern Ireland OpenStreetMap extract is not downloaded. A nationwide OTP graph is not built during install, start, or verification.
- Backend, shared Kotlin, and Android application modules are present (Phase 0). Use `make test` / `make verify`. `install` warms `gradlew` only when `./gradlew`, `backend/gradlew`, or `mobile/gradlew` exists.
- OpenAPI generation, Spring Boot, and the product test suite arrive with those modules. The checks above prove the toolchain, fixture database, and a Compose compile, not the product API. <!-- pragma: allowlist secret -->
