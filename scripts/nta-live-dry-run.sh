#!/usr/bin/env bash
# Bounded, opt-in NTA GTFSR dry-run. Never enables live polling in config.
# Default CI / make stack paths must not invoke this script.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENDPOINT="${NTA_DRY_RUN_URL:-https://api.nationaltransport.ie/gtfsr/v2/TripUpdates}"
HEADER_NAME="${NTA_AUTH_HEADER:-Ocp-Apim-Subscription-Key}"
TIMEOUT_SECS="${NTA_DRY_RUN_TIMEOUT_SECS:-15}"
CONFIRM="${NTA_DRY_RUN_CONFIRM:-}"

usage() {
  cat <<'EOF'
Usage:
  NTA_API_KEY=… NTA_DRY_RUN_CONFIRM=1 make nta-dry-run

Behaviour:
  - Without NTA_API_KEY: exits 2 and prints NOT RUN (no HTTP).
  - Without NTA_DRY_RUN_CONFIRM=1: exits 2 and refuses to call the network.
  - With both: one GET to the TripUpdates URL, prints status/bytes, exits 0 on HTTP 2xx.

Does not flip enabledInLiveMode, does not start polling, does not download GTFS ZIPs.
EOF
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  usage
  exit 0
fi

if [[ -z "${NTA_API_KEY:-}" ]]; then
  cat <<'EOF'
NTA live dry-run: NOT RUN
Reason: NTA_API_KEY is unset.
Add the key via Cloud Agent Secrets on the environment dashboard
(https://cursor.com/dashboard/cloud-agents/environments/e/c58de40a-f94f-11f1-b7dd-16e7ca6d3c6c),
a private local .env, or shell export — never paste into chat or commit it.
App Secrets (Apps dashboard) do not inject into agent shells or make stack.
Default synthetic Aurora packs stay unchanged.
EOF
  exit 2
fi

if [[ "$CONFIRM" != "1" && "$CONFIRM" != "true" && "$CONFIRM" != "yes" ]]; then
  cat <<'EOF'
NTA live dry-run: NOT RUN
Reason: confirmation missing (set NTA_DRY_RUN_CONFIRM=1).
This guard prevents accidental quota use. Config live feeds stay off.
EOF
  exit 2
fi

tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT
body="$tmpdir/body.bin"
headers="$tmpdir/headers.txt"

set +e
http_code="$(
  curl -sS \
    --max-time "$TIMEOUT_SECS" \
    --connect-timeout 10 \
    -D "$headers" \
    -o "$body" \
    -w '%{http_code}' \
    -H "${HEADER_NAME}: ${NTA_API_KEY}" \
    -H 'Accept: application/x-protobuf, application/octet-stream, */*' \
    "$ENDPOINT"
)"
curl_status=$?
set -e

bytes=0
if [[ -f "$body" ]]; then
  bytes="$(wc -c <"$body" | tr -d ' ')"
fi

echo "NTA live dry-run"
echo "  endpoint: $ENDPOINT"
echo "  curl_exit: $curl_status"
echo "  http_status: ${http_code:-none}"
echo "  body_bytes: $bytes"
echo "  live_polling_config: unchanged (enabledInLiveMode remains off in config/regions/ie.yaml)"
echo "  note: single request only; not a schedule import or continuous poll"

if [[ "$curl_status" -ne 0 ]]; then
  echo "Result: FAIL (transport error)"
  exit 1
fi

case "$http_code" in
  2??)
    echo "Result: PASS (HTTP $http_code) — auth/header path responded; payload not fully validated here"
    exit 0
    ;;
  401|403)
    echo "Result: FAIL (HTTP $http_code) — key rejected or missing entitlement; NOT VERIFIED"
    exit 1
    ;;
  *)
    echo "Result: FAIL (HTTP $http_code) — unexpected response; NOT VERIFIED"
    exit 1
    ;;
esac
