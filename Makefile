.PHONY: bootstrap dev stack test verify smoke down help pack-aurora-gtfs validate-aurora-gtfs \
	ensure-aurora-gtfsrt-deps pack-aurora-gtfsrt validate-aurora-gtfsrt \
	build-otp-graph-aurora serve-otp-aurora smoke-otp coverage-report nta-dry-run nta-fetch-rt

ROOT := $(abspath $(dir $(lastword $(MAKEFILE_LIST))))
export JAVA_HOME ?= /usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME ?= /opt/android-sdk
export ANDROID_SDK_ROOT ?= $(ANDROID_HOME)
export GRADLE_USER_HOME ?= /opt/caches/gradle

help:
	@echo "Voynelo Phase 0-3 local targets:" # pragma: allowlist secret
	@echo "  make bootstrap  - toolchain checks + gradle wrapper warm + compose pull"
	@echo "  make dev        - start PostGIS (fixture mode); OTP not started" # pragma: allowlist secret
	@echo "  make stack      - start PostGIS + API via compose.yaml (http://127.0.0.1:8080)" # pragma: allowlist secret
	@echo "  make test       - backend + shared KMP + Android unit tests"
	@echo "  make verify     - test + Android assembleDebug + migration/API checks"
	@echo "  make smoke      - start deps, run backend, hit /v1/coverage"
	@echo "  make down       - stop Compose services"
	@echo "  make coverage-report - offline honesty summary from config/regions (no HTTP)"
	@echo "  make nta-dry-run - opt-in single NTA TripUpdates GET (needs NTA_API_KEY + NTA_DRY_RUN_CONFIRM=1)"
	@echo "  make nta-fetch-rt - opt-in one-shot TripUpdates download to data/live-cache/ (gitignored)"
	@echo "  make pack-aurora-gtfs     - deterministic synthetic GTFS zip" # pragma: allowlist secret
	@echo "  make validate-aurora-gtfs - referential integrity for aurora GTFS" # pragma: allowlist secret
	@echo "  make pack-aurora-gtfsrt   - deterministic synthetic GTFS-RT protobufs" # pragma: allowlist secret
	@echo "  make validate-aurora-gtfsrt - decode/check aurora GTFS-RT packs" # pragma: allowlist secret
	@echo "  make build-otp-graph-aurora - build OTP tiny graph (GTFS+synthetic OSM)"
	@echo "  make serve-otp-aurora       - serve tiny graph GraphQL on :8081"
	@echo "  make smoke-otp              - OTP health + GraphQL plan smoke"

pack-aurora-gtfs:
	bash "$(ROOT)/scripts/pack-aurora-gtfs.sh"

validate-aurora-gtfs:
	python3 "$(ROOT)/scripts/validate-aurora-gtfs.py"

ensure-aurora-gtfsrt-deps:
	python3 -c "from google.transit import gtfs_realtime_pb2" 2>/dev/null || \
		pip3 install --user -r "$(ROOT)/scripts/requirements-aurora-gtfsrt.txt"

pack-aurora-gtfsrt: ensure-aurora-gtfsrt-deps
	python3 "$(ROOT)/scripts/pack-aurora-gtfsrt.py"

validate-aurora-gtfsrt: ensure-aurora-gtfsrt-deps
	python3 "$(ROOT)/scripts/validate-aurora-gtfsrt.py"

build-otp-graph-aurora:
	bash "$(ROOT)/scripts/build-otp-graph-aurora.sh"

serve-otp-aurora:
	bash "$(ROOT)/scripts/serve-otp-aurora.sh"

smoke-otp:
	bash "$(ROOT)/scripts/smoke-otp.sh"

coverage-report:
	python3 "$(ROOT)/scripts/generate-coverage-report.py"

nta-dry-run:
	bash "$(ROOT)/scripts/nta-live-dry-run.sh"

nta-fetch-rt:
	bash "$(ROOT)/scripts/nta-live-fetch-sample.sh"

bootstrap:
	bash "$(ROOT)/scripts/bootstrap.sh"

dev:
	bash "$(ROOT)/.cursor/start.sh"

stack:
	cd "$(ROOT)" && docker compose up -d --build postgis api

test:
	cd "$(ROOT)/backend" && ./gradlew test --no-daemon
	cd "$(ROOT)/mobile" && ./gradlew :shared:testDebugUnitTest :androidApp:testDebugUnitTest --no-daemon

verify:
	bash "$(ROOT)/scripts/verify.sh"

smoke:
	bash "$(ROOT)/scripts/smoke.sh"

down:
	cd "$(ROOT)" && docker compose down
