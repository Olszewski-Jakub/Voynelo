# OpenTripPlanner foundation

Pinned image: `opentripplanner/opentripplanner:2.10.0`

## Conventions

- Graphs live under `data/graphs/` (gitignored)
- Aurora tiny-graph configs: `infra/otp/aurora/`
- Synthetic OSM: `fixtures/synthetic/aurora/osm/aurora-tiny.osm` (~4 KiB, not Geofabrik) <!-- pragma: allowlist secret -->
- Routine `make dev` / `.cursor/start.sh` does **not** start OTP or download OSM
- `make stack` builds the synthetic Aurora graph if missing, starts Compose profile `otp`, and sets `VOYNELO_OTP_ENABLED=true` on the API <!-- pragma: allowlist secret -->
- Manual enable remains: `make build-otp-graph-aurora && docker compose --profile otp up otp` with `VOYNELO_OTP_ENABLED=true` on the API <!-- pragma: allowlist secret -->

## Aurora tiny graph (Phase 3 / T3-OTP)

```bash
make build-otp-graph-aurora   # → data/graphs/aurora/graph.obj
make serve-otp-aurora         # or: docker compose --profile otp up otp
make smoke-otp                # health + GraphQL plan; artifacts under /opt/cursor/artifacts
```

GraphQL endpoint: `http://127.0.0.1:8081/otp/gtfs/v1`

This is a **demo canvas** around College Green coordinates for synthetic stops.
It is **not** a nationwide Ireland graph and does **not** enable live NTA.

## Backend adapter

- Interface: `RoutingEngine`
- Adapter: `OpenTripPlannerRoutingEngine` (disabled by default)
- Property: `voynelo.routing.otp.enabled=false` (env `VOYNELO_OTP_ENABLED`) <!-- pragma: allowlist secret -->
- When disabled or unreachable, journey planning returns `Unavailable` — never fabricated itineraries
- When enabled and OTP is up, `POST /v1/journeys/plan` maps GraphQL itineraries or returns clear `NO_ROUTE` / `UNAVAILABLE`

## Graph versioning and rollback (MVP)

Aurora demo graphs are filesystem artifacts under `data/graphs/aurora/` (gitignored).

### Version label

After a successful build, record the graph identity next to the artifact:

```bash
make build-otp-graph-aurora
ts=$(date -u +%Y%m%dT%H%M%SZ)
mkdir -p "data/graphs/aurora/versions/$ts"
cp data/graphs/aurora/graph.obj "data/graphs/aurora/versions/$ts/graph.obj"
printf '%s\n' "$ts" > data/graphs/aurora/CURRENT
```

### Rollback

1. Stop OTP (`docker compose --profile otp stop otp`).
2. Copy a previous `graph.obj` back to `data/graphs/aurora/graph.obj`.
3. Update `data/graphs/aurora/CURRENT` to the restored version id.
4. Start OTP again and run `make smoke-otp`.

There is no automatic remote registry in MVP. Full-Ireland graphs are out of scope
until memory/build duration are measured on approved hardware.

