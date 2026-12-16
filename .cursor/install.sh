#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
# Bootstrap starter files without assuming the application has been generated.
# Cursor setup agent should extend this once the real project exists.
if ! command -v java >/dev/null || ! java -version 2>&1 | grep -Eq 'version "21([."]|-)'; then
  echo "JDK 21 required; installing on Ubuntu."
  if ! command -v apt-get >/dev/null; then
    echo "Install JDK 21 using appropriate OS tooling." >&2; exit 1
  fi
  if [[ $(id -u) -eq 0 ]]; then
    apt-get update && apt-get install -y openjdk-21-jdk
  else
    sudo apt-get update && sudo apt-get install -y openjdk-21-jdk
  fi
  if ! java -version 2>&1 | grep -Eq 'version "21([."]|-)'; then
    echo "Select JDK 21 in PATH/JAVA_HOME; setup agent must resolve this." >&2; exit 1
  fi
fi
java -version
# Gradle wrappers will be generated in phase 0, not downloaded blindly here.
for dir in . backend mobile; do
  if [[ -f "$dir/gradlew" ]]; then
    (cd "$dir" && bash ./gradlew --no-daemon help)
  fi
done
# Android SDK, Docker and Gradle dependency warm-up are added/verified by the setup
# agent after compatible target versions and project files have been selected.
echo "Install stage complete. Verify Android SDK and Docker in phase 0."
