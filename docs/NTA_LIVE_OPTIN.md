# NTA live opt-in (honest path) <!-- pragma: allowlist secret -->

Default checkout never calls NTA. Live work is explicit and credential-gated. <!-- pragma: allowlist secret -->

## Prerequisites <!-- pragma: allowlist secret -->

1. Licence / quota confirmation for the NTA developer key. <!-- pragma: allowlist secret -->
2. `NTA_API_KEY` available to the **process** that runs the API or scripts <!-- pragma: allowlist secret -->
   (local `.env`, **Cloud Agent Secrets**, or shell export). <!-- pragma: allowlist secret -->
   **App Secrets** (dashboard Apps → App Secrets) only reach published web apps. <!-- pragma: allowlist secret -->
   They do **not** inject into `make stack`, Gradle, or Cloud Agent shells. <!-- pragma: allowlist secret -->
   For agent/local verification, also set Cloud Agent Secrets or export in the shell. <!-- pragma: allowlist secret -->
3. Never paste the key into chat or commit it. <!-- pragma: allowlist secret -->

## Bounded checks <!-- pragma: allowlist secret -->

```bash
NTA_API_KEY=… NTA_DRY_RUN_CONFIRM=1 make nta-dry-run
NTA_API_KEY=… NTA_DRY_RUN_CONFIRM=1 make nta-fetch-rt   # writes data/live-cache/ (gitignored)
```

## One-shot import into the API store <!-- pragma: allowlist secret -->

In a private `.env` (with `make stack`), set the live-polling flag, the live-one-shot flag, <!-- pragma: allowlist secret -->
and `NTA_API_KEY` as documented in `docs/ENVIRONMENT.md` / `compose.yaml`. <!-- pragma: allowlist secret -->

On API startup, `LiveScheduleOneShotRunner` downloads allowlisted HTTPS GTFS Schedule <!-- pragma: allowlist secret -->
ZIPs from `config/regions/ie.yaml` into gitignored `data/live-cache/` and imports them. <!-- pragma: allowlist secret -->
Compressed fetch/import is bounded at 192 MiB; uncompressed tables at 768 MiB per file and <!-- pragma: allowlist secret -->
1280 MiB total. Those bounds cover the TFI `GTFS_All.zip` / `GTFS_Realtime.zip` sizes measured <!-- pragma: allowlist secret -->
on 19 December 2026. The importer streams CSV rows and batch-inserts; it does not materialise <!-- pragma: allowlist secret -->
every stop-time row in memory. Compose `api` sets `JAVA_TOOL_OPTIONS=-Xmx4G` for that load. <!-- pragma: allowlist secret -->
`LiveRtOneShotRunner` then fetches allowlisted HTTPS GTFS-RT feeds once into the <!-- pragma: allowlist secret -->
in-memory realtime store. Continuous polling is **not** started. <!-- pragma: allowlist secret -->

One-shot import is gated by `VOYNELO_ENABLE_LIVE_POLLING`, `VOYNELO_LIVE_ONE_SHOT`, and <!-- pragma: allowlist secret -->
`NTA_API_KEY`. It does **not** require flipping `enabledInLiveMode` in git; those flags <!-- pragma: allowlist secret -->
stay off until you intentionally claim live mode. Local Aurora fixture import still <!-- pragma: allowlist secret -->
runs first so a missing key or failed download does not empty the schedule store. <!-- pragma: allowlist secret -->

Nearby and search prefer published snapshots for the default region's providers
(`VOYNELO_REGION`, default `ie`) once any of those providers has a published snapshot. <!-- pragma: allowlist secret -->
Until then they fall back to other published snapshots, including the labelled Aurora demo.
Canonical route and stop lookups stay available by id. Journey planning still uses the
configured OTP graph; publishing an Ireland schedule snapshot does not by itself rebuild OTP.
Mobile nearby/search copy follows the providers in the returned rows: Aurora/`xx-*` stays
labelled synthetic; `ie.nta` rows are described as published operator schedule, not live GPS
and not a live NTA feed.
Live vehicle screens prefer a loaded `ie.nta` vehicle-positions feed when one-shot import
has stored it. If that feed is unloaded, they fall back to the labelled Aurora demo.
Nearby maps never overlay Aurora demo vehicles on operator stops. Ireland still has no
configured service-alerts feed.
The importer refreshes planner statistics on stops and trips before loading stop times so a
later large pack can follow the labelled Aurora snapshot without stalling.

## Offline proof (no live key) <!-- pragma: allowlist secret -->

`LiveRtOneShotHttpIT` exercises HTTP + NTA-style auth header → importer → store using
labelled synthetic Aurora GTFS-RT bytes on loopback. `LiveScheduleOneShotImporterTest`
downloads a labelled synthetic GTFS ZIP on loopback into a trusted cache and opens it.
Those tests prove the pipeline; they are **not** a live National Transport call. <!-- pragma: allowlist secret -->

## Reachability vs auth <!-- pragma: allowlist secret -->

A keyless GET to `https://api.nationaltransport.ie/gtfsr/v2/TripUpdates` returning **HTTP 401**
proves DNS/TLS/egress only. It does **not** verify subscription entitlement. Auth proof
requires `NTA_API_KEY` + `NTA_DRY_RUN_CONFIRM=1 make nta-dry-run`. <!-- pragma: allowlist secret -->

## Honesty <!-- pragma: allowlist secret -->

- `licenseStatus: verify-before-publication` until redistribution is cleared. <!-- pragma: allowlist secret -->
- Coverage report / CI remain offline by default (`make coverage-report`). <!-- pragma: allowlist secret -->
- Missing key → skip with NOT RUN logs; synthetic Aurora packs stay the default path. <!-- pragma: allowlist secret -->
