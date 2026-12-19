# Aurora Isles synthetic GTFS (xx-aurora) <!-- pragma: allowlist secret -->

**Label:** `SYNTHETIC` / `DEMO` — fictional region `xx-aurora`. Not live coverage.

Fictional operators and stops used to prove configuration-driven GTFS import,
calendars, overnight (>24:00) times and schedule APIs without hitting provider
networks.

## Geography

Stops sit in a **tiny coherent cluster** around College Green / Trinity
(Dublin-area lat/lon used only as a walkable demo canvas):

| stop_id | Name | Lat | Lon |
| --- | --- | --- | --- |
| `aurora:college-green` | Aurora College Green | 53.34440 | -6.25970 |
| `aurora:trinity` | Aurora Trinity Gate | 53.34390 | -6.25460 |
| `aurora:temple-bar` | Aurora Temple Quay | 53.34560 | -6.26400 |
| `aurora:harbour` | Aurora Harbour Terminal | 53.34750 | -6.25000 |
| `aurora:museum` | Aurora Museum Stop | 53.34000 | -6.25800 |

Agency timezone is `Europe/Dublin` so service-date / overnight semantics match
Irish DST rules even though the region id remains synthetic `xx-aurora`.

## Modes

| route_id | Short name | GTFS `route_type` | Mode |
| --- | --- | --- | --- |
| `aurora:bus1` | B1 | 3 | Bus — College Green City Loop |
| `aurora:tram1` | T1 | 0 | Tram — Harbour Tram |

## Edge cases (documented for importers)

### 1. Times beyond 24:00

Trip `aurora:bus1:owl:out` (Night Owl) uses GTFS overnight times:

- depart College Green `23:45:00`
- call Temple Quay `23:52:00`
- arrive Harbour `25:15:00` (01:15 next calendar day, same **service date**)

The overnight trip uses shape `aurora:shape:bus1:owl`, which visits Temple Quay. The daytime outbound shape skips that stop and must not be reused here.

Importers must preserve times past midnight without wrapping to `01:15:00`.

### 2. DST / calendar bridge (Ireland spring-forward weekend 2026)

On **2026-03-28** (Saturday before EU/IE clocks spring forward on 2026-03-29):

| service_id | `calendar_dates` | Meaning |
| --- | --- | --- |
| `aurora:saturday` | exception_type `2` | Regular Saturday service **removed** |
| `aurora:dst-bridge` | exception_type `1` | Added one-off bridge service (trip `aurora:bus1:dst:out`) |

`aurora:dst-bridge` is defined **only** via `calendar_dates` (no `calendar.txt`
row). Also: Christmas Day 2026 removes weekday service (`aurora:weekday` /
`20261225` / exception_type `2`).

## Layout

```
fixtures/synthetic/aurora/ <!-- pragma: allowlist secret -->
  LICENCE.md                 # synthetic / not NTA
  README.md                  # this file
  gtfs/                      # source tables (canonical)
  osm/aurora-tiny.osm[.pbf]  # Phase 3 synthetic streets (OTP PBF)
  gtfsrt/                    # Phase 2 synthetic GTFS-RT protobufs
```

Packed artefact (generated, deterministic):

```
fixtures/synthetic/aurora/dist/aurora-gtfs.zip <!-- pragma: allowlist secret -->
```

## Build the zip

From the repository root:

```bash
make pack-aurora-gtfs
# or
bash scripts/pack-aurora-gtfs.sh
```

The pack script sorts member names, uses fixed timestamps, and writes only the
required GTFS `.txt` files into `dist/aurora-gtfs.zip`. No network access.

## Validate referential integrity

```bash
make validate-aurora-gtfs
# or
python3 scripts/validate-aurora-gtfs.py
```

Exits non-zero on missing required tables, broken foreign keys, empty stop
sequences, or invalid lat/lon.

## What this pack does **not** include

- Live NTA / TFI URLs or credentials
- Full Ireland (or any) OSM extract — tiny synthetic PBF committed; see `osm/README.md`

## GTFS-Realtime (Phase 2)

```bash
make pack-aurora-gtfsrt
make validate-aurora-gtfsrt
```

See `gtfsrt/README.md`. Packs include delay, cancel, stale header, GPS vehicle,
no-GPS vehicle (must not invent a marker), and a synthetic service alert.
