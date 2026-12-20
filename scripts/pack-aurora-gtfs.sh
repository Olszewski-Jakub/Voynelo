#!/usr/bin/env bash
# Build a deterministic GTFS zip from fixtures/synthetic/aurora/gtfs/*.txt  # pragma: allowlist secret
# No network access. Member order and timestamps are fixed for stable hashes.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SRC="$ROOT/fixtures/synthetic/aurora/gtfs"  # pragma: allowlist secret
OUT_DIR="$ROOT/fixtures/synthetic/aurora/dist"  # pragma: allowlist secret
OUT_ZIP="$OUT_DIR/aurora-gtfs.zip"
STAGE="$(mktemp -d "${TMPDIR:-/tmp}/aurora-gtfs.XXXXXX")"

cleanup() {
  rm -rf "$STAGE"
}
trap cleanup EXIT

REQUIRED=(
  agency.txt
  stops.txt
  routes.txt
  trips.txt
  stop_times.txt
  calendar.txt
  calendar_dates.txt
  shapes.txt
  feed_info.txt
  translations.txt
)

mkdir -p "$OUT_DIR"
rm -f "$OUT_ZIP"

missing=0
for f in "${REQUIRED[@]}"; do
  if [[ ! -f "$SRC/$f" ]]; then
    echo "ERROR: missing required GTFS table: $SRC/$f" >&2
    missing=1
  fi
done
if [[ "$missing" -ne 0 ]]; then
  exit 1
fi

# Copy with normalised LF endings and no trailing whitespace noise.
for f in "${REQUIRED[@]}"; do
  # Strip CR if present; ensure final newline.
  python3 - "$SRC/$f" "$STAGE/$f" <<'PY'
import pathlib, sys
src, dst = map(pathlib.Path, sys.argv[1:3])
text = src.read_bytes().replace(b"\r\n", b"\n").replace(b"\r", b"\n")
if not text.endswith(b"\n"):
    text += b"\n"
dst.write_bytes(text)
PY
  # Fixed mtime for deterministic zip (Unix epoch 2026-01-01 00:00:00 UTC).
  touch -d "2026-01-01 00:00:00 UTC" "$STAGE/$f"
done

(
  cd "$STAGE"
  # Sorted member names; -X strips extra attrs; -o keeps the touch mtimes.
  # zip stores DOS time; fixed mtime keeps the archive reproducible on the same zip version.
  zip -X -o -q "$OUT_ZIP" "${REQUIRED[@]}"
)

bytes="$(wc -c <"$OUT_ZIP" | tr -d ' ')"
sha="$(sha256sum "$OUT_ZIP" | awk '{print $1}')"
echo "Packed $OUT_ZIP ($bytes bytes)"
echo "sha256 $sha"
echo "members: ${REQUIRED[*]}"
