# Voynelo ops runbook (MVP local / staging prep) <!-- pragma: allowlist secret -->

**Status:** DRAFT — not production deployment authorization.  
**Updated:** 16 December 2026 (Europe/Dublin)  
**Owner:** T6-OBS (Phase 6 ops/observability)

Related: [`BACKUP_RESTORE.md`](BACKUP_RESTORE.md), [`PRIVACY.md`](PRIVACY.md), [`SECRETS.md`](SECRETS.md),
OTP graph rollback in `infra/otp/README.md`.

Agents must not deploy, enable live NTA by default, merge to `main`, or request
production secrets. Use this runbook for local Compose and CI diagnostics only.

## Port publishing (Compose)

All published ports bind to loopback only. They are not public internet endpoints.

| Service | Compose file | Host binding | Container port | Notes |
| --- | --- | --- | --- | --- |
| PostGIS | `compose.yaml` | `127.0.0.1:${DB_PORT:-5432}` | `5432` | Private local DB; override via `DB_*` env | <!-- pragma: allowlist secret -->
| OTP (profile `otp`) | `compose.yaml` | `127.0.0.1:8081` | `8080` | Started by `make stack` after the Aurora graph exists | <!-- pragma: allowlist secret -->
| API (`make stack`) | `compose.yaml` (`api`) | host network; process binds `127.0.0.1:8080` | `8080` | Preferred local stack with PostGIS and Aurora OTP | <!-- pragma: allowlist secret -->
| Backend (legacy optional) | `compose.backend.yaml` | `127.0.0.1:8080` | `8080` | Dev smoke only; prefer `compose.yaml` `api` | <!-- pragma: allowlist secret -->

Confirmation test: `ComposeLocalhostPortsTest` asserts every DB/OTP/backend publish <!-- pragma: allowlist secret -->
string starts with `127.0.0.1:` and rejects `0.0.0.0:`. <!-- pragma: allowlist secret -->

Do **not** change these bindings to `0.0.0.0` or bare `HOST_PORT:CONTAINER_PORT`
without an explicit human security review.

## Actuator probes

| Path | Purpose |
| --- | --- |
| `GET /actuator/health/liveness` | Process liveness (`livenessState`) |
| `GET /actuator/health/readiness` | Readiness group: DB + schedule + realtime + OTP adapters |
| `GET /actuator/health` | Aggregate health |
| `GET /actuator/prometheus` | Micrometer scrape |
| `GET /actuator/metrics` | Metric name catalog |

Local/test profiles set `management.endpoint.health.show-details=always` so adapter
details are visible. Default `application.yml` keeps `show-details: when_authorized`.

### Adapter honesty

| Component | UP means | Details claim |
| --- | --- | --- |
| `schedule` | DB query succeeded | `publishedSnapshots`, `readyForScheduleApis` — empty snapshot is still UP with honest note |
| `realtime` | Indicator ran | `livePollingEnabled`, `loadedFeeds`, `maxFreshnessAgeSeconds` — synthetic-local loads are **not** live NTA | <!-- pragma: allowlist secret -->
| `otp` | Disabled, or enabled+reachable | Disabled → UP with `available=false`. Enabled+down → DOWN | <!-- pragma: allowlist secret -->

Public process health stays usable for synthetic-local profiles where OTP is intentionally off <!-- pragma: allowlist secret -->
(ADR 0010: do not fail the process merely because live polling is disabled).

Gated diagnostics: `GET /v1/internal/feed-health` only when
`voynelo.expose-feed-health-details=true` (local profile). <!-- pragma: allowlist secret -->

## Structured request logging

`StructuredRequestLoggingFilter` emits:

```text
http_request method=GET path=/v1/coverage status=200 durationMs=12 correlationId=...
```

Rules:

- Query strings are stripped (no API keys/tokens in logs)
- Authorization/Cookie/bodies are never logged
- `/actuator/health|metrics|prometheus` are skipped at INFO to reduce scrape noise
- Correlation id from `X-Correlation-Id` (see `CorrelationIdFilter`)

## Metrics (Micrometer)

| Metric | Type | Meaning |
| --- | --- | --- |
| `voynelo.feed.import.success` | counter | Schedule/RT import success via `FeedImportStatusReporter` | <!-- pragma: allowlist secret -->
| `voynelo.feed.import.failure` | counter | Import/poll failure outcomes | <!-- pragma: allowlist secret -->
| `voynelo.journey.plan{outcome=itineraries\|no_route\|unavailable}` | counter | Journey plan results | <!-- pragma: allowlist secret -->
| `voynelo.realtime.feeds.loaded` | gauge | In-memory local RT feeds | <!-- pragma: allowlist secret -->
| `voynelo.realtime.freshness.age.seconds` | gauge | Max age of loaded RT source timestamps | <!-- pragma: allowlist secret -->

## Common local commands

```bash
make bootstrap
make dev          # PostGIS on loopback only; OTP not started
make test         # backend + shared KMP + Android unit
make stack        # PostGIS + Aurora OTP + API; synthetic graph, live NTA off
make smoke        # synthetic Aurora path
make down
```

OTP (manual, if not using `make stack`):

```bash
make build-otp-graph-aurora
make serve-otp-aurora   # 127.0.0.1:8081 <!-- pragma: allowlist secret -->
make smoke-otp
```

## Secrets and non-goals

- No production secrets in repo, logs, or CI output
- No Kafka/K8s/expensive infra in this milestone
- Live NTA remains opt-in (`VOYNELO_ENABLE_LIVE_POLLING` stays false by default) <!-- pragma: allowlist secret -->
- Production deploy / store publish / merge to `main` require explicit human approval

See also: `docs/RELEASE_CHECKLIST.md` section E, `infra/deployment/README.md`.
