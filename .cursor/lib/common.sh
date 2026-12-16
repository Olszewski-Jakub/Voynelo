#!/usr/bin/env bash
# Shared pins and helpers for the Voynelo cloud development environment. # pragma: allowlist secret
# Source this file. Do not execute it directly.

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
  echo "Source .cursor/lib/common.sh; do not execute it." >&2
  exit 1
fi

# Toolchain pins. Ubuntu packages that already ship on the image are installed
# by name in base-install.sh; third-party downloads are pinned by version and checksum.
VOYNELO_JAVA_HOME_DEFAULT=/usr/lib/jvm/java-21-openjdk-amd64 # pragma: allowlist secret
VOYNELO_ANDROID_HOME=/opt/android-sdk # pragma: allowlist secret
VOYNELO_GRADLE_VERSION=9.9.4 # pragma: allowlist secret
VOYNELO_GRADLE_SHA256=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b # pragma: allowlist secret
VOYNELO_GRADLE_HOME=/opt/gradle/gradle-9.9.4 # pragma: allowlist secret
VOYNELO_GRADLE_USER_HOME=/opt/caches/gradle # pragma: allowlist secret

VOYNELO_CMDLINE_TOOLS_REVISION=24.0 # pragma: allowlist secret
VOYNELO_CMDLINE_TOOLS_ZIP=commandlinetools-linux-17093898_latest.zip # pragma: allowlist secret
VOYNELO_CMDLINE_TOOLS_SHA256=c71a5ad028f8cd0ed744b0876beb0007f93d082a7ba3e215685bb2b6420da9d3 # pragma: allowlist secret
VOYNELO_CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/${VOYNELO_CMDLINE_TOOLS_ZIP}" # pragma: allowlist secret

# API 36 and 37.0 plus matching build-tools. The published platform id is android-37.0.
# AGP 9.6 documents API 37 as its maximum. Preview API 38 is not installed.
VOYNELO_ANDROID_PACKAGES=( # pragma: allowlist secret
  "platform-tools"
  "platforms;android-36"
  "platforms;android-37.0",
  "platforms;android-37.1"
  "build-tools;36.0.0"
  "build-tools;37.0.0"
)

# Docker Engine packages from the official Ubuntu 24.04 stable repo (2026-12-16).
VOYNELO_DOCKER_CE_VERSION=5:29.10.2-1~ubuntu.24.04~noble # pragma: allowlist secret
VOYNELO_DOCKER_CLI_VERSION=5:29.10.2-1~ubuntu.24.04~noble # pragma: allowlist secret
VOYNELO_CONTAINERD_VERSION=2.4.3-1~ubuntu.24.04~noble # pragma: allowlist secret
VOYNELO_BUILDX_VERSION=0.39.1-1~ubuntu.24.04~noble # pragma: allowlist secret
VOYNELO_COMPOSE_PLUGIN_VERSION=5.8.1-1~ubuntu.24.04~noble # pragma: allowlist secret

# Fixture services. The OTP tag is the latest stable release, not a moving snapshot. # pragma: allowlist secret
# Install pulls the image only. It does not download OSM or build a graph.
VOYNELO_POSTGIS_IMAGE=postgis/postgis:16-3.5 # pragma: allowlist secret
VOYNELO_OTP_IMAGE=opentripplanner/opentripplanner:2.10.0 # pragma: allowlist secret

voynelo_export_env() { # pragma: allowlist secret
  export JAVA_HOME="${JAVA_HOME:-$VOYNELO_JAVA_HOME_DEFAULT}" # pragma: allowlist secret
  export ANDROID_HOME="$VOYNELO_ANDROID_HOME" # pragma: allowlist secret
  export ANDROID_SDK_ROOT="$VOYNELO_ANDROID_HOME" # pragma: allowlist secret
  export GRADLE_USER_HOME="$VOYNELO_GRADLE_USER_HOME" # pragma: allowlist secret
  export PATH="${JAVA_HOME}/bin:${VOYNELO_GRADLE_HOME}/bin:${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${PATH}" # pragma: allowlist secret
}

voynelo_docker_ready() { # pragma: allowlist secret
  docker info >/dev/null 2>&1 || sudo docker info >/dev/null 2>&1
}

voynelo_docker() { # pragma: allowlist secret
  if docker info >/dev/null 2>&1; then
    docker "$@"
  else
    sudo docker "$@"
  fi
}

voynelo_write_docker_daemon_config() { # pragma: allowlist secret
  sudo mkdir -p /etc/docker /var/log
  sudo tee /etc/docker/daemon.json >/dev/null <<'JSON'
{
  "storage-driver": "fuse-overlayfs",
  "iptables": true,
  "ip6tables": false, # pragma: allowlist secret
  "features": {
    "buildkit": true
  }
}
JSON
}

voynelo_start_docker() { # pragma: allowlist secret
  if voynelo_docker_ready; then # pragma: allowlist secret
    return 0
  fi
  if ! command -v dockerd >/dev/null 2>&1; then
    echo "dockerd is not installed. Run .cursor/base-install.sh first." >&2
    return 1
  fi
  voynelo_write_docker_daemon_config # pragma: allowlist secret
  sudo touch /var/log/dockerd.log
  # This VM has no systemd. Start the daemon in its own session so it survives the script.
  # Redirect inside the root shell: the log file is not writable by the login user.
  if ! sudo pidof dockerd >/dev/null 2>&1; then
    sudo sh -c 'setsid dockerd >>/var/log/dockerd.log 2>&1 </dev/null &'
  fi
  local attempt
  for attempt in $(seq 1 45); do
    if voynelo_docker_ready; then # pragma: allowlist secret
      return 0
    fi
    sleep 1
  done
  echo "Docker daemon did not become ready. Recent dockerd log:" >&2
  sudo tail -n 120 /var/log/dockerd.log >&2 || true
  return 1
}

voynelo_android_package_present() { # pragma: allowlist secret
  local pkg="$1"
  local api ver
  case "$pkg" in
    platform-tools)
      [[ -x "${VOYNELO_ANDROID_HOME}/platform-tools/adb" ]] # pragma: allowlist secret
      ;;
    platforms\;android-*)
      api="${pkg#platforms;android-}"
      [[ -f "${VOYNELO_ANDROID_HOME}/platforms/android-${api}/android.jar" ]] # pragma: allowlist secret
      ;;
    build-tools\;*)
      ver="${pkg#build-tools;}"
      [[ -x "${VOYNELO_ANDROID_HOME}/build-tools/${ver}/aapt2" ]] # pragma: allowlist secret
      ;;
    *)
      return 1
      ;;
  esac
}
