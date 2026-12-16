#!/usr/bin/env bash
# pragma: allowlist secret
# Linux-safe coherence check: every iosApp Swift source must appear in project.pbxproj
# with unique B1… fileRef and C1… Sources build-file IDs. Does not run xcodebuild.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SWIFT_DIR="${ROOT}/mobile/iosApp/Voynelo" # pragma: allowlist secret
PBX="${ROOT}/mobile/iosApp/Voynelo.xcodeproj/project.pbxproj" # pragma: allowlist secret

if [[ ! -d "$SWIFT_DIR" || ! -f "$PBX" ]]; then
  echo "Missing iosApp sources or pbxproj" >&2
  exit 1
fi

mapfile -t SWIFT_FILES < <(find "$SWIFT_DIR" -maxdepth 1 -name '*.swift' -printf '%f\n' | sort)
missing=0
for f in "${SWIFT_FILES[@]}"; do
  if ! grep -q "path = ${f};" "$PBX"; then
    echo "MISSING fileRef for ${f}" >&2
    missing=1
  fi
  if ! grep -q "${f} in Sources" "$PBX"; then
    echo "MISSING Sources entry for ${f}" >&2
    missing=1
  fi
done

# Reserved IDs must stay on their historical files (do not reuse …12 / …16).
require_id() {
  local id="$1" file="$2"
  if ! grep -q "${id} /\\* ${file} \\*/" "$PBX"; then
    echo "EXPECTED id ${id} bound to ${file}" >&2
    missing=1
  fi
}
require_id "B10000000000000000000012" "RealtimeService.swift"
require_id "B10000000000000000000016" "SharedSdkHost.swift"
require_id "C10000000000000000000012" "RealtimeService.swift in Sources"
require_id "C10000000000000000000016" "SharedSdkHost.swift in Sources"

# Detect duplicate *definitions* (isa = PBXFileReference / PBXBuildFile). References in
# groups/Sources legitimately repeat the same id a second time.
dupes="$(
  grep -E '^\s+[BC]10000000000000000000[0-9A-F]+ /\*.*= \{isa = PBX(FileReference|BuildFile)' "$PBX" \
    | sed -E 's/^\s+([BC]10000000000000000000[0-9A-F]+).*/\1/' \
    | sort | uniq -d || true
)"
if [[ -n "$dupes" ]]; then
  echo "DUPLICATE pbxproj ID definitions:" >&2
  echo "$dupes" >&2
  missing=1
fi

# Settings screen must be registered under a non-reserved id (…17).
require_id "B10000000000000000000017" "SettingsScreen.swift"
require_id "C10000000000000000000017" "SettingsScreen.swift in Sources"

if [[ "$missing" -ne 0 ]]; then
  echo "pbxproj coherence FAILED (${#SWIFT_FILES[@]} swift files checked)" >&2
  exit 1
fi

echo "pbxproj coherence OK — ${#SWIFT_FILES[@]} Swift sources registered"
