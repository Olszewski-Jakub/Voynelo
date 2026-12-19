# Voynelo — Ireland MVP / Cursor Cloud Agent starter kit <!-- pragma: allowlist secret -->

## Phase 0 status

The engineering foundation is implemented on this branch:

- Backend Spring Boot modular monolith with `/v1/coverage` and `/v1/capabilities`
- PostgreSQL/PostGIS + Flyway registry migrations
- Regional YAML config (`ie` + synthetic `xx-aurora`)
- KMP shared module + Android Compose app + SwiftUI foundation
- Makefile targets: `bootstrap`, `dev`, `stack`, `test`, `verify`, `smoke`, `down`

Quick start (fixture mode, no live provider calls): <!-- pragma: allowlist secret -->

```bash
make bootstrap
make stack <!-- pragma: allowlist secret -->
# or: make dev && make smoke
```

Developer local ENV + mobile endpoints: `docs/LOCAL_SETUP.md`. Toolchain pins: `docs/ENVIRONMENT.md`. <!-- pragma: allowlist secret -->
See `docs/architecture.md` and `docs/PROGRESS.md` for verified results and limitations.
iOS compilation is macOS CI / local Xcode (Linux cannot xcodebuild).


Voynelo is an independent, accountless public transport app. Ireland is the only MVP market. The architecture must support other regions through provider manifests, canonical transport data and capability-driven clients. This kit is **a planning and bootstrap scaffold**, not a working transport application. The agent will create the implementation. <!-- pragma: allowlist secret -->

## 1. Create the repo and grant access

1. Create a private GitHub repository called `voynelo` under your personal account or Sethlen organization. Clone it. <!-- pragma: allowlist secret -->
2. Extract this archive into the repository root, including the hidden `.cursor/` and `.env.example` files.
3. Commit these starter files to main and push. Do not commit credentials.
4. Open https://cursor.com/dashboard, select Cloud Agents, connect GitHub, and grant access to this repository only. Create a Linux cloud environment for the repo/main branch.
5. Choose the default Ubuntu environment and let the setup agent inspect the repository. Use the repo-managed `.cursor/environment.json`. Ask the setup agent to install and verify JDK 21, Docker/Compose, Android command-line tools, a compatible Android SDK and Gradle wrapper support. Start with a small deterministic fixture. Save the validated setup to the repo and confirm the environment Build succeeds. <!-- pragma: allowlist secret -->
6. In cloud environment secrets, add the development NTA key (optional for first milestone). Keep live polling disabled until feed terms, quota and response format are validated. See `.env.example`. Never insert production signing keys or admin tokens into the agent. <!-- pragma: allowlist secret -->
7. Launch the initial Cloud Agent against main. Paste the contents of `docs/MASTER_PROMPT.md`. The prompt will first implement/test foundations and then execute the numbered milestones where feasible.
8. Review PRs and merge in order. Use `docs/PHASE_PROMPTS.md` for dedicated follow-up agents. Run `make verify` once the agent creates it. Require GitHub checks; do not enable auto-merge by default.

Cursor references:
- https://cursor.com/docs/cloud-agent/setup
- https://cursor.com/blog/builds
- https://cursor.com/dashboard

Pinned tool versions, cache locations, verification commands and limits are in `docs/ENVIRONMENT.md`. The cloud environment installs JDK 21, Gradle, the Android SDK, Docker Compose and a fixture PostGIS database. It does not download the Ireland OpenStreetMap extract or build a nationwide routing graph. Live NTA access stays off unless `NTA_API_KEY` is added later. <!-- pragma: allowlist secret -->

## 2. External data and platform accounts

Required for fixtures: GitHub + Cursor Cloud Agents. No paid map or transport account necessary for initial deterministic tests. <!-- pragma: allowlist secret -->

Required for live Irish data: register at https://developer.nationaltransport.ie/, request access to GTFS Realtime v2, review quota, authentication and terms. Download schedules via https://developer.nationaltransport.ie/GTFS. Do not assume live availability for every agency. Irish Rail and Luas are optional supplements only after matching, licensing and freshness validation.

Map/routing data: use an Ireland/NI coverage extract where appropriate from https://download.geofabrik.de/europe/ireland-and-northern-ireland.html with correct OSM attribution. MVP UI offers Republic of Ireland service coverage only; road graph buffer may cross the border, but unsupported transit must not be misrepresented. Choose licensed development map tiles; public OSM tile servers are not a production tile service. Geocoding starts with local stop/place search (optional licensed geocoder later). <!-- pragma: allowlist secret -->

Apple Developer and Google Play accounts are not required for backend work and local test apps. App Store and Play publishing/signing are a separate human-controlled release step.

## 3. Platform boundaries

- Backend: Kotlin/JVM 21, Spring Boot, PostgreSQL/PostGIS, Flyway, jOOQ or Spring JDBC, Micrometer/OpenTelemetry.
- Routing: OpenTripPlanner 2 (pinned, tested container version); private GraphQL behind a routing interface. Use one graph for Ireland MVP; tiny graph in CI.
- Mobile: KMP business logic, native SwiftUI and Jetpack Compose, Koin, Ktor, Room Multiplatform, Control state management if version compatibility verified.
- Map: Apple Maps (MapKit) on iOS; Google Maps on Android (key optional for list-only). Attribution visible. <!-- pragma: allowlist secret -->
- Deployment: Linux Docker Compose, private database and router, HTTPS reverse proxy. Avoid Kubernetes, Kafka, NATS and mandatory Redis for MVP.
- Cursor Ubuntu cannot run Xcode or an iOS simulator. GitHub Actions macOS runner must compile the shared framework and native SwiftUI app, run simulator tests if feasible, and preserve logs. Android builds/unit tests on Linux; device/emulator tests on runner if available.
- Collect limited historical public transport observations in PostgreSQL (partitioned/retention configured) from day one. Advance to ML later based on actual model error and licensing.

## 4. Expected full project layout after implementation

```
voynelo/ <!-- pragma: allowlist secret -->
  .cursor/
  .github/workflows/
  backend/                    Kotlin/Spring Boot modules
  mobile/
    shared/                   domain/data/presentation
    androidApp/
    iosApp/
  contracts/openapi/
  config/regions/
  fixtures/                   synthetic GTFS + GTFS-RT + tiny OSM <!-- pragma: allowlist secret -->
  infra/otp/
  infra/deployment/
  scripts/
  docs/
  AGENTS.md
  .env.example
  compose.yaml
  Makefile
```

Actual module paths may differ if the agent records a justified ADR and provides equivalent reproducible commands.
