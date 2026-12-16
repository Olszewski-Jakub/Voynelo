#!/usr/bin/env bash
# One-shot NTA TripUpdates download into data/live-cache/ (gitignored).
# Requires NTA_API_KEY + NTA_DRY_RUN_CONFIRM=1. Does not enable continuous polling.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENDPOINT="${NTA_DRY_RUN_URL:-https://api.nationaltransport.ie/gtfsr/v2/TripUpdates}"
HEADER_NAME="${NTA_AUTH_HEADER:-Ocp-Apim-Subscription-Key}"
TIMEOUT_SECS="${NTA_DRY_RUN_TIMEOUT_SECS:-20}"
CONFIRM="${NTA_DRY_RUN_CONFIRM:-}"
OUT_DIR="${ROOT}/data/live-cache"
OUT_FILE="${OUT_DIR}/trip-updates.pb"

if [[ -z "${NTA_API_KEY:-}" ]]; then
  echo "NTA live fetch sample: NOT RUN (NTA_API_KEY unset)"
  exit 2
fi
if [[ "$CONFIRM" != "1" && "$CONFIRM" != "true" && "$CONFIRM" != "yes" ]]; then
  echo "NTA live fetch sample: NOT RUN (set NTA_DRY_RUN_CONFIRM=1)"
  exit 2
fi

mkdir -p "$OUT_DIR"
set +e
http_code="$(
  curl -sS \
    --max-time "$TIMEOUT_SECS" \
    --connect-timeout 10 \
    -o "$OUT_FILE" \
    -w '%{http_code}' \
    -H "${HEADER_NAME}: ${NTA_API_KEY}" \
    -H 'Accept: application/x-protobuf, application/octet-stream, */*' \
    "$ENDPOINT"
)"
st=$?
set -e
bytes=0
[[ -f "$OUT_FILE" ]] && bytes="$(wc -c <"$OUT_FILE" | tr -d ' ')"

echo "NTA live fetch sample"
echo "  endpoint: $ENDPOINT"
echo "  curl_exit: $st"
echo "  http_status: ${http_code:-none}"
echo "  bytes: $bytes"
echo "  output: $OUT_FILE"
echo "  note: one-shot only; ie.yaml enabledInLiveMode unchanged; no continuous poller"

if [[ "$st" -ne 0 ]]; then
  echo "Result: FAIL (transport)"
  exit 1
fi
case "$http_code" in
  2??)
    if [[ "$bytes" -lt 16 ]]; then
      echo "Result: FAIL (payload too small to be a GTFS-RT FeedMessage)"
      exit 1
    fi
    echo "Result: PASS — sample cached locally for offline inspection (NOT a production import)"
    exit 0
    ;;
  *)
    echo "Result: FAIL (HTTP $http_code)"
    rm -f "$OUT_FILE"
    exit 1
    ;;
esac
