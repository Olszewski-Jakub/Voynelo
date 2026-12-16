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

# MapLibre nearby map sources (…18–…1A).
require_id "B10000000000000000000018" "MapStyleConfig.swift"
require_id "C10000000000000000000018" "MapStyleConfig.swift in Sources"
require_id "B10000000000000000000019" "NearbyStopsMapView.swift"
require_id "C10000000000000000000019" "NearbyStopsMapView.swift in Sources"
require_id "B1000000000000000000001A" "LocationPermissionModel.swift"
require_id "C1000000000000000000001A" "LocationPermissionModel.swift in Sources"

# MapLibre Native iOS via SPM: pinned exact version, linked product, lockfile in sync.
MAPLIBRE_VERSION="7.1.0"
MAPLIBRE_REPO="https://github.com/maplibre/maplibre-gl-native-distribution"
RESOLVED="${ROOT}/mobile/iosApp/Voynelo.xcodeproj/project.xcworkspace/xcshareddata/swiftpm/Package.resolved" # pragma: allowlist secret
require_text() {
  local needle="$1" what="$2"
  if ! grep -qF -- "$needle" "$PBX"; then
    echo "MISSING ${what}" >&2
    missing=1
  fi
}
require_text "repositoryURL = \"${MAPLIBRE_REPO}\";" "MapLibre XCRemoteSwiftPackageReference"
require_text "kind = exactVersion;" "MapLibre exactVersion requirement"
require_text "version = ${MAPLIBRE_VERSION};" "MapLibre version ${MAPLIBRE_VERSION}"
require_text "productName = MapLibre;" "MapLibre XCSwiftPackageProductDependency"
require_text "D10000000000000000000001 /* MapLibre in Frameworks */," "MapLibre in Frameworks build phase"
require_text "E10000000000000000000001 /* MapLibre */," "MapLibre packageProductDependencies entry"
require_text "F10000000000000000000001 /* XCRemoteSwiftPackageReference \"maplibre-gl-native-distribution\" */," \
  "MapLibre packageReferences entry"
if [[ ! -f "$RESOLVED" ]]; then
  echo "MISSING Package.resolved at ${RESOLVED}" >&2
  missing=1
elif ! grep -qF "\"version\" : \"${MAPLIBRE_VERSION}\"" "$RESOLVED" \
  || ! grep -qF "\"location\" : \"${MAPLIBRE_REPO}\"" "$RESOLVED"; then
  echo "Package.resolved does not pin ${MAPLIBRE_REPO} @ ${MAPLIBRE_VERSION}" >&2
  missing=1
fi
if ! grep -q "^import MapLibre$" "${SWIFT_DIR}/NearbyStopsMapView.swift"; then
  echo "NearbyStopsMapView.swift must import MapLibre" >&2
  missing=1
fi
# Map style URL trust: reject embedded credentials (parity with Android MapStyleConfig).
MAP_STYLE="${SWIFT_DIR}/MapStyleConfig.swift"
if ! grep -qF 'url.user != nil || url.password != nil' "$MAP_STYLE"; then
  echo "MapStyleConfig.swift must reject URL userinfo (url.user / url.password)" >&2
  missing=1
fi
if ! grep -qF 'tiles.openfreemap.org/styles/positron' "$MAP_STYLE"; then
  echo "MapStyleConfig.swift must default to OpenFreeMap https positron style" >&2
  missing=1
fi
if ! grep -qF 'https://tiles.openfreemap.org/styles/' "$MAP_STYLE"; then
  echo "MapStyleConfig.swift defaults must use https OpenFreeMap styles" >&2
  missing=1
fi
if ! grep -q "NSLocationWhenInUseUsageDescription" "${SWIFT_DIR}/Info.plist"; then
  echo "Info.plist missing NSLocationWhenInUseUsageDescription (location opt-in)" >&2
  missing=1
fi

if [[ "$missing" -ne 0 ]]; then
  echo "pbxproj coherence FAILED (${#SWIFT_FILES[@]} swift files checked)" >&2
  exit 1
fi

echo "pbxproj coherence OK — ${#SWIFT_FILES[@]} Swift sources registered"
