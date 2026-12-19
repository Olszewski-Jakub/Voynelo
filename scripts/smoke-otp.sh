#!/usr/bin/env bash
# pragma: allowlist secret
# Smoke the xx-aurora OTP tiny graph: health + one GraphQL plan (or honest failure).
# Prefers an already-running OTP on OTP_BASE_URL; otherwise builds + serves briefly.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GRAPH_DIR="${OTP_GRAPH_DIR:-$ROOT/data/graphs/aurora}"
OTP_BASE_URL="${OTP_BASE_URL:-http://127.0.0.1:8081}"
ARTIFACT_DIR="${OTP_SMOKE_ARTIFACT_DIR:-/opt/cursor/artifacts}"
mkdir -p "$ARTIFACT_DIR" "$ROOT/logs" 2>/dev/null || true
LOG="$ARTIFACT_DIR/otp-smoke.log"
PLAN_OUT="$ARTIFACT_DIR/otp-plan-response.json"

STARTED_OTP=0
OTP_CID=""

cleanup() {
  if [[ "$STARTED_OTP" -eq 1 && -n "$OTP_CID" ]]; then
    docker stop "$OTP_CID" >/dev/null 2>&1 || true
  fi
}
trap cleanup EXIT

log() { echo "$*" | tee -a "$LOG"; }

: >"$LOG"
log "==> Aurora OTP smoke ($(date -u +%Y-%m-%dT%H:%M:%SZ))"

otp_healthy() {
  # Prefer ActuatorAPI when enabled; fall back to a cheap GraphQL ping.
  curl -fsS --max-time 3 "${OTP_BASE_URL}/otp/actuators/health" >/dev/null 2>&1 && return 0
  curl -fsS --max-time 3 -X POST \
    -H "Content-Type: application/json" \
    -d '{"query":"{ __typename }"}' \
    "${OTP_BASE_URL}/otp/gtfs/v1" >/dev/null 2>&1
}

if otp_healthy; then
  log "OTP already healthy at ${OTP_BASE_URL}"
else
  GTFS_ZIP="$ROOT/fixtures/synthetic/aurora/dist/aurora-gtfs.zip" # pragma: allowlist secret
  OSM_PBF="$ROOT/fixtures/synthetic/aurora/osm/aurora-tiny.osm.pbf" # pragma: allowlist secret
  if [[ ! -f "$GRAPH_DIR/graph.obj" ]] \
    || ! cmp -s "$GTFS_ZIP" "$GRAPH_DIR/aurora-gtfs.zip" \
    || ! cmp -s "$OSM_PBF" "$GRAPH_DIR/aurora-tiny.osm.pbf"; then
    log "Building graph (missing or stale inputs)…"
    bash "$ROOT/scripts/build-otp-graph-aurora.sh" 2>&1 | tee -a "$LOG"
  fi
  log "Starting OTP container…"
  OTP_CID=$(
    docker run -d \
      --name "aurora-otp-smoke-$$" \
      -e JAVA_TOOL_OPTIONS="${OTP_SERVE_JAVA_OPTS:--Xmx2G}" \
      -p "127.0.0.1:8081:8080" \
      -v "$GRAPH_DIR:/var/opentripplanner" \
      "${OTP_IMAGE:-opentripplanner/opentripplanner:2.10.0}" \
      --load --serve
  )
  STARTED_OTP=1
  ok=0
  for i in $(seq 1 90); do
    if otp_healthy; then
      ok=1
      break
    fi
    sleep 2
  done
  if [[ "$ok" -ne 1 ]]; then
    log "OTP failed to become healthy"
    docker logs "$OTP_CID" 2>&1 | tee -a "$LOG" | tail -n 80 || true
    exit 1
  fi
  log "OTP healthy"
fi

# Weekday morning within aurora:weekday calendar (2026-03-16 is Monday).
# OD: near College Green → near Harbour (walk + transit on tiny graph).
QUERY='{"query":"query { plan(from: {lat: 53.34440, lon: -6.25970}, to: {lat: 53.34750, lon: -6.25000}, date: \"2026-03-16\", time: \"07:50:00\", numItineraries: 3, transportModes: [{mode: WALK},{mode: TRANSIT}]) { itineraries { duration numberOfTransfers legs { mode duration from { name lat lon } to { name lat lon } route { gtfsId shortName } legGeometry { points } } } } }"}'

log "==> GraphQL plan POST ${OTP_BASE_URL}/otp/gtfs/v1"
HTTP_CODE=$(curl -sS -o "$PLAN_OUT" -w "%{http_code}" \
  -X POST \
  -H "Content-Type: application/json" \
  -H "OTPTimeout: 180000" \
  --data "$QUERY" \
  "${OTP_BASE_URL}/otp/gtfs/v1" || true)
log "HTTP $HTTP_CODE"
python3 - <<PY | tee -a "$LOG"
import json, sys
from pathlib import Path
path = Path("$PLAN_OUT")
http = "$HTTP_CODE"
if http != "200":
    print(f"FAIL: unexpected HTTP {http}")
    print(path.read_text()[:2000] if path.exists() else "(no body)")
    sys.exit(1)
data = json.loads(path.read_text())
if data.get("errors"):
    print("GraphQL errors:", json.dumps(data["errors"], indent=2)[:2000])
    # Honest failure path — still exit non-zero for CI smoke, but leave artifacts.
    sys.exit(2)
plan = (data.get("data") or {}).get("plan") or {}
itins = plan.get("itineraries") or []
if not itins:
    print("NO_ROUTE: plan returned zero itineraries (honest empty result, not fabricated)")
    print(json.dumps(data, indent=2)[:2000])
    sys.exit(3)
print(f"PASS: {len(itins)} itinerary(ies)")
for i, it in enumerate(itins, 1):
    legs = it.get("legs") or []
    modes = " + ".join(
        (leg.get("route") or {}).get("shortName") or leg.get("mode") or "?"
        for leg in legs
    )
    print(f"  #{i} duration={it.get('duration')}s transfers={it.get('numberOfTransfers')} :: {modes}")
    geometry_legs = 0
    for leg in legs:
        points = ((leg.get("legGeometry") or {}).get("points") or "")
        if points:
            geometry_legs += 1
        print(
            f"      {leg.get('mode')} {leg.get('duration')}s "
            f"{(leg.get('from') or {}).get('name')} -> {(leg.get('to') or {}).get('name')} "
            f"geometryChars={len(points)}"
        )
    if geometry_legs == 0:
        print("FAIL: OTP returned itineraries without legGeometry points")
        sys.exit(4)
PY

log "Smoke OTP artifacts: $PLAN_OUT"
log "Smoke OTP passed."
