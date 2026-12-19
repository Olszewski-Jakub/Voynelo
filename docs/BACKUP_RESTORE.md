# Postgres backup and restore (MVP local / staging prep) <!-- pragma: allowlist secret -->

**Status:** DRAFT — not production deployment authorization.  
**Updated:** 16 December 2026 (Europe/Dublin)

Agents must not deploy production databases or request production credentials.
This runbook covers the local Compose PostGIS service only.

## Scope

- Target: the PostGIS container started by `make dev` / `compose.yaml`
- Host bind: loopback only (`127.0.0.1`)
- Not covered: managed cloud backups, PITR, multi-region replicas

## Backup (logical dump)

With Compose up and `DB_*` env loaded (see `.env.example`):

```bash
mkdir -p data/backups
docker compose exec -T db \
  pg_dump -U "${DB_USER}" -d "${DB_NAME}" -Fc \
  > "data/backups/voynelo-$(date -u +%Y%m%dT%H%M%SZ).dump" # pragma: allowlist secret
```

Store dumps outside the container. Do not commit dump files or live feed payloads.

## Restore

Stop writers first (`make down` or stop the backend). Then:

```bash
docker compose up -d db
# wait until healthy, then:
cat data/backups/<file>.dump | docker compose exec -T db \
  pg_restore -U "${DB_USER}" -d "${DB_NAME}" --clean --if-exists
```

Re-run Flyway/`make verify` after restore. Re-import synthetic Aurora packs if the
dump predates the current demo snapshot.

## Verification

1. `make smoke` against the restored DB (synthetic profile)
2. Confirm `/actuator/health/readiness` is UP
3. Confirm no production secrets appear in dump filenames or CI logs

## Retention

Local dumps are operator-managed. Historical vehicle observations inside the DB
follow the in-app retention policy (default 14 days; see Flyway V4) — that is
separate from filesystem dump retention.
