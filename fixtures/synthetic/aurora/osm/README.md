# Tiny OSM notes for Phase 3 (xx-aurora / College Green canvas) <!-- pragma: allowlist secret -->

**Do not download full Ireland OSM in CI or default `make` targets.**

This directory intentionally contains **no** `.osm.pbf` / `.osm` payload.
Phase 3 (OTP graph) may later add a **hand-clipped** extract; until then only
document expected sizes and bounding guidance.

## Recommended clip (not fetched here)

| Item | Guidance |
| --- | --- |
| Purpose | Walking + stop access around the synthetic Aurora stops |
| Centre | College Green ≈ `53.3444, -6.2597` |
| Suggested bbox (WGS84) | south `53.3380`, west `-6.2700`, north `53.3520`, east `-6.2450` |
| Expected clipped size | roughly **1–5 MiB** OSM XML or **0.5–2 MiB** PBF for this bbox |
| Full Ireland Geofabrik PBF | typically **hundreds of MiB** — **out of scope** for demo/CI |
| Licence if added later | ODbL 1.0 (OpenStreetMap contributors); record attribution before commit |

## Rules

1. Never commit full-country extracts unless redistribution and size are reviewed.
2. Default development/CI path must not hit Geofabrik or other OSM mirrors. <!-- pragma: allowlist secret -->
3. If a tiny extract is added, place it under this folder, label it clearly, and
   update `LICENCE.md` / Phase 3 OTP docs with exact bytes and source date.
