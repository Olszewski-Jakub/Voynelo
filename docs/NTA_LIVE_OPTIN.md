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

On API startup, `LiveRtOneShotRunner` fetches allowlisted HTTPS GTFS-RT feeds from <!-- pragma: allowlist secret -->
`config/regions/ie.yaml` once into the in-memory realtime store. Continuous polling <!-- pragma: allowlist secret -->
is **not** started. `enabledInLiveMode` stays off in git until you intentionally flip it. <!-- pragma: allowlist secret -->

## Offline proof (no live key) <!-- pragma: allowlist secret -->

`LiveRtOneShotHttpIT` exercises HTTP + NTA-style auth header → importer → store using
labelled synthetic Aurora GTFS-RT bytes on loopback. That proves the pipeline; it is
**not** a live National Transport call. <!-- pragma: allowlist secret -->

## Reachability vs auth <!-- pragma: allowlist secret -->

A keyless GET to `https://api.nationaltransport.ie/gtfsr/v2/TripUpdates` returning **HTTP 401**
proves DNS/TLS/egress only. It does **not** verify subscription entitlement. Auth proof
requires `NTA_API_KEY` + `NTA_DRY_RUN_CONFIRM=1 make nta-dry-run`. <!-- pragma: allowlist secret -->

## Honesty <!-- pragma: allowlist secret -->

- `licenseStatus: verify-before-publication` until redistribution is cleared. <!-- pragma: allowlist secret -->
- Coverage report / CI remain offline by default (`make coverage-report`). <!-- pragma: allowlist secret -->
- Missing key → skip with NOT RUN logs; synthetic Aurora packs stay the default path. <!-- pragma: allowlist secret -->
