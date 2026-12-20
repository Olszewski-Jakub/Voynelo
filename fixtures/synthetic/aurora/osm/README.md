# Tiny OSM for Phase 3 (xx-aurora / College Green canvas)

**Do not download full Ireland OSM in CI or default `make` targets.**

## Committed extract

| Item | Value |
| --- | --- |
| Source (editable) | `aurora-tiny.osm` (~4 KiB OSM XML) |
| OTP input | `aurora-tiny.osm.pbf` (~0.5 KiB) — **OTP 2.x reads PBF only** |
| Origin | **Synthetic / hand-authored** for Voynelo demo (not downloaded from OSM.org) | <!-- pragma: allowlist secret -->
| Licence | CC0 1.0 (same synthetic pack as GTFS) — see `../LICENCE.md` |
| Purpose | Walking + stop access around Aurora GTFS stops for OTP 2.10 tiny graph |
| Centre | College Green ≈ `53.3444, -6.2597` |
| Coverage | Nodes/ways spanning suggested bbox south `53.3380`, west `-6.2700`, north `53.3520`, east `-6.2450` |

Regenerate PBF after editing XML (requires `osmium-tool`):

```bash
bash scripts/pack-aurora-osm-pbf.sh
```

These files are **not** OpenStreetMap.org extracts and must not be attributed as
OSM community data. Coordinates reuse the College Green canvas only so walking
distances between synthetic stops are realistic.

## Size guidance (if replacing with a real clip later)

| Item | Guidance |
| --- | --- |
| Expected clipped size | roughly **1–5 MiB** OSM XML or **0.5–2 MiB** PBF for this bbox |
| Full Ireland Geofabrik PBF | typically **hundreds of MiB** — **out of scope** for demo/CI |
| Licence if real OSM added | ODbL 1.0 (OpenStreetMap contributors); record attribution before commit |

## Rules

1. Never commit full-country extracts unless redistribution and size are reviewed.
2. Default demo/CI path must not hit Geofabrik or other OSM mirrors.
3. OTP graph build uses this file via `make build-otp-graph-aurora` (see `infra/otp/aurora/`).
