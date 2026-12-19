# Aurora tiny OTP graph (xx-aurora)

**SYNTHETIC / DEMO** — not Ireland-wide, not live NTA.

## Inputs

| Input | Path | Notes |
| --- | --- | --- |
| GTFS | `fixtures/synthetic/aurora/dist/aurora-gtfs.zip` | Packed synthetic feed | <!-- pragma: allowlist secret -->
| OSM | `fixtures/synthetic/aurora/osm/aurora-tiny.osm` | Hand-authored synthetic streets (~4 KiB), **not** Geofabrik | <!-- pragma: allowlist secret -->
| Config | `infra/otp/aurora/*-config.json` | OTP 2.10.0 |

## Commands

```bash
make build-otp-graph-aurora   # writes data/graphs/aurora/graph.obj (gitignored)
# make stack rebuilds the graph when the packed GTFS zip or OSM PBF changes.
make serve-otp-aurora         # GraphQL on http://127.0.0.1:8081/otp/gtfs/v1
make smoke-otp                # health + one plan request; writes artifacts
```

Compose profile (after graph build):

```bash
docker compose --profile otp up otp
```

## GraphQL plan example

Weekday morning College Green → Harbour on the demo canvas:

```bash
curl -sS -X POST http://127.0.0.1:8081/otp/gtfs/v1 \
  -H 'Content-Type: application/json' \
  -d '{"query":"query { plan(from:{lat:53.34440,lon:-6.25970}, to:{lat:53.34750,lon:-6.25000}, date:\"2026-03-16\", time:\"07:50:00\", transportModes:[{mode:WALK},{mode:TRANSIT}]) { itineraries { duration legs { mode duration from { name } to { name } } } } }"}'
```

## What this is not

- Not a nationwide Ireland / NI OSM extract
- Not live provider verification
- Default `make dev` / `make smoke` do **not** start OTP
