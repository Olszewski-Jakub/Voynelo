#!/usr/bin/env bash # pragma: allowlist secret
# Build (if needed) and stage VoyneloShared.framework for Xcode FRAMEWORK_SEARCH_PATHS. # pragma: allowlist secret
# Xcode expands $(SDK_NAME) to versioned values like iphonesimulator27.2 — stage both. # pragma: allowlist secret
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IOS_APP_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
MOBILE_DIR="$(cd "${IOS_APP_DIR}/.." && pwd)"
FRAMEWORK_NAME="VoyneloShared.framework" # pragma: allowlist secret
SRC="${MOBILE_DIR}/shared/build/bin/iosSimulatorArm64/debugFramework/${FRAMEWORK_NAME}"

CONFIGURATION="${CONFIGURATION:-Debug}"
# Prefer Debug framework output for local simulator builds.
GRADLE_TASK=":shared:linkDebugFrameworkIosSimulatorArm64"
if [[ "${CONFIGURATION}" == "Release" ]]; then
  GRADLE_TASK=":shared:linkReleaseFrameworkIosSimulatorArm64"
  SRC="${MOBILE_DIR}/shared/build/bin/iosSimulatorArm64/releaseFramework/${FRAMEWORK_NAME}"
fi

if [[ ! -d "${SRC}" ]]; then
  echo "note: ${FRAMEWORK_NAME} missing — running ${GRADLE_TASK}"
  (
    cd "${MOBILE_DIR}"
    ./gradlew "${GRADLE_TASK}" --no-daemon
  )
fi

if [[ ! -d "${SRC}" ]]; then
  echo "error: expected framework at ${SRC} after Gradle link" >&2
  exit 1
fi

SDK_VER=""
if command -v xcrun >/dev/null 2>&1; then
  SDK_VER="$(xcrun --sdk iphonesimulator --show-sdk-version 2>/dev/null || true)"
fi

DEST_ROOT="${MOBILE_DIR}/shared/build/xcode-frameworks/${CONFIGURATION}"
SDK_NAMES=(iphonesimulator iphoneos)
if [[ -n "${SDK_VER}" ]]; then
  SDK_NAMES+=("iphonesimulator${SDK_VER}" "iphoneos${SDK_VER}")
fi
# Also stage under whatever SDK_NAME Xcode passed in (ACTION / env from build phase).
if [[ -n "${SDK_NAME:-}" ]]; then
  SDK_NAMES+=("${SDK_NAME}")
fi

# Deduplicate without associative arrays (macOS ships Bash 3.2).
DEDUPED=()
for sdk in "${SDK_NAMES[@]}"; do
  already=0
  for seen in "${DEDUPED[@]:-}"; do
    if [[ "$seen" == "$sdk" ]]; then
      already=1
      break
    fi
  done
  [[ "$already" -eq 1 ]] && continue
  DEDUPED+=("$sdk")
done

for sdk in "${DEDUPED[@]}"; do
  DEST="${DEST_ROOT}/${sdk}"
  mkdir -p "${DEST}"
  rm -rf "${DEST}/${FRAMEWORK_NAME}"
  cp -R "${SRC}" "${DEST}/"
  echo "staged ${FRAMEWORK_NAME} -> ${DEST}/"
done
