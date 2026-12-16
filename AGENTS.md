# Voynelo engineering instructions <!-- pragma: allowlist secret -->

## Mission and hard requirements
Build an Ireland-only MVP with expansion-ready transport architecture. Support buses, coaches, trains, DART, trams and other modes when valid provider data supports them. Never claim unsupported feeds are live.
No user registration required. Native SwiftUI / Jetpack Compose UI; KMP shares logic, networking, state and persistence. Reference the previous mockups if they are added under docs/design, but build an original, polished, accessible design.

## Architectural decisions
- Kotlin/JVM 21 Spring Boot modular monolith, PostgreSQL/PostGIS, Flyway, versioned REST/OpenAPI. Keep API/domain/infrastructure boundaries clear. Prefer dependency inversion and small focused units.
- Use OTP2 through an adapter, GraphQL schema verified against pinned version. No custom routing algorithm. OTP private and not embedded in mobile. Route from walking origins to destinations via transit; return actual itineraries and meaningful no-route results.
- Mobile clean architecture: repository interfaces, services/data sources, use cases, viewmodels/state/intents, platform-native rendering. Koin, Ktor, Room KMP; verify Control compatibility. Do not share entire UI or store provider keys in app binaries.
- Registry drives sources, geography, time zone, languages, polling, static/realtime associations, attribution, freshness thresholds, capability flags and credentials references. No hardcoded Ireland-specific rules in reusable modules. Country-specific details live in config/adapters.
- Start with GTFS Schedule and Realtime only; reserve extension points for custom provider adapters, NeTEx, SIRI, GBFS. Do not build unused connectors.
- Use namespace-qualified external IDs and canonical identity mapping; match trip instances with service date/start time where needed, preserve stop sequences, agency timezone, GTFS times beyond 24:00, DST and calendar exceptions. Handle static feed rollover and duplicate sources.
- Distinguish SCHEDULED, LIVE_OPERATOR, PREDICTED, STALE, UNKNOWN, CANCELLED. Track source timestamp, receipt timestamp, data provenance and confidence. Never invent location or accuracy. Missing GPS means no vehicle marker, not fabricated tracking.
- Live ingestion must be bounded, deduplicated and retry/backoff-aware; obey provider terms/rate limits. Validate downloads, restrict trusted URLs, bound ZIP size, disable XXE, protect against SSRF, avoid credentials in logs.
- Demo fixtures are synthetic, versioned and labelled. The default development/CI path never hits live provider APIs. Provider integration tests are opt-in, read-only, quota-limited and report outcomes honestly. Do not commit bulk external data unless redistribution is verified; record licences/attribution. <!-- pragma: allowlist secret -->
- Start with official operator ETA/delay and schedule fallback; lightweight prediction may propagate observed delay with clearly marked uncertainty if there is valid evidence. Collect historical public vehicle observations with bounded retention. No ML until real validation data exists.
- Privacy-first: local favourites/history, optional location permission, no collection of precise user travel histories by default. Validate inputs and protect admin endpoints. No public admin, database or OTP ports.
- Security: don't transmit credentials, print secrets, add secrets to code/CI logs, bypass TLS, request unsafe permissions, or deploy/publish without explicit human approval. Use dev-only scoped secrets only; never use production signing or VPS credentials.

## Agent execution
1. Read docs/MASTER_PROMPT.md, docs/MVP_SPEC.md, docs/PHASE_PROMPTS.md and current docs/PROGRESS.md (create if absent).
2. Inspect actual repo, environment, dependencies and test tools. Pin compatible dependency versions; record rationale in ADRs. Keep Gradle Wrapper, lockfiles, scripts, Compose and CI in git.
3. Pick smallest incomplete milestone, write acceptance criteria, implement/test vertical slice, then update docs/PROGRESS.md with real commands, outcomes, known limitations and next work.
4. Before claiming completion run required tests, inspect failures, fix and re-run. If a capability is unavailable, state NOT RUN with exact reason; never fabricate passing results. Linux cannot compile/run iOS via Xcode; configure macOS CI then inspect actual output when accessible.
5. Keep PRs reviewable. Do not overwrite another agent's work, commit to main, merge, or deploy. Do not create expensive infrastructure or run unbounded live polling.
6. Preserve original user brief and master prompt. Do not silently relax acceptance criteria or replace core functionality with placeholders. Document trade-offs; prefer functioning end-to-end slices over excessive abstractions.
7. Stop when the scoped milestone is complete, test failures cannot be resolved within the run, or credentials/human confirmation are required. If running the master prompt, continue to the next unblocked milestone only within budget; checkpoint first.

## Verification contract
The first implementation creates stable commands: make bootstrap, make dev, make test, make verify, make smoke, make down. All work on a fresh checkout with deterministic fixtures (document OS prerequisites). Verify tests for backend + shared KMP + Android compilation; iOS verification via macOS CI. Report actual executed commands and outcomes. Add integration tests for data import, trip matching, route query, live fallback, stale/cancelled observations, malformed files, cache and end-to-end nearby departure journey. Protect main with PR review + required checks. <!-- pragma: allowlist secret -->
