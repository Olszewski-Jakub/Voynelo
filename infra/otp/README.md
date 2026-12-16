# OpenTripPlanner foundation

Pinned image: `opentripplanner/opentripplanner:2.10.0`

## Conventions

- Graphs live under `data/graphs/` (gitignored) or Compose volume `voynelo_otp` <!-- pragma: allowlist secret -->
- Fixture graphs may be placed under `fixtures/otp/` when synthesised <!-- pragma: allowlist secret -->
- Routine `make dev` / `.cursor/start.sh` does **not** start OTP or download OSM
- Enable with Compose profile: `docker compose --profile otp up otp`

## Local commands

```bash
# Help / version only (no graph build)
docker compose --profile otp run --rm --no-deps otp --help

# Serve an existing graph directory (must already contain graph.obj)
docker compose --profile otp run --rm -p 127.0.0.1:8081:8080 otp --load --serve
```

## Backend adapter

- Interface: `RoutingEngine`
- Adapter: `OpenTripPlannerRoutingEngine` (disabled by default)
- Property: `voynelo.routing.otp.enabled=false` <!-- pragma: allowlist secret -->
- When disabled or unreachable, journey planning returns `Unavailable` — never fabricated itineraries

Journey GraphQL planning is Phase 3.
