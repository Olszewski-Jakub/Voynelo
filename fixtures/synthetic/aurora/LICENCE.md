# Licence / attribution — Aurora Isles synthetic GTFS <!-- pragma: allowlist secret -->

**Status:** SYNTHETIC / DEMO — invented for Voynelo tests. <!-- pragma: allowlist secret -->

This pack is **not** National Transport Authority (NTA) data, **not** Transport for
Ireland data, and **not** a redistribution of any third-party GTFS feed.

| Field | Value |
| --- | --- |
| Publisher | Voynelo project (synthetic demo pack) <!-- pragma: allowlist secret --> |
| Licence | Dedicated to the public domain under CC0 1.0 (synthetic content only) |
| Redistribution of NTA/TFI | **Forbidden / not applicable** — none of that data is present |
| Intended use | Deterministic CI, local `make` targets, importer/schema tests |

Operators, stop names, trip IDs and coordinates in this tree are fictional demo
labels placed near a tiny College Green–style geography for walkable distances.
Do not treat times, delays or vehicle positions from this feed as real.

Realtime protobuf messages are **out of scope** for this pack (Phase 2).

## Synthetic OSM (`osm/aurora-tiny.osm`)

The tiny street network under `osm/` is likewise **synthetic / hand-authored**
for OTP demo graphs. It is **not** OpenStreetMap.org data and is covered by the
same CC0 1.0 dedication as the GTFS tables. Do not attribute it to OSM
contributors.
