#!/usr/bin/env bash
# pragma: allowlist secret
# Start PostGIS + Aurora OTP + API on loopback. Live NTA polling stays off.
# The OTP graph is the synthetic Aurora demo canvas, not an Ireland graph.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

GRAPH_DIR="${OTP_GRAPH_DIR:-$ROOT/data/graphs/aurora}"
GTFS_ZIP="$ROOT/fixtures/synthetic/aurora/dist/aurora-gtfs.zip" # pragma: allowlist secret
OSM_PBF="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm.pbf" # pragma: allowlist secret
API_PORT="${API_PORT:-8080}"
OTP_BASE_URL="${OTP_BASE_URL:-http://127.0.0.1:8081}"

otp_healthy() {
  curl -fsS --max-time 3 "${OTP_BASE_URL}/otp/actuators/health" >/dev/null 2>&1 && return 0
  curl -fsS --max-time 3 -X POST \
    -H "Content-Type: application/json" \
    -d '{"query":"{ __typename }"}' \
    "${OTP_BASE_URL}/otp/gtfs/v1" >/dev/null 2>&1
}

api_ready() {
  curl -fsS --max-time 3 "http://127.0.0.1:${API_PORT}/actuator/health/readiness" >/dev/null 2>&1
}

graph_inputs_changed() {
  [[ ! -f "$GRAPH_DIR/graph.obj" ]] && return 0
  [[ ! -f "$GTFS_ZIP" || ! -f "$GRAPH_DIR/aurora-gtfs.zip" ]] && return 0
  [[ ! -f "$OSM_PBF" || ! -f "$GRAPH_DIR/aurora-tiny.osm.pbf" ]] && return 0
  ! cmp -s "$GTFS_ZIP" "$GRAPH_DIR/aurora-gtfs.zip" && return 0
  ! cmp -s "$OSM_PBF" "$GRAPH_DIR/aurora-tiny.osm.pbf" && return 0
  return 1
}

GRAPH_REBUILT=0
if graph_inputs_changed; then
  echo "==> Aurora OTP graph missing or stale; building from synthetic GTFS + OSM"
  bash "$ROOT/scripts/build-otp-graph-aurora.sh"
  GRAPH_REBUILT=1
fi

echo "==> Starting PostGIS and Aurora OTP"
if [[ "$GRAPH_REBUILT" -eq 1 ]]; then
  docker compose --profile otp up -d --force-recreate postgis otp
else
  docker compose --profile otp up -d postgis otp
fi

ok=0
for _ in $(seq 1 90); do
  if otp_healthy; then
    ok=1
    break
  fi
  sleep 2
done
if [[ "$ok" -ne 1 ]]; then
  echo "OTP failed to become healthy at ${OTP_BASE_URL}" >&2
  docker compose --profile otp logs otp | tail -n 80 >&2 || true
  exit 1
fi
echo "OTP healthy at ${OTP_BASE_URL} (synthetic Aurora graph)"

echo "==> Starting API with OTP enabled"
# Default compose leaves OTP disabled so a bare `docker compose up api` stays ready.
export VOYNELO_OTP_ENABLED=true # pragma: allowlist secret
docker compose --profile otp up -d --build api

ok=0
for _ in $(seq 1 90); do
  if api_ready; then
    ok=1
    break
  fi
  sleep 2
done
if [[ "$ok" -ne 1 ]]; then
  echo "API failed readiness at http://127.0.0.1:${API_PORT}" >&2
  docker compose --profile otp logs api | tail -n 80 >&2 || true
  exit 1
fi

echo "Stack ready: API http://127.0.0.1:${API_PORT}  OTP ${OTP_BASE_URL}"
echo "Journey plans use the synthetic Aurora graph. Live NTA polling stays off."
docker compose --profile otp ps
