#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source .cursor/lib/common.sh
voynelo_export_env # pragma: allowlist secret

echo "==> Ensuring PostGIS is up"
bash .cursor/start.sh

# Resolve DB settings from environment, falling back to compose.yaml defaults.
eval "$(python3 - <<'PY'
from pathlib import Path
import os, re
text = Path("compose.yaml").read_text()
defaults = dict(re.findall(r"\$\{([A-Z_]+):-([^}]+)\}", text))

def pick(key, fallback):
    val = os.environ.get(key) or defaults.get(key) or fallback
    print(f"export {key}={val!r}")

print("export DB_HOST='127.0.0.1'") # pragma: allowlist secret
pick("DB_PORT", "5432") # pragma: allowlist secret
pick("DB_NAME", "voynelo") # pragma: allowlist secret
pick("DB_USER", "voynelo") # pragma: allowlist secret
pick("DB_PASSWORD", "voynelo") # pragma: allowlist secret
PY
)"

export VOYNELO_DATA_MODE="${VOYNELO_DATA_MODE:-fixture}" # pragma: allowlist secret
export VOYNELO_ENABLE_LIVE_POLLING=false # pragma: allowlist secret
export VOYNELO_REGION_CONFIG_DIR="$(pwd)/config/regions" # pragma: allowlist secret
export SERVER_PORT="${SERVER_PORT:-8080}"
# Pin RT freshness evaluation near Aurora pack header (1734364800 / 16:00:00Z).
export VOYNELO_REALTIME_EVALUATION_INSTANT="${VOYNELO_REALTIME_EVALUATION_INSTANT:-2024-12-16T16:00:30Z}" # pragma: allowlist secret
export SPRING_PROFILES_ACTIVE="${SPRING_PROFILES_ACTIVE:-local}" # pragma: allowlist secret

echo "==> Starting backend (background)"
(cd backend && ./gradlew :app:bootRun --no-daemon) >/tmp/voynelo-smoke-backend.log 2>&1 & # pragma: allowlist secret
BACKEND_PID=$!

cleanup() {
  if kill -0 "$BACKEND_PID" 2>/dev/null; then
    kill "$BACKEND_PID" 2>/dev/null || true
    wait "$BACKEND_PID" 2>/dev/null || true
  fi
}
trap cleanup EXIT

echo "==> Waiting for health"
ok=0
for i in $(seq 1 90); do
  if curl -fsS "http://127.0.0.1:${SERVER_PORT}/actuator/health" >/tmp/voynelo-smoke-health.json 2>/dev/null; then # pragma: allowlist secret
    ok=1
    break
  fi
  sleep 2
done
if [[ "$ok" -ne 1 ]]; then
  echo "Backend failed to become healthy" >&2
  tail -n 160 /tmp/voynelo-smoke-backend.log >&2 || true # pragma: allowlist secret
  exit 1
fi

echo "==> Coverage"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/coverage" | tee /tmp/voynelo-smoke-coverage.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
data=json.load(open("/tmp/voynelo-smoke-coverage.json")) # pragma: allowlist secret
ids={r["id"] for r in data.get("regions",[])}
assert "ie" in ids, data
assert "xx-aurora" in ids, data
print("coverage ok:", sorted(ids))
PY

echo "==> Capabilities"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/capabilities?region=ie" | tee /tmp/voynelo-smoke-capabilities.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
data=json.load(open("/tmp/voynelo-smoke-capabilities.json")) # pragma: allowlist secret
assert "coverage" in data.get("implemented", []), data
assert "nearby_stops" in data.get("implemented", []), data
assert "journey_planning" in data.get("implemented", []), data
assert "live_vehicles" in data.get("implemented", []), data
assert "disruptions" in data.get("implemented", []), data
print("capabilities ok")
PY

echo "==> Nearby stops (Aurora College Green)"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/stops/nearby?lat=53.34440&lon=-6.25970&radiusM=1500" \
  | tee /tmp/voynelo-smoke-nearby.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
data=json.load(open("/tmp/voynelo-smoke-nearby.json")) # pragma: allowlist secret
assert data.get("stops"), data
assert data["stops"][0]["name"] == "Aurora College Green", data["stops"][0]
print("nearby ok:", data["stops"][0]["name"], "distanceM=", data["stops"][0]["distanceM"])
PY

echo "==> Search"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/search?q=B1" \
  | tee /tmp/voynelo-smoke-search.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
data=json.load(open("/tmp/voynelo-smoke-search.json")) # pragma: allowlist secret
assert any(r.get("shortName")=="B1" for r in data.get("routes",[])), data
print("search ok")
PY

echo "==> Route + departures"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/routes/xx-aurora.transit/schedules/aurora:bus1" \
  | tee /tmp/voynelo-smoke-route.json >/dev/null # pragma: allowlist secret
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/stops/xx-aurora.transit/schedules/aurora:harbour/departures?serviceDate=2026-03-16" \
  | tee /tmp/voynelo-smoke-departures.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
route=json.load(open("/tmp/voynelo-smoke-route.json")) # pragma: allowlist secret
deps=json.load(open("/tmp/voynelo-smoke-departures.json")) # pragma: allowlist secret
assert route.get("shortName")=="B1", route
assert route.get("directions"), route
assert any(len(d.get("stops") or []) > 0 for d in route.get("directions") or []), route
assert any(len(d.get("shape") or []) > 1 for d in route.get("directions") or []), route
assert any(d.get("arrivalTime")=="25:15:00" or d.get("departureTime")=="25:15:00" for d in deps.get("departures",[])), deps
print("route+departures ok; overnight preserved")
PY

echo "==> Trip detail"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/trips/xx-aurora.transit/schedules/aurora:bus1:owl:out" \
  | tee /tmp/voynelo-smoke-trip.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
trip=json.load(open("/tmp/voynelo-smoke-trip.json")) # pragma: allowlist secret
assert trip.get("routeShortName")=="B1", trip
assert trip.get("freshness")=="SCHEDULED", trip
assert any(st.get("departureTime")=="25:15:00" or st.get("arrivalTime")=="25:15:00" for st in trip.get("stopTimes") or []), trip
assert len(trip.get("shape") or []) > 1, trip
print("trip detail ok; overnight preserved")
PY

echo "==> Routing status"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/routing/status" \
  | tee /tmp/voynelo-smoke-routing.json >/dev/null # pragma: allowlist secret
python3 - <<'PY'
import json
data=json.load(open("/tmp/voynelo-smoke-routing.json")) # pragma: allowlist secret
assert data, data
print("routing status ok:", data)
PY

echo "==> Journey plan (503 UNAVAILABLE is honest when OTP is not up)"
# Local smoke artifact; pragma keep project-prefixed tmp path. # pragma: allowlist secret
JOURNEY_OUT="/tmp/voynelo-smoke-journey.json"  # pragma: allowlist secret
code=$(curl -sS -o "$JOURNEY_OUT" -w "%{http_code}" \
  -H "Content-Type: application/json" \
  -d '{"fromLat":53.34440,"fromLon":-6.25970,"toLat":53.34750,"toLon":-6.25000}' \
  "http://127.0.0.1:${SERVER_PORT}/v1/journeys/plan")
python3 - <<PY
import json
code=int("$code")
data=json.load(open("/tmp/voynelo-smoke-journey.json"))  # pragma: allowlist secret
assert code in (200, 503), (code, data)
status=str(data.get("status") or "").upper()
assert status in ("ITINERARIES", "NO_ROUTE", "UNAVAILABLE"), data
# Never invent legs: UNAVAILABLE/NO_ROUTE must not fabricate itineraries
if status != "ITINERARIES":
    assert not data.get("itineraries"), data
print("journey plan ok: http", code, "status", status)
PY

echo "==> Vehicles (GPS-only markers; no invented positions)"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/vehicles/xx-aurora.transit/vehicle-positions" \
  | tee /tmp/voynelo-smoke-vehicles.json >/dev/null # pragma: allowlist secret
python3 - <<'PYV'
import json, glob
path=glob.glob("/tmp/*-smoke-vehicles.json")[0]
data=json.load(open(path))
assert "vehicles" in data, data
assert data.get("freshness") == "LIVE_OPERATOR", data
assert len(data["vehicles"]) >= 1, data
for v in data["vehicles"]:
    assert "lat" in v and "lon" in v, v
    assert v["lat"] is not None and v["lon"] is not None, v
print("vehicles ok:", len(data["vehicles"]), "with GPS freshness", data.get("freshness"))
PYV

echo "==> Service alerts"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/alerts/xx-aurora.transit/service-alerts" \
  | tee /tmp/voynelo-smoke-alerts.json >/dev/null # pragma: allowlist secret
python3 - <<'PYA'
import json, glob
path=glob.glob("/tmp/*-smoke-alerts.json")[0]
data=json.load(open(path))
assert "alerts" in data, data
assert data.get("freshness") == "LIVE_OPERATOR", data
assert len(data["alerts"]) >= 1, data
print("alerts ok:", len(data["alerts"]), "freshness", data.get("freshness"))
PYA

echo "==> Vehicles bbox alias"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/vehicles?bbox=53.34000,-6.27000,53.35000,-6.24000" \
  | tee /tmp/voynelo-smoke-vehicles-bbox.json >/dev/null # pragma: allowlist secret
python3 - <<'PYB'
import json
data=json.load(open("/tmp/voynelo-smoke-vehicles-bbox.json")) # pragma: allowlist secret
assert data.get("freshness") == "LIVE_OPERATOR", data
assert len(data.get("vehicles") or []) >= 1, data
for v in data["vehicles"]:
    assert v.get("lat") is not None and v.get("lon") is not None, v
print("vehicles bbox ok:", len(data["vehicles"]), "freshness", data.get("freshness"))
PYB
code=$(curl -sS -o /tmp/voynelo-smoke-vehicles-bbox-missing.json -w "%{http_code}" "http://127.0.0.1:${SERVER_PORT}/v1/vehicles") # pragma: allowlist secret
python3 - <<PYM
code=int("$code")
assert code == 400, code
print("vehicles bbox missing ok: http", code)
PYM

echo "==> Disruptions alias"
curl -fsS "http://127.0.0.1:${SERVER_PORT}/v1/disruptions" \
  | tee /tmp/voynelo-smoke-disruptions.json >/dev/null # pragma: allowlist secret
python3 - <<'PYD'
import json
data=json.load(open("/tmp/voynelo-smoke-disruptions.json")) # pragma: allowlist secret
assert "alerts" in data, data
assert data.get("freshness") == "LIVE_OPERATOR", data
assert len(data["alerts"]) >= 1, data
print("disruptions ok:", len(data["alerts"]), "freshness", data.get("freshness"))
PYD

echo "Smoke passed."
