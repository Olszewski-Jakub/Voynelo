# Ireland coverage honesty report (Phase 6 / T6-COV)

**Status:** Offline configuration + synthetic Aurora evidence only.  
**Generated from:** `config/regions/*.yaml` and committed Aurora fixtures. <!-- pragma: allowlist secret -->
**Network:** none — this document must never be read as live NTA verification.  
**Updated:** 16 December 2026 (Europe/Dublin)

> Agents and release notes must not claim unsupported feeds are live.  
> Re-run `make coverage-report` after changing region YAML; paste the summary into PRs.

## 1. How to read this report

| Label | Meaning |
| --- | --- |
| **CONFIG DECLARED** | Present in region YAML (URLs, capabilities, flags). Not proof the feed works. |
| **LIVE OFF (default)** | `enabledInLiveMode` is false (or provider `enabled` is false). Default checkout must not poll. | <!-- pragma: allowlist secret -->
| **SYNTHETIC / DEMO** | Aurora `xx-aurora` packs only — fictional operators; not Ireland coverage. |
| **NOT VERIFIED** | Requires human-gated credentials, licence confirmation, or live timetable checks. |
| **LIVE VERIFIED** | Only when `licenseStatus: verified` **and** an opt-in live validation run has succeeded. **None today.** |

Machine-checkable companion:

```bash
make coverage-report
# or
python3 scripts/generate-coverage-report.py --json
```

Exits `0` when honesty invariants hold (IE live feeds default off; Aurora labelled synthetic). Makes **zero** HTTP calls and does **not** read `NTA_API_KEY`.

## 2. Regions in config

| Region id | Country | coveragePolicy | Role |
| --- | --- | --- | --- |
| `ie` | IE | `validated-provider-service-area` | Ireland product target — feeds declared, live polling off |
| `xx-aurora` | XX | `fixture-only` | Synthetic demo region for CI / local smoke | <!-- pragma: allowlist secret -->

`GET /v1/coverage` projects the same manifests via `ProviderRegistry` and sets `liveFeedsVerified` only when licence is `verified` **and** a feed has `enabledInLiveMode: true`. On the default checkout every Ireland provider reports `liveFeedsVerified: false` and feed `liveVerification: live-disabled`. <!-- pragma: allowlist secret -->

## 3. Ireland providers (`config/regions/ie.yaml`)

### 3.1 `ie.nta` — National Transport Authority

| Field | Value |
| --- | --- |
| `enabled` | `true` (provider row active in registry) |
| `licenseStatus` | `verify-before-publication` |
| Attribution | Declarative string only — **not** redistribution approval |

| Feed id | Type | Capabilities | `enabledInLiveMode` | Auth | Status |
| --- | --- | --- | --- | --- | --- |
| `schedules` | gtfs-schedule | schedules | **false** | — | CONFIG DECLARED / LIVE OFF / **NOT VERIFIED** | <!-- pragma: allowlist secret -->
| `realtime-compatible-schedules` | gtfs-schedule | schedules | **false** | — | CONFIG DECLARED / LIVE OFF / overlaps `schedules` / **NOT VERIFIED** | <!-- pragma: allowlist secret -->
| `trip-updates` | gtfs-realtime | trip-updates | **false** | `NTA_API_KEY` header | CONFIG DECLARED / LIVE OFF / **NOT VERIFIED** | <!-- pragma: allowlist secret -->
| `vehicle-positions` | gtfs-realtime | vehicle-positions | **false** | `NTA_API_KEY` header | CONFIG DECLARED / LIVE OFF / **NOT VERIFIED** | <!-- pragma: allowlist secret -->

Declared catalogue / docs URLs exist in YAML for humans to verify before any opt-in enablement. This T6-COV run **did not** download GTFS_All, GTFS_Realtime, TripUpdates, or Vehicles.

### 3.2 `ie.irishrail` — Irish Rail

| Field | Value |
| --- | --- |
| `enabled` | **false** | <!-- pragma: allowlist secret -->
| `licenseStatus` | `verify-before-publication` |
| `feeds` | `[]` (empty) |
| Status | CONFIG STUB / **NOT VERIFIED** — no adapter, no live sampling |

### 3.3 `ie.luas` — Luas

| Field | Value |
| --- | --- |
| `enabled` | **false** | <!-- pragma: allowlist secret -->
| `licenseStatus` | `verify-before-publication` |
| `feeds` | `[]` (empty) |
| Status | CONFIG STUB / **NOT VERIFIED** — no adapter, no live sampling |

## 4. What is verified with synthetic Aurora only

Region `xx-aurora` (`config/regions/xx-aurora.yaml`):

| Field | Value |
| --- | --- |
| Name | Aurora Isles (**Synthetic**) |
| `coveragePolicy` | `fixture-only` | <!-- pragma: allowlist secret -->
| Provider | `xx-aurora.transit` |
| `licenseStatus` | `synthetic-fixture` | <!-- pragma: allowlist secret -->
| Attribution | States synthetic fixture data; not for production | <!-- pragma: allowlist secret -->
| Feed URLs | `file:fixtures/synthetic/aurora/...` only | <!-- pragma: allowlist secret -->
| All feeds `enabledInLiveMode` | **false** (local file load path; not live NTA polling) | <!-- pragma: allowlist secret -->

Verified **only** against committed packs (see `fixtures/synthetic/aurora/README.md`): <!-- pragma: allowlist secret -->

| Capability | Evidence | Live Ireland? |
| --- | --- | --- |
| GTFS schedule import | `make validate-aurora-gtfs` + schedule ITs | No |
| Overnight >24:00 times | Aurora Night Owl trip | No |
| DST / calendar exceptions | Aurora DST bridge calendar_dates | No |
| GTFS-RT trip updates (delay / cancel / stale) | `make validate-aurora-gtfsrt` + merge ITs | No |
| Vehicle positions with GPS | Aurora pack; missing GPS omits marker | No |
| Service alerts | Aurora alert pack | No |
| OTP walk+transit plan | `make smoke-otp` on tiny graph | No |
| Modes bus + tram | `route_type` 3 and 0 in Aurora `routes.txt` | No |

**Aurora is not Dublin/Galway/Cork/Limerick/Waterford coverage.** Coordinates sit on a tiny demo canvas near College Green for walkable OTP demos only.

## 5. Explicit NOT VERIFIED / human-gated items

Do not tick these without a separate opt-in live validation run and human confirmation:

1. **Live NTA** GTFS Schedule / Realtime-compatible schedule download, auth header behaviour, quota, and payload matching  
2. **Live NTA** TripUpdates / Vehicles polling (`NTA_API_KEY`, fair-use, freshness)  
3. **Licence / redistribution** — all IE providers remain `verify-before-publication`  
4. **Irish Rail** realtime API enablement and ID reconciliation  
5. **Luas** forecasting API enablement and ID reconciliation  
6. **City journey validation** against known live timetables for Dublin, Galway, Cork, Limerick, Waterford, and intercity  
7. **Operator/mode inventory inside GTFS_All.zip** (requires bounded live download)  
8. Production Ireland OTP graph memory / Geofabrik extract fitness  

Default profiles keep `voynelo.enable-live-polling` off. Enabling live polling without flipping feed flags and confirming credentials must still report feeds as unverified. <!-- pragma: allowlist secret -->

## 6. Capability matrix by mode

Config declares **feed-level** capabilities (`schedules`, `trip-updates`, …), not GTFS `route_type`. Mode rows below are therefore honesty labels, not a live catalogue scrape.

| Mode | Config declared (IE) | `enabledInLiveMode` | Live verified | Synthetic verified (Aurora) |
| --- | --- | --- | --- | --- |
| Bus | NTA schedules feed declared (no explicit YAML mode field); live off | No (all NTA feeds off) | **No** | **Yes** (`aurora:bus1`, route_type 3) |
| Coach | **Not** declared as a mode in YAML; possible inside GTFS_All when live | No | **No** | **No** |
| Rail | `ie.irishrail` stub present but `enabled: false`, empty feeds | No | **No** | **No** | <!-- pragma: allowlist secret -->
| Tram | `ie.luas` stub present but `enabled: false`, empty feeds | No | **No** | **Yes** (`aurora:tram1`, route_type 0) | <!-- pragma: allowlist secret -->

**Never claim LIVE for any Ireland mode until a credentialed validation run records evidence and `licenseStatus` moves off `verify-before-publication`.**

## 7. API honesty surface (already implemented)

- `GET /v1/coverage` — attributions, `licenseStatus`, per-feed `enabledInLiveMode`, `liveVerification` (`live-disabled` / `unverified` / `verified`)  
- `GET /v1/capabilities?region=…` — implemented vs planned; notes that live polling is disabled  
- Coverage notes explicitly state synthetic regions are demo-only  

## 8. Reproduction commands (offline)

```bash
make coverage-report
python3 scripts/generate-coverage-report.py --json
# Registry unit tests (includes T6-COV honesty assertions):
cd backend && ./gradlew :registry:test --tests 'com.sethlen.voynelo.registry.ProviderRegistryTest' --no-daemon <!-- pragma: allowlist secret -->
```

Expected: coverage-report exit `0`; IE `liveOn=0` for every provider; Aurora labelled synthetic; no process opens NTA hostnames.
