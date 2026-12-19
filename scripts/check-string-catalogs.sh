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

python3 - "$ANDROID" "$IOS" "$PBX" <<'PY'
import re, sys
android_path, ios_path, pbx_path = sys.argv[1:]
android = open(android_path, encoding="utf-8").read()
ios = open(ios_path, encoding="utf-8").read()
pbx = open(pbx_path, encoding="utf-8").read()
android_keys = set(re.findall(r'<string name="([^"]+)"', android))
ios_keys = set(re.findall(r'^"([^"]+)"\s*=', ios, re.M))
# iOS settings title is shorter; Android has extra settings chrome keys.
android_only_ok = {
    "settings_pane_title",
    "settings_back",
    "settings_loading",
    "settings_empty_title",
    "settings_offline",
    "settings_error_title",
    "settings_privacy",
    "settings_about_title",
    "settings_about_body",
    "settings_coverage_notes",
    "settings_capabilities_warnings",
}
ios_only_ok = {
    "settings_units",
    "settings_units_metric",
    "settings_appearance",
    "settings_appearance_system",
}
missing_ios = sorted((android_keys - android_only_ok) - ios_keys)
missing_android = sorted((ios_keys - ios_only_ok) - android_keys)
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
]
for key in required:
    if key not in android_keys or key not in ios_keys:
        print(f"Required catalog key missing: {key}", file=sys.stderr)
        sys.exit(1)
if "Localizable.strings in Resources" not in pbx:
    print("pbxproj must include Localizable.strings in Resources", file=sys.stderr)
    sys.exit(1)
print(f"string catalogs OK — {len(android_keys)} Android keys, {len(ios_keys)} iOS keys")
PY
