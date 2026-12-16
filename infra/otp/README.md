# OpenTripPlanner foundation

Pinned image: `opentripplanner/opentripplanner:2.10.0`

## Conventions

- Graphs live under `data/graphs/` (gitignored)
- Aurora tiny-graph configs: `infra/otp/aurora/`
- Synthetic OSM: `fixtures/synthetic/aurora/osm/aurora-tiny.osm` (~4 KiB, not Geofabrik) <!-- pragma: allowlist secret -->
- Routine `make dev` / `.cursor/start.sh` does **not** start OTP or download OSM
- Enable with Compose profile **after** building a graph:
  `make build-otp-graph-aurora && docker compose --profile otp up otp`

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
