#!/usr/bin/env bash
# pragma: allowlist secret
# Start PostGIS + Aurora OTP + API on loopback. Live NTA polling stays off.
# The OTP graph is the synthetic Aurora demo canvas, not an Ireland graph.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

GRAPH_DIR="${OTP_GRAPH_DIR:-$ROOT/data/graphs/aurora}"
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

if [[ ! -f "$GRAPH_DIR/graph.obj" ]]; then
  echo "==> Aurora OTP graph missing; building from synthetic GTFS + OSM"
  bash "$ROOT/scripts/build-otp-graph-aurora.sh"
fi

echo "==> Starting PostGIS and Aurora OTP"
docker compose --profile otp up -d postgis otp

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
