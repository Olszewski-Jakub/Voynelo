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
assert "journey_planning" in data.get("planned", []), data
print("capabilities ok")
PY

echo "Smoke passed."
