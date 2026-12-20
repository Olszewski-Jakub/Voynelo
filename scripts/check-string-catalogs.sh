#!/usr/bin/env bash
# English catalogs must share the same keys so a later language can be added without renaming.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ANDROID="${ROOT}/mobile/androidApp/src/main/res/values/strings.xml"
IOS="${ROOT}/mobile/iosApp/Voynelo/Localizable.strings" # pragma: allowlist secret
PBX="${ROOT}/mobile/iosApp/Voynelo.xcodeproj/project.pbxproj" # pragma: allowlist secret

if [[ ! -f "$ANDROID" || ! -f "$IOS" ]]; then
  echo "Missing Android or iOS English string catalog" >&2
  exit 1
fi

python3 - "$ANDROID" "$IOS" "$PBX" "$ROOT" <<'PY'
import re, sys
from pathlib import Path

android_path, ios_path, pbx_path, root = sys.argv[1:]
android = open(android_path, encoding="utf-8").read()
ios = open(ios_path, encoding="utf-8").read()
pbx = open(pbx_path, encoding="utf-8").read()
android_keys = re.findall(r'<string name="([^"]+)"', android)
ios_keys = re.findall(r'^"([^"]+)"\s*=', ios, re.M)
if len(android_keys) != len(set(android_keys)):
    print("Duplicate Android catalog keys", file=sys.stderr)
    sys.exit(1)
if len(ios_keys) != len(set(ios_keys)):
    print("Duplicate iOS catalog keys", file=sys.stderr)
    sys.exit(1)
android_set = set(android_keys)
ios_set = set(ios_keys)
missing_ios = sorted(android_set - ios_set)
missing_android = sorted(ios_set - android_set)
if missing_ios or missing_android:
    if missing_ios:
        print("Keys missing from iOS catalog:", ", ".join(missing_ios), file=sys.stderr)
    if missing_android:
        print("Keys missing from Android catalog:", ", ".join(missing_android), file=sys.stderr)
    sys.exit(1)
required = [
    "tab_nearby",
    "tab_favourites",
    "tab_search",
    "tab_plan",
    "tab_live",
    "location_optional_title",
    "location_optional_body",
    "settings_preferences_body",
    "freshness_scheduled",
    "freshness_live_operator",
    "search_title",
    "favourites_title",
    "live_title",
    "plan_title",
    "nearby_title",
    "departures_title",
]
for key in required:
    if key not in android_set or key not in ios_set:
        print(f"Required catalog key missing: {key}", file=sys.stderr)
        sys.exit(1)

android_refs = set()
for path in Path(root, "mobile/androidApp/src/main/kotlin").rglob("*.kt"):
    android_refs |= set(re.findall(r"R\.string\.([A-Za-z0-9_]+)", path.read_text(encoding="utf-8")))
ios_refs = set()
for path in Path(root, "mobile/iosApp/Voynelo").glob("*.swift"):  # pragma: allowlist secret
    ios_refs |= set(re.findall(r'L10n\.(?:t|format)\(\s*"([^"]+)"', path.read_text(encoding="utf-8")))
missing_android_refs = sorted(android_refs - android_set)
missing_ios_refs = sorted(ios_refs - ios_set)
if missing_android_refs or missing_ios_refs:
    if missing_android_refs:
        print("Android lookups missing from catalog:", ", ".join(missing_android_refs), file=sys.stderr)
    if missing_ios_refs:
        print("iOS lookups missing from catalog:", ", ".join(missing_ios_refs), file=sys.stderr)
    sys.exit(1)
if "Localizable.strings in Resources" not in pbx:
    print("pbxproj must include Localizable.strings in Resources", file=sys.stderr)
    sys.exit(1)
print(f"string catalogs OK — {len(android_set)} Android keys, {len(ios_set)} iOS keys")
PY
