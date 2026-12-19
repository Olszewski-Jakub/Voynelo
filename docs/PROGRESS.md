# Progress — Voynelo Ireland MVP <!-- pragma: allowlist secret -->

Updated: 19 December 2026 (Europe/Dublin) — map route colors

## Landed

- **Map route colors:** Android and iOS route, trip, and journey maps now stroke a published GTFS shape or planner leg with the published route color when that six-digit color parses. A missing or invalid color stays a neutral map stroke so the geometry remains visible without inventing a livery. Walk legs stay a non-route neutral. Live Saturday 2026-12-19 B1 route and cancelled trip publish `1F6FEB`, and T1 publishes `0E8A5F`. Saturday 09:00 College Green to Harbour returns a walk leg with no color and a cancelled B1 leg with `1F6FEB`. `PublishedMapStrokeTest` 1 PASS, including B1, T1, and a missing color that stays neutral. Android unit tests 75 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg route colors:** `POST /v1/journeys/plan` now copies the matched trip's published GTFS route color and text color onto the leg. Blank or invalid values stay null. Walk legs and unmatched trips leave both fields absent. Android and iOS Plan screens paint a route badge only when a published background color parses. A missing color leaves the short name unpainted. Live Saturday 2026-12-19 09:00 College Green to Harbour returns a walk leg with no colors and a cancelled B1 leg with `1F6FEB`/`FFFFFF`. Friday 2026-12-18 08:00 B1 is `LIVE_OPERATOR` with the same colors. Sunday 2026-12-20 09:00 stays walk-only with no colors. `JourneyLegObservationServiceTest` 4 PASS. `JourneyPlanIT` 3 PASS. Shared unit tests 90 PASS, including a decoded B1 leg with `1F6FEB`/`FFFFFF` and a walk leg with no colors. Android unit tests 74 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Published route colors:** Search routes, stop serving routes, stop boards, route timetables, nearby next departures, trip detail, and vehicle markers now return the published GTFS `route_color` and `route_text_color` when each value is six hex digits. Blank or invalid values stay null. Route detail already returned those colors and now normalizes them the same way. Android and iOS search, stop, departure, nearby, route, trip, favourite, and vehicle rows paint a badge only when a published background color parses. A missing color leaves the short name unpainted. iOS route detail no longer invents a teal fallback. Live Aurora search returns B1 `1F6FEB`/`FFFFFF` and T1 `0E8A5F`/`FFFFFF`. College Green serving routes, the Saturday board, the Saturday B1 timetable, the cancelled Saturday B1 trip, and the Saturday nearby Night Owl next departure carry the same B1 colors. Saturday bbox vehicles stay empty, so the vehicle color copy is covered by `VehicleScheduleEnrichmentTest`. `NearbyDeparturesEnricherTest` 5 PASS. `VehicleScheduleEnrichmentTest` 2 PASS. `TripDetailMergeServiceTest` PASS. `RouteDetailMergeServiceTest` PASS. `GtfsScheduleIT` 8 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 90 PASS. Android unit tests 74 PASS, including published hex parsing. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Stop observation times and departure timezone:** A trip stop or route-pattern stop updated by a fresh official trip update now carries that observation time and receipt time. Schedule-only stops, stale updates, and patterns that do not operate that day leave those times absent. Each stop-board and route-timetable departure row now includes the agency timezone used to interpret its clock. Android and iOS trip, route, and departure screens show the observation times when present, and departure rows show the timezone. Live Friday 2026-12-18 B1 trip `aurora:bus1:wd:out` College Green stays `08:00:00` with delay 180 and observation `2024-12-16T16:00:00Z` received `2024-12-16T16:00:30Z`. Saturday cancelled B1 keeps `09:00:00` and the same observation time, with no estimate. Overnight B1 stays `SCHEDULED` with no stop observation time. Friday weekday route pattern College Green is `LIVE_OPERATOR` with delay 180, estimate `2026-12-18T08:03:00Z`, and the same observation time. Saturday College Green board cancelled B1 and Night Owl both return `Europe/Dublin`; only the cancelled row carries an observation time. `GtfsServiceInstantTest` 5 PASS. `TripDetailMergeServiceTest` PASS. `RouteDetailMergeServiceTest` PASS. `DeparturesMergeServiceTest` 2 PASS. `GtfsScheduleIT` 8 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 90 PASS. Android unit tests 73 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route pattern trip updates:** `GET /v1/routes/{id}` now merges a fresh official trip update onto each operating pattern. Published clocks stay unchanged. A cancelled pattern marks its stops `CANCELLED` and leaves estimates absent. A delayed pattern keeps the published clock and adds the official delay plus estimated ISO times. A pattern that does not operate that day stays schedule-only. Stale trip updates mark the operating pattern `STALE` and leave estimates absent. Android and iOS route screens show pattern and stop freshness, provenance, cancellation, and estimated times when present. Live Saturday 2026-12-19 B1 pattern `aurora:bus1:sa:out` is `CANCELLED` with College Green still `09:00:00`. `stopOffset=1` keeps Trinity Gate `09:06:00` `CANCELLED`. Night Owl stays `SCHEDULED`. Non-operating DST and inbound patterns stay `SCHEDULED`. Friday 2026-12-18 weekday pattern is `LIVE_OPERATOR` with College Green delay 180 and estimate `2026-12-18T08:03:00Z`. `RouteDetailMergeServiceTest` PASS. `TripDetailMergeServiceTest` PASS. `GtfsScheduleIT` 8 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 90 PASS. Android unit tests 73 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Trip and pattern-stop timezone:** `GET /v1/trips/{id}` and `GET /v1/routes/{id}` now return the agency timezone used to interpret each published stop clock. A blank timezone stays null. Realtime merge keeps that timezone on delayed and cancelled trip stops. Android and iOS trip and route screens show the timezone on each stop row when present. iOS stop, route, and trip date fields now accept `YYYY-MM-DD` without depending on the device timezone. Live Saturday 2026-12-19 overnight trip `aurora:bus1:owl:out` returns College Green `23:45:00` and Harbour `25:15:00`, both `Europe/Dublin`. Saturday B1 trip stops stay `Europe/Dublin` after the cancellation update. B1 pattern College Green and `stopOffset=1` Trinity Gate both return `Europe/Dublin`. `GtfsServiceInstantTest` 4 PASS. `GtfsScheduleIT` 8 PASS. `TripDetailMergeServiceTest` PASS. Shared unit tests 90 PASS, including decoded trip and route stops with `Europe/Dublin`. Android unit tests 73 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner clock timezone:** Android and iOS Plan screens now format itinerary and leg clocks with the published leg timezone when every published leg on that itinerary agrees. A missing published timezone falls back to the Ireland region timezone `Europe/Dublin`, matching the planner date and clock inputs. The clock window label includes that timezone. Live Saturday 2026-12-19 09:00 College Green to Harbour returns a walk itinerary with no published timezone and a B1 itinerary whose published timezone is `Europe/Dublin`. Shared unit tests 90 PASS, including a decoded B1 itinerary whose shared clock timezone is `Europe/Dublin`. Android unit tests 73 PASS, including a New York clock that formats `09:00Z` as `04:00`. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Search cache timezone:** Cached search timestamps on Android and iOS, including planner stop pickers, now use the shared published timezone from the search hits. Mixed timezones stay absent, so the timestamp does not invent one zone. Live search for `a` returns College Green, Harbour Terminal, Museum, Temple Quay, Trinity Gate, B1, and T1, all `Europe/Dublin`. Shared unit tests 90 PASS, including one Dublin search page, a mixed London/Dublin page that stays absent, and an empty page. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Favourite board timezone:** Android and iOS favourite stop, route, and destination captions now show the published board timezone when present. A missing or blank timezone stays absent. Live College Green and B1 boards both return `Europe/Dublin`. Shared unit tests 89 PASS, including a remaining College Green board and an empty Sunday board that keep `Europe/Dublin`, plus a blank timezone that stays absent. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Stop serving-route timezone:** `GET /v1/stops/{id}` now returns the published agency timezone on each serving route. Android and iOS stop detail route rows show that timezone when present. A missing or blank timezone stays absent. Live College Green serving routes B1 and T1 both return `Europe/Dublin`. `routeOffset=1` returns T1 with `Europe/Dublin`. `GtfsScheduleIT` 8 PASS. Shared unit tests 89 PASS, including a decoded College Green serving route with `Europe/Dublin`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Search timezone:** `GET /v1/search` now returns the published agency timezone on each stop and route hit. Android and iOS search rows and planner stop pickers show that timezone when present. A missing or blank timezone stays absent. Live search for College Green returns `CG1` and `Europe/Dublin`. Harbour Terminal returns `Europe/Dublin` with no platform. B1 and T1 both return `Europe/Dublin`. `GtfsScheduleIT` 8 PASS. Shared unit tests 89 PASS, including a decoded College Green stop and B1 route with `Europe/Dublin`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner non-operating legs:** Android and iOS Plan screens now show the existing trip-not-operating note when a matched leg reports that the trip does not operate on the service date. An operating or missing flag stays unmarked. Walk legs stay unmarked. Live Saturday 2026-12-19 09:00 and Friday 2026-12-18 08:00 College Green to Harbour B1 both operate, so the note stays hidden. Sunday 2026-12-20 09:00 stays walk-only. Shared unit tests 89 PASS, including a decoded B1 leg that operates and a walk leg with no operating flag. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg timezone:** `POST /v1/journeys/plan` now copies the matched trip's published agency timezone onto the leg. A blank timezone stays null. Walk legs and unmatched trips leave the timezone absent. Android and iOS Plan screens show the timezone when the API returns one. Live Saturday 2026-12-19 09:00 College Green to Harbour B1 is `CANCELLED` with boarding `CG1` and timezone `Europe/Dublin`. Friday 2026-12-18 08:00 B1 is `LIVE_OPERATOR` with the same timezone. Walk legs stay without a timezone. Sunday 2026-12-20 09:00 stays walk-only. `JourneyLegObservationServiceTest` 4 PASS. `JourneyItineraryEstimateTest` 5 PASS. `JourneyPlanIT` 3 PASS. Shared unit tests 89 PASS, including a decoded B1 leg with `Europe/Dublin` and a walk leg with no timezone. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Vehicle timezone:** Android and iOS vehicle rows now show the published agency timezone when the vehicle position returns one. A missing or blank timezone stays absent. An unmatched vehicle keeps GPS and leaves the timezone absent. Live Saturday 2026-12-19 bbox stays empty: the weekday trip does not operate and one vehicle has no GPS. Friday trip `aurora:bus1:wd:out` publishes B1, `BUS`, `Harbour via Trinity`, and `Europe/Dublin`, which is the timezone copied onto a matched marker. Shared unit tests 89 PASS, including a decoded vehicle with `Europe/Dublin`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Nearby timezone:** Android and iOS nearby list rows and selected-stop cards now show the published agency timezone when the nearby stop or next departure returns one. A missing or blank timezone stays absent. Live Saturday afternoon Aurora College Green is `Europe/Dublin`, and the next Night Owl `23:45:00` `SCHEDULED` departure carries the same timezone. Shared unit tests 89 PASS, including a decoded nearby stop labelled `Europe/Dublin` and a missing timezone staying absent. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route detail timezone:** Android and iOS route screens now show the published agency timezone when the route detail returns one. A missing or blank timezone stays absent. Live Saturday 2026-12-19 B1 route detail is `Europe/Dublin` with service date `2026-12-19`. `GtfsScheduleIT` 8 PASS. Shared unit tests 89 PASS, including a decoded B1 route with `Europe/Dublin`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Trip stop provenance:** Android and iOS trip screens now show the published data-origin token on each stop row when the API returns one. A missing token stays absent. Trip-level provenance stays on the trip header. Live Saturday overnight College Green stop is `SCHEDULED` with `gtfs-schedule`. Saturday cancelled B1 College Green stop is `CANCELLED` with `gtfs-rt-trip-update`. Friday delayed B1 College Green stop is `LIVE_OPERATOR` with `gtfs-rt-trip-update`. Shared unit tests 89 PASS, including a decoded overnight stop labelled `Source gtfs-schedule`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Nearby next-departure platform:** `GET /v1/stops/nearby` now copies the published platform from the remaining departure onto `nextDeparture`. A missing platform stays null. Android and iOS nearby rows prefer that boarded-stop platform when present, and still show the stop platform when no next departure exists. Live Saturday afternoon College Green next departure is Night Owl `23:45:00` `SCHEDULED` with platform `CG1`. Harbour next departure is overnight `25:15:00` with no platform. `NearbyDeparturesEnricherTest` 5 PASS. `GtfsScheduleIT` 8 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route pattern stop times:** `GET /v1/routes/{id}` now returns the published GTFS arrival and departure clocks on each pattern stop, plus planned UTC instants from the agency timezone and service date. GTFS times beyond 24:00 stay on the service date and roll the planned instant to the next local day. A missing clock stays null. These rows stay schedule-only and do not invent estimates. Android and iOS route screens show the published departure or arrival clock and the planned ISO time when present. Live Saturday 2026-12-19 B1 pattern `aurora:bus1:sa:out` is College Green `09:00:00` / `2026-12-19T09:00:00Z` with `CG1`, Trinity Gate `09:06:00`, and Harbour `09:14:00`. `stopOffset=1` starts at Trinity Gate `09:06:00`. Night Owl Trinity is `24:05:00` / `2026-12-20T00:05:00Z` and Harbour is `25:15:00` / `2026-12-20T01:15:00Z`. `GtfsScheduleIT` 8 PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Disruption provenance:** `GET /v1/disruptions` and `GET /v1/alerts/{providerId}/{feedId}` now return provenance `gtfs-rt-service-alert` on each alert. Android and iOS alert rows and matched planner disruptions show `Source gtfs-rt-service-alert` when the token is present. Live Saturday harbour alert is `LIVE_OPERATOR`, effect `STOP_MOVED`, provenance `gtfs-rt-service-alert`, source `2024-12-16T16:00:00Z`, received `2024-12-16T16:00:30Z`. `AlertActivePeriodTest` 2 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Vehicle schedule fields:** `GET /v1/vehicles` copies published route short name, mode, trip headsign, and agency timezone only when the schedule match exists. An unmatched trip leaves those fields absent. Every returned marker carries provenance `gtfs-rt-vehicle-position`. Android and iOS vehicle rows show the published route, mode, headsign, and source when present. Unit test copies B1, `BUS`, `Harbour via Trinity`, and `Europe/Dublin` from the matched weekday trip. An unmatched trip keeps GPS and leaves schedule fields null. Live Saturday 2026-12-19 bbox stays empty: the weekday trip does not operate and one vehicle has no GPS. Friday trip `aurora:bus1:wd:out` publishes B1, `BUS`, `Harbour via Trinity`, and `Europe/Dublin`. `VehicleScheduleEnrichmentTest` 2 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. Compose API rebuilt and health 200. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner and trip-stop freshness:** Android and iOS Plan screens now show the published freshness badge on a transit leg when the API returns one. Walk legs stay without a badge. Trip stop rows show the stop's published freshness. Live Friday 2026-12-18 08:00 College Green to Harbour B1 is `LIVE_OPERATOR`. Saturday 2026-12-19 09:00 B1 is `CANCELLED`. Friday College Green trip stop is `LIVE_OPERATOR`; Saturday cancelled trip stop is `CANCELLED`. Android unit tests PASS. `assembleDebug` PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Favourite stop headsign:** Favourite stop and destination captions now append the published headsign when the remaining departure has one. A blank headsign stays absent. Live Saturday afternoon College Green remaining B1 `23:45:00` is `Harbour Night Owl (>24:00)`. Harbour remaining overnight `25:15:00` carries the same headsign. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg headsign and provenance:** `POST /v1/journeys/plan` copies the matched trip's published headsign and data-origin token onto the leg. A blank headsign stays null. Walk legs and unmatched trips leave both fields absent. Android and iOS Plan screens show the headsign and `Source …` when those values are present. Live Friday 2026-12-18 08:00 College Green to Harbour B1 is `LIVE_OPERATOR` with headsign `Harbour via Trinity` and provenance `gtfs-rt-trip-update`. Saturday 2026-12-19 09:00 cancelled B1 carries the same headsign and provenance. Walk legs stay without either field. `JourneyLegObservationServiceTest` 4 PASS. `JourneyItineraryEstimateTest` PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Departure provenance:** Nearby, stop boards, route timetables, favourite captions, and trip detail now show the published data-origin token when the API returns one. A missing token stays absent. The token stays as published: Saturday College Green Night Owl `23:45:00` is `gtfs-schedule`, and Friday 2026-12-18 delayed B1 `08:03:00` is `gtfs-rt-trip-update`. The same Friday trip detail is `LIVE_OPERATOR` with `gtfs-rt-trip-update`. Shared unit tests 89 PASS, including a blank provenance staying absent and `gtfs-schedule` labelled `Source gtfs-schedule`. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 677/677. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Favourite departure platforms:** Favourite stop, route, and destination captions now show the published platform from the remaining departure when the board has one. A missing platform stays absent. An empty remaining stop board still shows the published stop platform. Live Saturday afternoon College Green remaining Night Owl `23:45:00` is `CG1`. Harbour remaining overnight `25:15:00` has no platform. Saturday B1 Night Owl `23:45:00` starts at Aurora College Green with `CG1`. Shared `FavouriteStopBoardTest` 3 PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 676/676. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg platforms:** `POST /v1/journeys/plan` now copies the published GTFS `platform_code` from the matched boarding and alighting stop times onto each leg. A missing or blank platform stays null. Walk legs and unmatched trips leave both platforms absent. Android and iOS Plan screens show `Board platform CG1` and `Alight platform …` only when that code is published. Live Saturday 2026-12-19 09:00 College Green to Harbour returns a walk itinerary with no platforms and a cancelled B1 leg with boarding `CG1` and Harbour alighting null. Friday 2026-12-18 08:00 B1 is `LIVE_OPERATOR` with the same boarding platform. `JourneyLegObservationServiceTest` 4 PASS. `JourneyItineraryEstimateTest` PASS. Shared unit tests 89 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 676/676. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Nearby and departure cache on unreadable payloads:** Nearby and stop departure fetches now fall back to the last successful cache when the response cannot be decoded. A missing or expired cache still fails. The cached page keeps its original fetch timestamp. Search, route, trip, and stop detail already used the same fallback. Shared unit tests 89 PASS, including an unreadable nearby payload returning Aurora College Green from cache and an unreadable College Green board returning the cached Harbour fixture. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 674/674. Live Aurora nearby still returns College Green `CG1` with Night Owl `23:45:00`, and the current College Green board returns Night Owl `23:45:00` `SCHEDULED` with `CG1`. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset. <!-- pragma: allowlist secret -->
- **Search platform codes:** `GET /v1/search` now returns the published GTFS `platform_code` on each stop hit when the snapshot has one. A blank or missing platform stays null. Android and iOS search and planner stop pickers show `Platform CG1` only when that code is published. Live Aurora search `q=College&limit=1` returns Aurora College Green with `CG1`. `q=Harbour&limit=1` returns Aurora Harbour Terminal with no platform. `GtfsScheduleIT` PASS. Shared unit tests 87 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 674/674. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Published platform codes:** Stop boards, route timetables, trip stop sequences, and route pattern stops now return the published GTFS `platform_code` when the snapshot has one. A blank or missing platform stays null. Android and iOS stop boards, route timetables, trip stop lists, and route pattern stop lists show `Platform CG1` only when that code is published. Nearby and stop detail already returned College Green `CG1`. Live Saturday 2026-12-19 College Green board is `CG1` on the board and both rows. Harbour board platform stays null. Saturday B1 timetable first stops are College Green `CG1`. Saturday B1 pattern starts at College Green `CG1`, then Trinity Gate and Harbour with no platform. Overnight trip `aurora:bus1:owl:out` starts at College Green `CG1` and ends at Harbour with no platform. `GtfsScheduleIT` and `GtfsRtDeparturesIT` PASS. Shared unit tests 87 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 674/674. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Search cache timestamps:** Search and planner stop search now fall back to the last successful fetch when the network fails. Each cached page is keyed by query, limit, stop offset, and route offset, so a later page cannot reuse an earlier page. Android and iOS search and planner screens show a cache or stale banner and the fetch timestamp when the result came from cache. A missing fetch time stays unavailable. A failed search with no usable cache still fails. Live Aurora search `q=B1` returns route B1, and `q=College&limit=1` returns Aurora College Green. Shared unit tests 87 PASS. Android unit tests 72 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 674/674. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Trip and stop cache timestamps:** Trip detail and stop detail now fall back to the last successful fetch when the network fails. Each cached page is keyed by id, service date where the trip has one, and page offset, so a later stop-time, shape, or serving-route page cannot reuse an earlier page. Android and iOS trip and stop screens show a cache or stale banner and the fetch timestamp when the detail came from cache. A missing fetch time stays unavailable. Live Aurora overnight trip on 2026-12-19 is `SCHEDULED` with 4 stops, and College Green lists B1 and T1. Shared unit tests 86 PASS. Android unit tests 71 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 671/671. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route cache timestamps:** Route detail and route timetables now fall back to the last successful fetch when the network fails. Each cached page is keyed by route, service date, and page offsets, so a later page cannot reuse an earlier page. Android and iOS route screens show a cache or stale banner and the fetch timestamp when the route or timetable came from cache. A missing fetch time stays unavailable and is never invented. A failed fetch with no usable cache still says the timetable could not be loaded. Live Aurora B1 on 2026-12-19 returns 4 patterns and timetable rows cancelled `09:00:00` and Night Owl `23:45:00`. Shared unit tests 84 PASS. Android unit tests 70 PASS. `assembleDebug` PASS. Shared iOS simulator compile PASS. Catalogs 665/665. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Favourite route and destination departures:** Favourite route rows load the published route timetable, keep only remaining departures for the current agency date, and show the next headsign, time, and freshness. A cached timetable shows its fetch timestamp. A failed fetch says the departure is unavailable and does not invent one. A favourite destination with a stop id shows the same remaining-departure caption as a favourite stop. Route timetables now fall back to the last successful fetch when the network fails. Saturday 2026-12-19 15:53 Europe/Dublin B1 timetable is cancelled `09:00:00` and Night Owl `23:45:00`; the remaining row is the Night Owl. Shared unit tests 83 PASS. Android unit tests 69 PASS. `assembleDebug` PASS. Catalogs 662/662. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route pattern stop paging:** `GET /v1/routes/{id}` accepts `stopOffset` from 0 to 10000 and returns at most 400 stop calls on each pattern. `stopsTruncated` stays true when later stops remain. Android and iOS route screens can load the next page for that pattern and keep the stops and shape already shown. Live Aurora B1 on 2026-12-19 starts the Saturday pattern at College Green, Trinity Gate, and Harbour Terminal. `stopOffset=1` starts at Trinity Gate, sequence 2. `stopOffset=10001` returns 400. `GtfsScheduleIT` 8 PASS. Shared unit tests 81 PASS. Android unit tests 68 PASS. `assembleDebug` PASS. Catalogs 662/662. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route pattern and shape paging:** `GET /v1/routes/{id}` accepts `directionOffset` and `shapeOffset`, each from 0 to 10000. Directions stay capped at 12 and shape points at 4000. `GET /v1/trips/{id}` accepts the same `shapeOffset`. Android and iOS route and trip screens can load the next page. Live Aurora B1 on 2026-12-19 returns Saturday, DST, Night Owl, and inbound patterns. `directionOffset=1` starts at the DST pattern. `shapeOffset=1` starts at shape sequence 2. The overnight trip shape has 9 points, and `shapeOffset=1` starts at sequence 2. Offsets of 10001 return 400. `GtfsScheduleIT` 8 PASS. Shared unit tests 81 PASS. Android unit tests 68 PASS. `assembleDebug` PASS. Catalogs 661/661. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **iOS favourite departure caption:** macOS CI failed on `880b68b` because `FavouritesScreen` called `flatMap` on the `String` returned by `trimmingCharacters`, so Swift treated each character as the element. The caption now trims the optional route name first, then drops a blank name. iOS `xcodebuild` is NOT RUN on this Linux agent; the fix is for the macOS CI compile. <!-- pragma: allowlist secret -->
- **Trip stop paging:** `GET /v1/trips/{id}` accepts `stopOffset` from 0 to 10000 and still returns at most 400 stop times. `stopTimesTruncated` stays true when later stops remain. Android and iOS trip screens can load the next page. Live Aurora overnight trip on 2026-12-19 returns College Green `23:45:00`, Temple Quay `23:52:00`, Trinity Gate `24:05:00`, and Harbour `25:15:00`. `stopOffset=1` starts at Temple Quay `23:52:00`. `stopOffset=10001` returns 400. `GtfsScheduleIT` 8 PASS. `TripDetailMergeServiceTest` PASS. Shared unit tests 80 PASS. Android unit tests 68 PASS. `assembleDebug` PASS. Catalogs 659/659. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner ISO times:** Android and iOS Plan screens now show the planned and estimated ISO times already returned by `POST /v1/journeys/plan`. A missing estimate stays absent. A cancelled itinerary keeps the planned ISO window and does not show an estimated arrival. Friday 2026-12-18 08:00 College Green to Harbour B1 plans `2026-12-18T08:00:00Z` to `2026-12-18T08:14:00Z` and estimates `2026-12-18T08:03:00Z` to `2026-12-18T08:17:00Z`. The walk itinerary has no estimate. Saturday 2026-12-19 09:00 cancelled B1 plans `2026-12-19T09:00:00Z` to `2026-12-19T09:14:00Z` with no estimate. Shared unit tests 79 PASS. Android unit tests 67 PASS. `assembleDebug` PASS. Catalogs 658/658. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Stop route paging:** `GET /v1/stops/{id}` accepts `routeOffset` from 0 to 10000 and still returns at most 40 serving routes. `routesTruncated` stays true when later routes remain. Android and iOS stop screens can load the next page. Live Aurora College Green returns B1 and T1. `routeOffset=1` returns only T1. `routeOffset=10001` returns 400. `GtfsScheduleIT` 8 PASS. Shared unit tests 79 PASS. Android unit tests 67 PASS. `assembleDebug` PASS. Catalogs 655/655. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Favourite stop departure timestamps:** Android and iOS favourite stop rows now load the current remaining departure board and show the next remaining departure. When that board comes from the offline cache, the row shows the fetch timestamp. A failed fetch says the board is unavailable and does not invent a departure. Saturday afternoon College Green current board remains Night Owl `23:45:00` `SCHEDULED`, planned `2026-12-19T23:45:00Z`, with no estimate. Shared `FavouriteStopBoardTest` 2 PASS. Android `FavouritesViewModelTest` 2 PASS. Shared unit tests 78 PASS. Android unit tests 67 PASS. `assembleDebug` PASS. Catalogs 654/654. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Nearby and route timetable instants:** Android and iOS nearby screens and route timetables now show the planned and estimated ISO departure instants already returned by the API. A missing estimate stays absent. Saturday afternoon College Green nearby Night Owl plans at `2026-12-19T23:45:00Z` with no estimate. Friday 2026-12-18 B1 timetable shows planned `2026-12-18T08:00:00Z` and estimated `2026-12-18T08:03:00Z`. Shared unit tests 76 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. Catalogs 652/652. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg observation times:** `POST /v1/journeys/plan` copies the matched trip's `sourceTimestamp` and `receivedAt` onto the leg from the same trip-detail merge. Walk legs and unmatched trips leave those times absent. Android and iOS Plan screens show the source and receipt time on a matched leg when it is present. Friday 2026-12-18 08:00 College Green to Harbour B1 is `LIVE_OPERATOR` with delay 180, source `2024-12-16T16:00:00Z`, and received `2024-12-16T16:00:30Z`. Saturday 2026-12-19 09:00 cancelled B1 carries the same observation times. The walk legs stay without observation times. `JourneyLegObservationServiceTest` 4 PASS. Shared unit tests 76 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. Catalogs 652/652. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **iOS route timetable paging:** macOS CI failed on `2f42faf` because `VoyneloApiClient.routeDepartures` rebuilt `RouteDeparturesResponse` without the `sourceTimestamp` and `receivedAt` fields added in that commit. The paged merge now keeps those times from the first page. iOS `xcodebuild` is NOT RUN on this Linux agent; the fix is for the macOS CI compile. <!-- pragma: allowlist secret -->
- **Nearby, board, and trip observation times:** `GET /v1/stops/nearby` copies the merged departure `sourceTimestamp` and `receivedAt` onto the next departure. A schedule-only next departure leaves those times null. Shared and iOS clients now decode the board-level observation times already returned by `GET /v1/stops/.../departures`. Android and iOS nearby, departure-board, and trip-detail screens show the source and receipt time when it is present. Friday 2026-12-18 08:01 College Green nearby delayed B1 carries source `2024-12-16T16:00:00Z` and received `2024-12-16T16:00:30Z`. Saturday afternoon College Green nearby Night Owl stays schedule-only with those times null. The Saturday College Green board and cancelled Saturday B1 trip both show the feed times. `NearbyDeparturesEnricherTest` 5 PASS. `GtfsRtDeparturesIT` 8 PASS. `GtfsScheduleIT` 8 PASS. Shared unit tests 76 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. Catalogs 652/652. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Alert and route timetable observation times:** `GET /v1/disruptions` and `GET /v1/alerts/...` now put the feed header timestamp and receipt time on each alert. A missing header stays null. GTFS-RT alerts have no separate entity timestamp, so the feed header is the observation time. Android and iOS alert rows and planner disruption rows show that source and receipt time when it is present. Route screens now show timetable freshness, a stale or all-cancelled banner, and the source and receipt timestamps already returned by `GET /v1/routes/{id}/departures`. Live Aurora harbour alert source is `2024-12-16T16:00:00Z` and received `2024-12-16T16:00:30Z`. Saturday B1 timetable freshness stays `SCHEDULED`, with source `2024-12-16T16:00:00Z`, cancelled `09:00:00`, and Night Owl `23:45:00`. `AlertActivePeriodTest` 2 PASS. `GtfsRtDeparturesIT` 8 PASS. Shared unit tests 76 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. Catalogs 652/652. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route timetable:** `GET /v1/routes/{id}/departures` lists the first published departure of each trip on that route that operates on the service date. The date defaults to the agency local day and the list keeps the full day. Official trip updates are merged at the first stop. Android and iOS route screens show that timetable and open trip detail on the row service date. Mobile requests page at 200 until a short page or 2000 rows. Saturday 2026-12-19 B1 returns cancelled `09:00:00` from Aurora College Green and Night Owl `23:45:00`. Sunday 2026-12-20 returns no trips. `limit=1&offset=1` returns the Night Owl. `offset=10001` returns 400. Shared unit tests 76 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. `GtfsRtDeparturesIT` 8 PASS. `GtfsScheduleIT` 8 PASS. Catalogs 652/652. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Search paging:** `GET /v1/search` accepts `stopOffset` and `routeOffset`, each capped at 10000. Android and iOS search and planner screens can load the next page when a list is truncated. Live Aurora search `q=a&limit=1` returns College Green and B1. The next page returns Harbour Terminal and T1, and routes are no longer truncated. `stopOffset=10001` returns 400. Shared unit tests 75 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. `GtfsScheduleIT` 8 PASS. Catalogs 648/648. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Search truncation honesty:** `GET /v1/search` returns `stopsTruncated` and `routesTruncated` when more published matches exist past the requested limit. Android and iOS search now request 100 matches, and the search and planner screens say when the list is incomplete. Live Aurora search `q=a&limit=1` returns College Green and B1 with both flags set. `q=Harbour` and `q=a&limit=100` stay untruncated. Shared unit tests 74 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. `GtfsScheduleIT` 8 PASS. Catalogs 647/647. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Explicit timetable paging:** `GET /v1/stops/.../departures` accepts `offset` when `serviceDate` or `afterSeconds` is set. A current board with `offset` and no date stays 400. Saturday College Green `limit=1&offset=1` returns Night Owl `23:45:00` after cancelled `09:00:00`. Android and iOS departure requests now use limit 200, and an explicit service date reads later pages until a short page or 2000 rows. Shared `ScheduleRepositoryTest` joins a full 200-row page with the next row. Shared unit tests 73 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. `GtfsScheduleIT` 8 PASS. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Current board page scan:** The default current departure board and nearby next departure now read later schedule pages when earlier rows are already past. One schedule page stays capped at 200 rows, and the current-board scan stops at 2000 rows. A unit test with 200 past Saturday rows still returns Night Owl `23:45:00` from the next page. `GtfsScheduleIT` reads the second Saturday College Green row with offset 1. Saturday afternoon live boards stay Night Owl `23:45:00` at College Green and overnight `25:15:00` at Harbour. `DeparturesMergeServiceTest` 2 PASS. `GtfsScheduleIT` 8 PASS. `GtfsRtDeparturesIT` 7 PASS. Live NTA polling stays off.
- **Nearby delayed next departure:** `GET /v1/stops/nearby` now takes the next row from the same current remaining board as departures. A delayed trip stays the next departure until its predicted time. Friday 2026-12-18 08:01 College Green previously skipped delayed B1 `08:03:00` and returned the 08:10 tram, because nearby filtered the published 08:00 schedule time. The integration test now keeps delayed B1 at 08:01 and drops it at 08:04. Saturday afternoon nearby still returns Night Owl `23:45:00` at College Green and overnight `25:15:00` at Harbour. `NearbyDeparturesEnricherTest` 5 PASS. `GtfsRtDeparturesIT` 7 PASS. Live NTA polling stays off.
- **Current API remaining board:** `GET /v1/stops/.../departures` with no `serviceDate` and no `afterSeconds` now hides departures whose predicted or scheduled GTFS time is already past. A delayed row stays until that predicted time. Previous-day overnight rows still remain after midnight. An explicit `serviceDate` stays a full-day timetable. Saturday 2026-12-19 afternoon College Green current board returns only Night Owl `23:45:00`. The Saturday timetable still lists cancelled `09:00:00`. Harbour current board keeps overnight `25:15:00`. `GtfsRtDeparturesIT` also keeps Friday delayed B1 at `08:01:00Z` (`08:03:00`, scheduled `08:00:00`) and drops it at `08:04:00Z`. Live NTA polling stays off.
- **Arrive-by delay miss:** `POST /v1/journeys/plan` keeps a scheduled OTP itinerary when arrive-by is requested. If the final leg has an official estimated arrival after that instant, the itinerary sets `estimatedMissesArriveBy`. An estimate at or before the requested time stays unmarked. A depart-at plan stays unmarked even when delayed. Friday 2026-12-18 College Green to Harbour arrive-by `08:16:00Z` still returns B1 with scheduled end `08:14:00Z` and estimated arrival `08:17:00Z`, marked as missing the requested arrival. Arrive-by `08:20:00Z` keeps the same estimate and leaves the miss flag absent. Android and iOS Plan screens show the miss under the estimated arrival. `JourneyItineraryEstimateTest` 5 PASS. Shared unit tests 72 PASS. Android unit tests 65 PASS. `assembleDebug` PASS. Catalogs 645/645. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Trip detail service date:** Android and iOS trip screens can request another `serviceDate`. Opening a trip from a board, route, or planner keeps that date in the form. A blank date uses the agency local date. Friday 2026-12-18 weekday B1 is `LIVE_OPERATOR` with delay 180. Saturday 2026-12-19 and Sunday 2026-12-20 mark the weekday trip as not operating and leave it schedule-only. Saturday B1 stays `CANCELLED`. An invalid date stays on the form and is not sent. `TripDetailViewModelTest` 2 PASS. Shared `ScheduleRepositoryTest` asserts the request carries `2026-12-18`. Android unit tests 65 PASS. Shared unit tests 72 PASS. `assembleDebug` PASS. Catalogs 644/644. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner itinerary estimated arrival:** `POST /v1/journeys/plan` keeps OTP scheduled `endTime` and `durationSeconds`. When the final leg has an official estimated end time, the itinerary also returns `estimatedEndTime` and `estimatedDurationSeconds` measured from the itinerary start. A Friday 2026-12-18 08:00 College Green to Harbour B1 itinerary still ends `2026-12-18T08:14:00Z` in 840 s, and now also estimates arrival `2026-12-18T08:17:00Z` in 1020 s. A Saturday cancelled B1 itinerary and a walk-only itinerary keep those estimates null. A final walk does not inherit an earlier transit delay. Android and iOS Plan screens show the estimated arrival under the scheduled window, and hide it when any leg is cancelled. `JourneyItineraryEstimateTest` 3 PASS. Shared unit tests 71 PASS. Android unit tests 63 PASS. `assembleDebug` PASS. Catalogs 640/640. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Planner leg cancellation and delay:** `POST /v1/journeys/plan` now attaches the matched trip's service date, freshness, official delay, and estimated start and end times. The merge is the same one used by trip detail. A Saturday 2026-12-19 09:00 College Green to Harbour B1 leg is `CANCELLED` with no estimated times. A Friday 2026-12-18 08:00 B1 leg is `LIVE_OPERATOR` with delay 180 and estimates `2026-12-18T08:03:00Z` to `2026-12-18T08:17:00Z`. Walk legs stay without trip observation. An overnight leg that starts after midnight uses the previous service date when the trip does not operate on the local date of the start instant. Android and iOS Plan screens say when an itinerary includes a cancelled trip and show the delayed estimate. Opening the trip uses the leg service date. `JourneyLegObservationServiceTest` 4 PASS. Shared unit tests 70 PASS. Android unit tests 63 PASS. `assembleDebug` PASS. Catalogs 639/639. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Route detail service date:** Android and iOS route screens can request another `serviceDate`. A blank date keeps the agency local date. Shared `routeDetail` now sends that query. Friday 2026-12-18 B1 uses `aurora:bus1:wd:out` and the inbound weekday pattern operates. Sunday 2026-12-20 keeps the published patterns and marks each one as not operating. An invalid date stays on the form and is not sent. `RouteDetailViewModelTest` 2 PASS. Shared `ScheduleRepositoryTest` asserts the request carries `2026-12-18`. Android unit tests 63 PASS. Shared unit tests 70 PASS. `assembleDebug` PASS. Catalogs 636/636. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Chosen service date on boards and planner trips:** Android and iOS departure boards can request another `serviceDate`. A blank date keeps the current remaining board, including previous-day overnight rows. A chosen date loads that day's timetable, and the remaining-departure filter keeps the full list because the board date is not the current agency date. An invalid date stays on the form and is not sent. Live Trinity boards: Friday 2026-12-18 has `08:09:00` `LIVE_OPERATOR` and Night Owl `24:05:00`; Saturday 2026-12-19 has cancelled `09:06:00` and Night Owl; Sunday 2026-12-20 is empty. Android and iOS planner trip buttons now open trip detail on the itinerary start date in Europe/Dublin, so a Sunday plan no longer opens today's trip. Android `DeparturesViewModelTest` 7 and `JourneyPlanClockTest` 9 PASS. Android unit tests 61 PASS. Shared unit tests 69 PASS. `assembleDebug` PASS. Catalogs 632/632. iOS `xcodebuild` and Android emulator UI NOT RUN on this Linux agent. `NTA_API_KEY` remains unset.
- **Android planner date:** Depart-at and arrive-by planning on Android now take a Europe/Dublin date as well as `HH:mm`. The previous form always used today's date, while iOS already offered a date picker. A chosen Sunday 2026-12-20 09:00 request is sent as `2026-12-20T09:00:00Z`. The live Aurora plan for that instant returns the walk itinerary only. An invalid date stays on the form and is not sent.
- **iOS overnight board filter syntax:** `remainingDeparturesBoard` now uses a complete Swift closure, `{ previous -> String in`. macOS CI failed on `ApiModels.swift` with `expected expression` because the overnight filter wrote `{ previous ->` without `in`.
- **User-facing error details:** Android and iOS error wrappers now replace raw network and parse details with catalog copy. A published API `message` such as `Stop '…' not found` or `lat must be between -90 and 90` stays visible. Framework text such as `No static resource …`, conversion failures, and JSON bodies without a message become the catalog server sentence. iOS schedule, realtime, journey, and coverage callbacks use the same stable tokens.
- **Shared nearby radius:** Android and iOS nearby searches now use the same 2000 m radius. Shared `NearbyQuery` defaults to that distance. iOS previously searched 800 m, so a pin about 1.1 km west of Aurora College Green returned no stops on iOS while Android returned five published stops. The API default remains 500 m when a caller omits `radiusM`.
- **Overnight service-date carry:** A current departure board and nearby next departure now keep a previous-day GTFS time beyond 24:00 until that trip actually departs. Each departure row carries its own `serviceDate`. Saturday Harbour `25:15:00` stays on service date 2026-12-19 and plans at `2026-12-20T01:15:00Z`. An explicit Sunday timetable stays empty because overnight service does not run on Sunday. Android and iOS open trip detail with the row service date and drop the overnight row after it departs.
- **Remaining departure boards:** Android and iOS stop boards for the current agency service date now hide departures whose GTFS time is already past. Nearby already skipped those rows. On Saturday 2026-12-19 afternoon the Trinity board had still listed the cancelled 09:06 trip beside the remaining Night Owl. A board for another service date stays a full-day timetable. Overnight GTFS times beyond 24:00 stay visible until that time. Board freshness follows the rows still shown. Cached boards keep their fetch timestamp and apply the same remaining filter when opened.
- **Alert active periods:** `GET /v1/alerts/{providerId}/{feedId}` and `GET /v1/disruptions` omit an alert when the current wall-clock time is outside every published active period. A missing period stays active. The labelled Aurora harbour alert previously stayed visible with a window that ended on 2024-12-17. Its demo window now covers 2026-01-01T00:00:00Z through 2027-01-01T00:00:00Z, so the synthetic disruption remains current on Aurora calendar dates. Feed freshness still uses the pinned header timestamp. Android and iOS map the omission note onto English catalog strings.
- **Planner leg trip ids:** `POST /v1/journeys/plan` now asks OTP for each leg trip gtfsId and returns it as `tripId`. Walk legs stay null. When exactly one published trip matches that OTP id, the leg also returns `canonicalTripId`. Saturday 2026-12-19 College Green to Harbour returns `aurora:aurora:bus1:sa:out` and canonical `xx-aurora.transit/schedules/aurora:bus1:sa:out`. Friday 2026-12-18 returns the weekday trip. Missing or ambiguous matches stay null. Android and iOS Plan screens open trip detail from a matched canonical trip id for the planner service date.
- **Vehicle markers match the service date:** GPS vehicle markers are omitted when `start_date` does not match the agency service date, and when the published trip does not operate that day. Missing GPS still means no marker. Aurora demo vehicle trips omit `start_date`, so the labelled GPS marker can appear on dates `aurora:bus1:wd:out` runs. On Saturday 2026-12-19 that weekday trip does not operate, and both `GET /v1/vehicles?bbox=` and the feed vehicle endpoint return no marker with an honest omission note. Android and iOS map those omission notes onto English catalog strings. Unit tests without a schedule calendar keep the previous GPS behaviour.
- **Route pattern service date:** `GET /v1/routes/{id}` accepts optional `serviceDate` and defaults to the agency local date. Each published pattern prefers a trip whose calendar runs that day. A pattern with no operating trip stays visible, keeps its published stops and shape, and sets `operatesOnServiceDate` to not true. Friday 2026-12-18 Harbour via Trinity now uses `aurora:bus1:wd:out`. Saturday 2026-12-19 uses `aurora:bus1:sa:out`. The weekday inbound pattern stays listed on Saturday and is marked as not operating. Android and iOS route screens show the service date, say when a pattern does not operate, and open trip detail for that same date.
- **Trip detail service calendar:** `GET /v1/trips/{id}` now returns `operatesOnServiceDate` from the published GTFS calendar and `calendar_dates` exceptions. A fresh trip update is applied only when that trip runs on the requested service date. A weekday trip queried on Saturday, a Saturday trip queried on Friday, and the weekday Christmas exception stay `SCHEDULED` with published times and no delay or cancellation. Friday weekday delay and Saturday cancellation still merge. Android departure boards pass the board service date into trip detail. Android and iOS trip screens say the trip does not operate on that date and do not apply a live update.
- **Trip detail trip-update merge:** `GET /v1/trips/{id}` now merges a fresh matching GTFS-RT trip update. Published stop times stay unchanged. A delay adds `delaySeconds` and estimated ISO arrival and departure times. A cancellation marks the trip and its stops `CANCELLED` and leaves estimated times null. A stale feed is rejected and the timetable stays schedule-only with freshness `STALE`. Trips with no matching update stay `SCHEDULED`. Uncertainty stays absent. Android and iOS trip screens show the estimated time, delay, cancellation, and an honest freshness note.
- **Network, HTTP, and parse error details:** Android and iOS now show catalog copy for known client fallbacks such as network failure, unknown error, and unreadable payloads. HTTP error bodies that publish a `message` field show that message instead of the raw JSON. Long or unreadable bodies become a catalog sentence. Platform network messages that are not a known fallback stay visible. ViewModel tests still assert the English source errors.
- **Labelled demo delay and cancellation on current boards:** Aurora trip-update packs omit `start_date`, so the labelled +180s delay on `aurora:bus1:wd:out` and the cancellation of `aurora:bus1:sa:out` apply on the service dates those trips run. Vehicle-position `start_date` values stay unchanged. A current Friday Trinity board now shows the weekday trip as `LIVE_OPERATOR` with delay 180 and an estimated departure. A current Saturday Trinity board shows the Saturday trip as `CANCELLED` and keeps the later Night Owl `SCHEDULED`. Nearby next departure after the morning Saturday trip has passed remains the Night Owl. March 2026 boards still merge the same labelled states. Live NTA polling stays off.
- **Settings privacy, capability warnings, and invalid ids:** Android Settings now maps the local-favourites privacy sentence and capability-unavailable warnings onto English catalog strings. Not-found and unknown screen errors also pass through the catalog mapper, including invalid stop, trip, and route ids. ViewModel tests still assert the English source strings.
- **Coverage, capability, and fallback notes:** Android Settings now maps the live coverage and Ireland capability notes onto English catalog strings, and maps the empty-coverage message. Favourites load errors use the same mapping. Android and iOS also map the unloaded GTFS-RT polling, missing-GPS, and disruptions-unavailable notes. ViewModel tests still assert the English source strings. Provider attribution and licence-status tokens stay as published config metadata.
- **Local GTFS-RT honesty notes:** Android and iOS vehicle and alert screens now map the API notes for trusted local protobuf, bbox order, omitted GPS, stale withheld feeds, out-of-bbox vehicles, and truncated lists onto English catalog strings. The API still returns the original English notes, and ViewModel tests still assert those source strings. Freshness tokens stay as published.
- **Night Owl shape and stale OTP graph rebuild:** Trip `aurora:bus1:owl:out` now publishes shape `aurora:shape:bus1:owl`, which visits Temple Quay before Trinity and Harbour. The daytime outbound shape stays on the trips that skip Temple Quay. `scripts/validate-aurora-gtfs.py` fails when a called stop is more than 150 m from its trip shape. `make stack` rebuilds the Aurora OTP graph when the packed GTFS zip or OSM PBF differs from the graph directory, then recreates OTP so the new graph is loaded. Overnight College Green to Harbour plans still return the OTP walk itinerary: OTP routes the Night Owl, then its default filters drop transit itineraries that cost more than walking on this tiny demo canvas. The API does not invent a slower transit itinerary.
- **Departure phrases and known feed notes:** Shared schedule formatters now take English-default `ScheduleCopy`, and Android/iOS screens supply catalog phrases for nearby countdowns, delays, platforms, planned/estimated instants, and cached departure timestamps. Known demo pin labels, location notes, schedule-source captions, and labelled realtime feed notes are mapped to catalog strings at display time. ViewModel tests still assert the English source strings. Freshness tokens such as `SCHEDULED` and `LIVE_OPERATOR` stay as published. Unmapped API notes and raw error details stay in the language the API or device returned.
- **Journey screen English catalogs:** Android `strings.xml` and iOS `Localizable.strings` now share 506 English keys. Search, nearby, favourites, live, plan, stop, route, trip, departure, vehicle, alert, coverage, and settings screens read those catalogs. Freshness labels shown on boards and rows use the same catalog keys as the badges. Duration units, planner windows, and map accessibility labels are catalogued. Additional languages can be added without renaming keys. `scripts/check-string-catalogs.sh` requires identical key sets and that every Android/iOS catalog lookup exists. Remaining English is mainly ViewModel messages, shared KMP formatters, map marker snippets, and a few technical captions.
- **English string catalogs (first slice):** Android `strings.xml` and iOS `Localizable.strings` now hold English copy for tabs, settings preferences, nearby location explanation, freshness badges, retry, and shared loading/offline banners. Additional languages can be added to those catalogs. `scripts/check-string-catalogs.sh` fails if the shared keys drift or iOS `Localizable.strings` is missing from the Xcode resources phase.
- **Published GTFS mode and trip planned ISO times:** Search, stop serving routes, route detail, trip detail, departure boards, and nearby next departures now include `mode` derived from the published GTFS `route_type`. Unknown types stay null; the API never invents a mode such as DART from a rail type. Trip detail accepts optional `serviceDate` and defaults to the agency local date. Stop times include `plannedArrivalAt` and `plannedDepartureAt`. Estimated trip times stay null because live trip updates are not merged. GTFS hours beyond 24:00 roll to the next local day. Android and iOS show the published mode, or `mode unknown` when it is absent, and trip screens show planned ISO times.
- **Planner OTP leg geometry:** `POST /v1/journeys/plan` now returns lat/lon points decoded from OTP `legGeometry` encoded polylines. Missing or unusable geometry stays empty; paths are never inferred from endpoints or stop coordinates. Responses are bounded at 2000 points per leg. Android and iOS Plan screens draw the published walking and transit paths when a map surface is available. This remains Aurora demo routing, not an Ireland graph.
- **Planned and estimated ISO departure times:** Departure boards and nearby next departures now include `plannedDepartureAt` and, when a trusted official delay applies, `estimatedDepartureAt`. Schedule-only and cancelled rows keep the estimate null. GTFS hours beyond 24:00 roll to the next local day. Android and iOS show the ISO instants when the API reports them.
- **Cancelled departure honesty:** Nearby keeps the soonest remaining trip even when that trip is cancelled, and the row says `cancelled` without a countdown. Departure boards label cancelled rows `Cancelled · scheduled …`. A mixed board stays on the remaining running freshness; board freshness is `CANCELLED` only when every remaining departure is cancelled. OpenAPI now documents planned time, estimated time, and official `delaySeconds`.
- **One-time location explanation:** First Nearby launch explains that location is optional, the one-shot fix stays in memory, and Search plus the demo origin still work. The operating-system permission prompt stays behind an explicit tap. The explanation is recorded locally and is not shown again. Android Settings now states metric units, language-ready English copy, and TalkBack / large text / system dark mode, matching the existing iOS Preferences section.
- **Planned vs delayed departures:** Departure boards and nearby next-departure labels now keep the published scheduled time and official delay when the API reports them. A delayed live row shows the predicted GTFS time, the scheduled time, and `+N min`. Missing delay stays unlabelled. GTFS-RT predicted times now format with a leading zero hour (`08:03:00`). Cancelled rows keep the `CANCELLED` badge.
- **Camera viewport vehicles:** Nearby maps and live vehicle map/list surfaces refetch `GET /v1/vehicles?bbox=` from the visible map region after the camera settles. Markers still require fresh published GPS. A visible span wider than 5 degrees withholds markers and asks the user to zoom in; the client does not invent a smaller box. Nearby maps still withhold Aurora demo vehicles on operator stops when that operator feed is not loaded. Live vehicle screens now offer a map as well as the GPS list.
- **Published platform codes:** GTFS `platform_code` is imported into `gtfs_stops` and returned as `platformCode` on nearby stops and stop detail. Missing platform stays null. Android and iOS show `Platform …` on nearby rows and stop detail only when the snapshot publishes a value. Aurora College Green publishes synthetic platform `CG1`; Harbour stays unpublished.
- **Cached departure timestamps:** Android and iOS departure boards now show the last fetch time when the board came from CACHE or STALE schedule cache. The timestamp uses the board timezone. A missing or zero fetch time stays `Cache timestamp unavailable` and is never invented. NETWORK boards stay untimestamped. Empty cached boards keep the same honesty line. Schedule CACHE/STALE banners remain distinct from observation STALE banners.
- **Destination favourites:** Local Room favourites now save, delete, and reorder destinations as well as stops and routes. A destination is a published stop or labelled demo pin with coordinates. Device location is not stored. Room migrates schema 1 to 2 without dropping existing favourites. Android and iOS can save a destination from stop detail or the planner destination, then open it from Favourites.
- **Stop details:** `GET /v1/stops/{providerId}/{feedId}/{externalId}` returns published stop fields and bounded routes that call at the stop. Missing stops stay 404. Missing coordinates stay null. `platformCode` is returned when the snapshot publishes `platform_code`; otherwise it stays null. `stop_code` is shown only as a stop code when present. Android and iOS open stop details from nearby, search, favourites, and trip stop times, then offer the departure board and route detail. Serving-route lists are bounded at 40.
- **Live vehicle route filter:** Android and iOS live vehicle lists can filter GPS rows by published route id. Vehicles without a route id stay hidden while a route is selected. Missing GPS still means no row.
- **Nearby next departure:** `GET /v1/stops/nearby` now includes agency `timeZone` and the next remaining departure for the current service date when one exists. The board skips departures already past, keeps GTFS times beyond 24:00, and leaves `nextDeparture` null when none remain. Android and iOS nearby rows show route, headsign, countdown, exact time, and freshness. Schedule-only rows stay labelled `SCHEDULED`.
- **Nearby viewport vehicles and route filter:** Android and iOS nearby maps fetch `GET /v1/vehicles?bbox=` around the query origin. Markers require fresh `LIVE_OPERATOR` GPS inside the nearby radius. Aurora demo vehicles stay withheld on operator stops when that operator feed is not loaded. Both maps can filter visible markers by published route id. Stale or missing GPS still means no marker.
- **Mobile bbox vehicles and disruptions:** Android and iOS vehicle, nearby, alerts, and planner disruption surfaces call `GET /v1/vehicles?bbox=` and `GET /v1/disruptions`. Markers still require finite GPS. Nearby maps still withhold Aurora demo vehicles when operator stops are shown and the operator vehicle feed is not loaded. An unloaded disruptions payload stays unavailable, not all-clear. Feed-scoped vehicle and alert clients remain for direct lookups.
- **Viewport vehicles and disruptions:** `GET /v1/vehicles?bbox=` returns GPS markers inside `minLat,minLon,maxLat,maxLon`. Missing or invalid bbox is 400. Missing GPS means no marker. `GET /v1/disruptions` aggregates loaded service-alerts feeds and can filter by `routeId` or `stopId`. Both prefer loaded default-region feeds and otherwise fall back to the labelled Aurora demo. An unloaded alerts feed is `UNKNOWN` and unavailable, not all-clear. STALE feeds withhold markers and alerts. Feed-scoped `/v1/vehicles/{providerId}/{feedId}` and `/v1/alerts/{providerId}/{feedId}` stay in place.
- **Trip detail timetable:** `GET /v1/trips/{providerId}/{feedId}/{externalId}` returns the published trip, ordered stop times including GTFS hours beyond 24:00, and published shape points. Missing trips stay 404. Missing shapes stay empty. Freshness is `SCHEDULED`; live trip updates are not merged. Responses are bounded at 400 stop times and 4000 shape points. Route directions now include `canonicalTripId`. Android and iOS open trip detail from a departure row or a route pattern, list the published stop times, and draw the published shape when a map surface is available. Aurora Night Owl `aurora:bus1:owl:out` returns College Green 23:45 through Harbour 25:15.
- **Route stop sequence and geometry:** `GET /v1/routes/{id}` now returns representative published trip patterns with ordered stop calls and GTFS shape points. Missing shapes stay empty; geometry is not inferred from stop coordinates. Responses are bounded at 12 directions and 4000 shape points. Android and iOS route screens list the published stops and draw the published shape on Google Maps / Apple Maps when a map surface is available. Aurora B1 currently returns four patterns, including the overnight owl sequence.
- **Planner disruptions:** Plan results load the relevant service-alerts feed and show alerts whose route or stop local GTFS ids match the itinerary or the selected stops. Journey legs now include OTP graph `routeId` / `fromStopId` / `toStopId` when OTP returns them. An unloaded Ireland alerts feed is shown as unavailable, not as all-clear. Default plans still use labelled Aurora demo alerts.
- **Planner endpoints:** Android and iOS Plan screens keep the labelled demo pins, can search published stops for origin and destination, and can use a one-shot device location as origin. Stops without coordinates cannot be selected. Permission is requested only after the user taps location; denial keeps the selected stop or demo pin. The fix is not stored as travel history. Default search still returns Aurora stops on this stack. A stop outside the loaded Aurora graph returns `NO_ROUTE`.
- **Planner time controls:** Android and iOS Plan screens offer leave now, depart at, arrive by, and swap. The API returns OTP start/end times, transfer counts, and leg route short names when OTP provides them. Missing times stay null. Demo pins stay labelled, not GPS. This remains Aurora demo routing.
- **Local journey planning:** `make stack` builds the synthetic Aurora OTP graph if missing, starts Compose profile `otp` on loopback `:8081`, and enables the API adapter. `POST /v1/journeys/plan` returns real OTP itineraries or `NO_ROUTE`. The OTP client stays on HTTP/1.1 because OTP 2.10 times out on Java's default h2c upgrade. This is demo routing, not an Ireland graph. Live NTA polling stays off. `make dev` still starts PostGIS only.
- **Mobile vehicle feed selection:** Live vehicles prefer a loaded `ie.nta` GTFS-RT feed and otherwise fall back to the labelled Aurora demo. Nearby maps do not overlay Aurora vehicles on operator stops. Ireland still has no configured service-alerts feed; alerts stay labelled Aurora demo.
- **Mobile schedule honesty:** Nearby/search copy follows published provider ids. Fixed College Green / Harbour pins stay labelled as demo origins, not GPS. Aurora/`xx-*` results keep the synthetic pack caption; `ie.nta` results are published operator schedule, not live NTA.
- **Default-region nearby/search:** When any published snapshot exists for providers in `VOYNELO_REGION` (default `ie`), nearby and search return only those providers. Otherwise they fall back to other published snapshots, including the labelled Aurora demo. Canonical route/stop lookups stay unscoped. <!-- pragma: allowlist secret -->
- **Import stats before stop_times:** `GtfsSnapshotImporter` runs `ANALYZE` on `gtfs_stops` and `gtfs_trips` before inserting stop times so a later large pack does not crawl after a small published snapshot.
- **Ireland GTFS import bounds:** TFI `GTFS_All.zip` measured 161406568 bytes compressed / 922517678 uncompressed; `stop_times.txt` 589214583 bytes. Fetch/import caps raised to 192/768/1280 MiB. Tables stream from ZIP; CSV rows batch-insert. Opt-in `IrelandGtfsImportIT` imported TFI `GTFS_Realtime.zip` into PostGIS (default CI skips). Live NTA auth still unverified without `NTA_API_KEY`.
- **Loopback bind:** Compose `api` + local profile set `SERVER_ADDRESS=127.0.0.1` so host networking no longer exposes `:8080` on LAN interfaces // pragma: allowlist secret
- **Live schedule one-shot:** `LiveScheduleHttpFetcher` + `LiveScheduleOneShotImporter` download allowlisted HTTPS GTFS ZIPs into `data/live-cache/` when live polling + one-shot + `NTA_API_KEY` are set; fixture import stays on as fallback; continuous polling still off // pragma: allowlist secret
- **iOS device staging:** Stage VoyneloShared links `iosArm64` for `iphoneos` SDKs; Xcode search paths include `iphoneos` + `iosArm64/debugFramework`; macOS CI unsigned device xcodebuild PASS // pragma: allowlist secret
- **Android map titles:** Nearby Google Maps stop markers use published stop names // pragma: allowlist secret

- **UX polish (tip):** iOS Live hub Settings toolbar (Android parity) <!-- pragma: allowlist secret -->
- **UX polish (tip):** iOS Favourites reorder + route favourites; Liquid Glass on Favourites/Search/Plan; Android Favourites tonal `surfaceContainerLow` rows <!-- pragma: allowlist secret -->
- **UX polish:** iOS Liquid Glass (`LiquidGlass.swift`, iOS 26 SDK gate + material fallback); Android Live hub tonal surfaces, Favourites Material arrows, Vehicles MapLibre copy removed <!-- pragma: allowlist secret -->
- **Compose stack runtime:** `compose.yaml` `api` + PostGIS healthy; readiness UP (trusted local GTFS-RT; live NTA still off) <!-- pragma: allowlist secret -->
- **NTA one-shot HTTP IT:** `LiveRtOneShotHttpIT` — loopback NTA-style auth + Aurora GTFS-RT bytes → store (not live NTA) <!-- pragma: allowlist secret -->
- **NTA one-shot importer:** `LiveRtOneShotImporter` + unit tests; `LiveRtOneShotRunner` thin Spring wrapper; `docs/NTA_LIVE_OPTIN.md` <!-- pragma: allowlist secret -->
- **NTA one-shot import:** runner + `VOYNELO_LIVE_ONE_SHOT` loads HTTPS GTFS-RT into the store when live polling + key are set <!-- pragma: allowlist secret -->
- **NTA opt-in fetch:** `LiveRtHttpFetcher` (host allowlist, size/timeout caps) + `make nta-fetch-rt`; continuous poller still not started; keyless path honest <!-- pragma: allowlist secret -->
- **UX:** Android/iOS bottom nav reduced to 5 (Live hub for vehicles/alerts/coverage); Material icons replace letter glyphs and star characters; `docs/design/UX_REFINEMENT.md` <!-- pragma: allowlist secret -->
- **Compose NTA:** `api` service receives `NTA_API_KEY` from the host env when set (live polling still default-off) <!-- pragma: allowlist secret -->
- **Android Google Maps:** `maps-compose` 10.0.0; MapLibre removed; ADR 0016; keyless empty state; `assembleDebug` + unit tests PASS <!-- pragma: allowlist secret -->
- **NTA dry-run:** `make nta-dry-run` (needs `NTA_API_KEY` + `NTA_DRY_RUN_CONFIRM=1`); default path unchanged / NOT VERIFIED without key <!-- pragma: allowlist secret -->
- **iOS Apple Maps:** MapKit Nearby map; MapLibre SPM removed; ADR 0015; materials on tab/attribution (tip) <!-- pragma: allowlist secret -->
- **iOS local build:** Stage VoyneloShared Xcode script + versioned SDK search paths; `ScheduleFetchEnvelope` `Payload: Decodable & Sendable` <!-- pragma: allowlist secret -->
- **Compose stack:** `api` service in `compose.yaml` (`make stack`); host networking so API reaches loopback-published PostGIS; health UP + `/v1/coverage` smoked <!-- pragma: allowlist secret -->
- **Local DX docs:** `docs/ENVIRONMENT.md` mobile endpoints table; iOS README; Android `-PapiBaseUrl` <!-- pragma: allowlist secret -->
- Historical: iOS/Android MapLibre PRs (#36–#38) superseded by native maps ADRs 0015/0016
- Tip `8df1476`: iOS NearbyStopsScreen brace fix, Android location denial fallback, backup/privacy/secrets + OTP rollback docs, ios cancel-in-progress disabled
- T6-COV Phase 6 coverage honesty (#39): `docs/IRELAND_COVERAGE.md`, `make coverage-report`, registry honesty tests — no live NTA HTTP <!-- pragma: allowlist secret -->
- Tip merge `5a8046c` includes #39 on `cursor/mvp-integration-886f`

## Verification

| tip `make smoke` / `smoke-otp` @ 4333596 lineage | PASS (1 GPS LIVE_OPERATOR; OTP WALK+B1) |
| tip `make verify` @ a78aa45 | PASS |


| Gate | Result |
| --- | --- |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip stop provenance) | PASS — shared 89 / Android 72, 0 failures; overnight stop provenance `gtfs-schedule` |
| `:shared:compileKotlinIosSimulatorArm64` (trip stop provenance) | PASS — shared iOS facade compiled |
| `scripts/check-string-catalogs.sh` (trip stop provenance) | PASS — 677 Android keys and 677 iOS keys |
| `scripts/check-ios-pbxproj.sh` (trip stop provenance) | PASS — 32 Swift sources registered |
| Live trip stop provenance | PASS — overnight College Green `gtfs-schedule`; Saturday cancelled and Friday delayed stops `gtfs-rt-trip-update` |
| iOS `xcodebuild` (trip stop provenance) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (trip stop provenance) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `NearbyDeparturesEnricherTest` (nearby next platform) | PASS — 5 tests, 0 failures; College Green copies `CG1`; Harbour overnight stays null |
| `GtfsScheduleIT` `GtfsRtDeparturesIT` (nearby next platform) | PASS — 16 tests, 0 failures; nearby next departure platform `CG1`; Friday delayed nearby keeps `CG1` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (nearby next platform) | PASS — shared 89 / Android 72, 0 failures |
| `:shared:compileKotlinIosSimulatorArm64` (nearby next platform) | PASS — shared iOS facade compiled |
| `scripts/check-string-catalogs.sh` (nearby next platform) | PASS — 677 Android keys and 677 iOS keys |
| `scripts/check-ios-pbxproj.sh` (nearby next platform) | PASS — 32 Swift sources registered |
| Compose nearby next platform | PASS — College Green Night Owl `23:45:00` platform `CG1`; Harbour overnight `25:15:00` platform null; health 200 |
| iOS `xcodebuild` (nearby next platform) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (nearby next platform) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` (route pattern stop times) | PASS — 8 tests, 0 failures; Saturday B1 College Green `09:00:00` / `2026-12-19T09:00:00Z` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (route pattern stop times) | PASS — shared 89 / Android 72, 0 failures |
| `:shared:compileKotlinIosSimulatorArm64` (route pattern stop times) | PASS — shared iOS facade compiled |
| `scripts/check-string-catalogs.sh` (route pattern stop times) | PASS — 677 Android keys and 677 iOS keys |
| `scripts/check-ios-pbxproj.sh` (route pattern stop times) | PASS — 32 Swift sources registered |
| Compose route pattern stop times | PASS — Saturday B1 College Green `09:00:00`; Night Owl Harbour `25:15:00` / `2026-12-20T01:15:00Z`; `stopOffset=1` starts at Trinity Gate `09:06:00`; health 200 |
| iOS `xcodebuild` (route pattern stop times) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (route pattern stop times) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `ScheduleRepositoryTest` (trip and stop cache) | PASS — 30 tests, 0 failures; trip and stop detail fall back to cache and a later offset does not reuse the first page |
| `TripDetailViewModelTest` (trip cache) | PASS — 4 tests, 0 failures; a cached trip keeps fetch time `1700000000000` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip and stop cache) | PASS — shared 86 / Android 71, 0 failures |
| `:shared:compileKotlinIosSimulatorArm64` (trip and stop cache) | PASS — shared iOS facade compiled |
| `scripts/check-string-catalogs.sh` (trip and stop cache) | PASS — 671 Android keys and 671 iOS keys |
| `scripts/check-ios-pbxproj.sh` (trip and stop cache) | PASS — 32 Swift sources registered |
| iOS `xcodebuild` / Android emulator UI (trip and stop cache) | NOT RUN — Linux agent has no Xcode or Android emulator |
| `ScheduleRepositoryTest` (route cache) | PASS — 28 tests, 0 failures; route detail falls back to cache and a later offset does not reuse the first page |
| `RouteDetailViewModelTest` (route cache) | PASS — 3 tests, 0 failures; a cached route and timetable keep fetch time `1700000000000` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (route cache) | PASS — shared 84 / Android 70, 0 failures |
| `:shared:compileKotlinIosSimulatorArm64` (route cache) | PASS — shared iOS facade compiled |
| `scripts/check-string-catalogs.sh` (route cache) | PASS — 665 Android keys and 665 iOS keys |
| `scripts/check-ios-pbxproj.sh` (route cache) | PASS — 32 Swift sources registered |
| iOS `xcodebuild` / Android emulator UI (route cache) | NOT RUN — Linux agent has no Xcode or Android emulator |
| `AlertActivePeriodTest` (alert timestamps) | PASS — 2 tests, 0 failures; the labelled alert carries source `2024-12-16T16:00:00Z` and received `2024-12-16T16:00:30Z` |
| `GtfsRtDeparturesIT` (alert timestamps) | PASS — 8 tests, 0 failures; disruptions alert includes the same source and receipt times |
| Shared `RealtimeRepositoryTest` (alert timestamps) | PASS — alert and disruption payloads keep per-alert `sourceTimestamp` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (alert timestamps) | PASS — shared 76 / Android 65, 0 failures |
| `scripts/check-string-catalogs.sh` (alert timestamps) | PASS — 652 Android keys and 652 iOS keys |
| Compose alert and route timetable timestamps | PASS — harbour alert and Saturday B1 timetable expose source and receipt times; OTP UP; live polling off |
| `gitleaks detect --no-git` (alert timestamps) | PASS — no leaks |
| iOS `xcodebuild` (alert timestamps) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (alert timestamps) | NOT RUN — no system image / emulator binary on this agent |
| `GtfsRtDeparturesIT` (route timetable) | PASS — 8 tests, 0 failures; Saturday B1 lists cancelled `09:00:00` and Night Owl `23:45:00`; Sunday is empty; offset 1 returns the Night Owl |
| `GtfsScheduleIT` (route timetable) | PASS — 8 tests, 0 failures |
| Shared `ScheduleRepositoryTest` (route timetable) | PASS — a full 200-row route page is joined with the next row |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (route timetable) | PASS — shared 76 / Android 65, 0 failures |
| `scripts/check-string-catalogs.sh` (route timetable) | PASS — 652 Android keys and 652 iOS keys |
| `scripts/check-ios-pbxproj.sh` (route timetable) | PASS — 32 Swift sources |
| Compose route timetable | PASS — default and Saturday B1 return cancelled `09:00:00` and Night Owl `23:45:00`; Sunday empty; bad offset 400; OTP UP; live polling off; trusted local GTFS-RT |
| `gitleaks detect --no-git` (route timetable) | PASS — no leaks |
| iOS `xcodebuild` (route timetable) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (route timetable) | NOT RUN — no system image / emulator binary on this agent |
| `GtfsScheduleIT` (search paging) | PASS — 8 tests, 0 failures; `q=a&limit=1` returns College Green and B1; offsets 1 return Harbour Terminal and T1; `stopOffset=10001` is 400 |
| Shared `ScheduleRepositoryTest` (search paging) | PASS — default search sends stop and route offset 0; a later page sends offset 1 |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (search paging) | PASS — shared 75 / Android 65, 0 failures |
| `scripts/check-string-catalogs.sh` (search paging) | PASS — 648 Android keys and 648 iOS keys |
| `scripts/check-ios-pbxproj.sh` (search paging) | PASS — 32 Swift sources |
| Compose search paging | PASS — live first page College Green and B1; second page Harbour Terminal and T1; bad offset 400; OTP UP; live polling off |
| `gitleaks detect --no-git` (search paging) | PASS — no leaks |
| iOS `xcodebuild` (search paging) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (search paging) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` (search truncation) | PASS — 8 tests, 0 failures; `q=a&limit=1` sets `stopsTruncated` and `routesTruncated`; Harbour search leaves both unset |
| Shared `ScheduleRepositoryTest` (search truncation) | PASS — default search requests limit 100 and maps both truncation flags |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (search truncation) | PASS — shared 74 / Android 65, 0 failures |
| `scripts/check-string-catalogs.sh` (search truncation) | PASS — 647 Android keys and 647 iOS keys |
| `scripts/check-ios-pbxproj.sh` (search truncation) | PASS — 32 Swift sources |
| Compose search truncation | PASS — live `q=a&limit=1` returns College Green and B1 with both flags; `q=a&limit=100` returns 5 stops and 2 routes without truncation; OTP UP; live polling off |
| `gitleaks detect --no-git` (search truncation) | PASS — no leaks |
| iOS `xcodebuild` (search truncation) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (search truncation) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` (explicit timetable paging) | PASS — 8 tests, 0 failures; Saturday College Green `limit=1&offset=1` returns `23:45:00`; current-board `offset` without a date is 400 |
| Shared `ScheduleRepositoryTest` (explicit timetable paging) | PASS — a full 200-row explicit timetable requests `offset=200` and keeps the next row; default departure limit is 200 |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (explicit timetable paging) | PASS — shared 73 / Android 65, 0 failures |
| `scripts/check-string-catalogs.sh` (explicit timetable paging) | PASS — 645 Android keys and 645 iOS keys |
| `scripts/check-ios-pbxproj.sh` (explicit timetable paging) | PASS — 32 Swift sources |
| Compose timetable offset (explicit timetable paging) | PASS — Saturday College Green first row cancelled `09:00:00`, offset 1 Night Owl `23:45:00`; current board stays Night Owl only; OTP UP; live polling off |
| `gitleaks detect --no-git` (explicit timetable paging) | PASS — no leaks |
| iOS `xcodebuild` (explicit timetable paging) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (explicit timetable paging) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `DeparturesMergeServiceTest` (current board page scan) | PASS — 2 tests, 0 failures; 200 past Saturday rows still yield Night Owl `23:45:00` from the next page |
| `GtfsScheduleIT` (current board page scan) | PASS — 8 tests, 0 failures; Saturday College Green offset 1 returns `23:45:00` |
| `GtfsRtDeparturesIT` (current board page scan) | PASS — 7 tests, 0 failures; current remaining board, delay retention, and overnight carry still hold |
| Compose current boards (current board page scan) | PASS — Saturday afternoon College Green current board and nearby next departure stay Night Owl `23:45:00`; Harbour nearby stays `25:15:00`; OTP UP; live polling off |
| iOS `xcodebuild` (current board page scan) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (current board page scan) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `NearbyDeparturesEnricherTest` (nearby delayed next) | PASS — 5 tests, 0 failures; next departure, cancelled soonest row, missing board, and overnight carry still hold |
| `GtfsRtDeparturesIT` (nearby delayed next) | PASS — 7 tests, 0 failures; Friday 08:01Z College Green nearby keeps delayed B1 `08:03:00` `LIVE_OPERATOR` delay 180; Friday 08:04Z moves past that trip |
| Compose nearby (nearby delayed next) | PASS — Saturday afternoon College Green next departure stays Night Owl `23:45:00`; Harbour stays overnight `25:15:00`; OTP UP; live polling off |
| iOS `xcodebuild` (nearby delayed next) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (nearby delayed next) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsRtDeparturesIT` (current remaining board) | PASS — 7 tests, 0 failures; Saturday 14:30Z College Green current board is Night Owl only; explicit Saturday timetable still cancelled; Friday 08:01Z keeps delayed B1; Friday 08:04Z drops it; overnight after midnight still remains |
| Compose current boards (current remaining board) | PASS — Saturday afternoon College Green current board returns only `23:45:00` `SCHEDULED`; Saturday timetable still lists cancelled `09:00:00`; Harbour current board keeps `25:15:00`; nearby next departure stays Night Owl; OTP UP; live polling off |
| iOS `xcodebuild` (current remaining board) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (current remaining board) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `JourneyItineraryEstimateTest` (arrive-by miss) | PASS — estimated arrival after arrive-by is a miss; an estimate at or before arrive-by stays unmarked; missing arrive-by or estimate stays unmarked |
| Compose Friday arrive-by plans (arrive-by miss) | PASS — arrive-by `2026-12-18T08:16:00Z` marks delayed B1 `estimatedMissesArriveBy`; arrive-by `08:20:00Z` and depart-at `08:00:00Z` leave the flag absent; walk itineraries stay unmarked; OTP UP; live polling off |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (arrive-by miss) | PASS — shared 72 / Android 65, 0 failures; debug APK contains `plan_estimated_misses_arrive_by` |
| `scripts/check-string-catalogs.sh` (arrive-by miss) | PASS — 645 Android keys and 645 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (arrive-by miss) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (arrive-by miss) | PASS — no leaks |
| iOS `xcodebuild` (arrive-by miss) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (arrive-by miss) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `TripDetailViewModelTest` (trip service date) | PASS — opened date `2026-12-18` is requested; chosen `2026-12-20` reloads; `18/12/2026` is rejected |
| Shared `ScheduleRepositoryTest` (trip service date) | PASS — trip detail request carries `serviceDate=2026-12-18` |
| Compose trip dates (trip service date) | PASS — Friday weekday B1 `LIVE_OPERATOR` delay 180; Saturday and Sunday mark that weekday trip as not operating and schedule-only; Saturday B1 `CANCELLED`; OTP UP; live polling off |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip service date) | PASS — shared 72 / Android 65, 0 failures; debug APK contains `trip_date_label` |
| `scripts/check-string-catalogs.sh` (trip service date) | PASS — 644 Android keys and 644 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (trip service date) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (trip service date) | PASS — no leaks |
| iOS `xcodebuild` (trip service date) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (trip service date) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `JourneyItineraryEstimateTest` (itinerary estimate) | PASS — delayed final leg estimates arrival and duration; cancelled final leg stays null; a final walk does not inherit an earlier delay |
| Compose Friday and Saturday plans (itinerary estimate) | PASS — Friday B1 scheduled end `2026-12-18T08:14:00Z` / 840 s and estimated arrival `2026-12-18T08:17:00Z` / 1020 s; walk estimates null; Saturday cancelled B1 estimates null; OTP UP; live polling off |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (itinerary estimate) | PASS — shared 71 / Android 63, 0 failures; debug APK contains `plan_estimated_arrival` |
| `scripts/check-string-catalogs.sh` (itinerary estimate) | PASS — 640 Android keys and 640 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (itinerary estimate) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (itinerary estimate) | PASS — no leaks |
| iOS `xcodebuild` (itinerary estimate) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (itinerary estimate) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `JourneyPlanClockTest` (Android planner date) | PASS — chosen date `2026-12-20` sends `departAt` `2026-12-20T09:00:00Z`; `19/12/2026` is rejected |
| Compose Sunday plan (Android planner date) | PASS — College Green to Harbour at `2026-12-20T09:00:00Z` returns one walk itinerary |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (Android planner date) | PASS — Android 58 tests, 0 failures; debug APK assembled |
| `scripts/check-string-catalogs.sh` (Android planner date) | PASS — 628 Android keys and 628 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (Android planner date) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (Android planner date) | PASS — no leaks |
| iOS `xcodebuild` (Android planner date) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (Android planner date) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| iOS overnight closure (iOS compile fix) | Source now reads `{ previous -> String in` in `ApiModels.swift`. Linux cannot compile Swift. macOS CI is the compile check. |
| `scripts/check-ios-pbxproj.sh` (iOS compile fix) | PASS — 32 Swift sources |
| iOS `xcodebuild` (iOS compile fix) | NOT RUN on Linux — deferred to macOS CI |
| `UserFacingErrorTest` (error details) | PASS — 2 tests; raw connect and parse text become stable tokens; published stop-not-found and latitude messages stay visible; `No static resource` becomes the server sentence |
| Live API error envelope (error details) | PASS — unknown path message is `No static resource v1/stops/not-a-canonical-id.`; missing stop stays `Stop '…' not found`; invalid latitude stays `lat must be between -90 and 90` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (error details) | PASS — shared 69 / Android 56, 0 failures |
| `scripts/check-string-catalogs.sh` (error details) | PASS — 625 Android keys and 625 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (error details) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (error details) | PASS — no leaks |
| iOS `xcodebuild` (error details) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (error details) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| Compose nearby radius (shared radius) | PASS — about 1.1 km west of Aurora College Green, `radiusM=800` returns 0 stops and `radiusM=2000` returns 5 published stops; OTP UP; live polling off |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (shared radius) | PASS — shared 67 / Android 56, 0 failures; default nearby query is 2000 m and Android Nearby sends that radius |
| `scripts/check-string-catalogs.sh` (shared radius) | PASS — 625 Android keys and 625 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (shared radius) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (shared radius) | PASS — no leaks |
| iOS `xcodebuild` (shared radius) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (shared radius) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `NearbyDeparturesEnricherTest` (overnight carry) | PASS — 5 tests; Sunday 00:30 keeps Harbour `25:15:00` on service date 2026-12-19 with 45 minutes remaining |
| `GtfsRtDeparturesIT` (overnight carry) | PASS — 6 tests; current board at Sunday 00:30 includes Saturday Harbour `25:15:00`; explicit Sunday timetable stays empty; 01:30 drops the departed overnight row |
| `GtfsScheduleIT` (overnight carry) | PASS — 8 tests |
| Compose Harbour board (overnight carry) | PASS — Saturday afternoon rows carry `serviceDate` 2026-12-19; `25:15:00` plans at `2026-12-20T01:15:00Z`; explicit Sunday board stays empty; OTP UP; live polling off |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (overnight carry) | PASS — shared 66 / Android 55, 0 failures |
| `scripts/check-string-catalogs.sh` (overnight carry) | PASS — 625 Android keys and 625 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (overnight carry) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (overnight carry) | PASS — no leaks |
| iOS `xcodebuild` (overnight carry) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (overnight carry) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `RemainingDeparturesTest` + `DeparturesViewModelTest` (remaining boards) | PASS — 5 + 5 tests; Saturday 13:50 keeps Night Owl 24:05 and hides the past cancelled 09:06 row; another service date stays a full timetable |
| Compose Trinity board (remaining boards) | PASS — API still returns the full Saturday board; remaining filter keeps only `24:05:00` `SCHEDULED` after 13:52 Europe/Dublin |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (remaining boards) | PASS — shared 64 / Android 55, 0 failures |
| `scripts/check-string-catalogs.sh` (remaining boards) | PASS — 625 Android keys and 625 iOS keys; identical key sets |
| `scripts/check-ios-pbxproj.sh` (remaining boards) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (remaining boards) | PASS — no leaks |
| iOS `xcodebuild` (remaining boards) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (remaining boards) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `AlertActivePeriodTest` + `GtfsRtFeedParserTest` + `RealtimeAliasQueryTest` (alert active period) | PASS — 2 + 4 + 5 tests; 2026-12-19 keeps the harbour alert; 2027-01-01 omits it with an honest note; parser reads the 2026 window |
| `GtfsRtDeparturesIT` (alert active period) | PASS — 5 tests; disruptions still return the labelled harbour alert on the current date |
| Compose disruptions (alert active period) | PASS — `/v1/disruptions` and the feed endpoint return the synthetic harbour alert with activeStart `2026-01-01T00:00:00Z` and activeEnd `2027-01-01T00:00:00Z`; OTP UP; live polling off |
| `make pack-aurora-gtfsrt` / `make validate-aurora-gtfsrt` (alert active period) | PASS — demo alert window covers the 2026 Aurora calendar year |
| `scripts/check-string-catalogs.sh` (alert active period) | PASS — 625 Android keys and 625 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (alert active period) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (alert active period) | PASS — debug APK contains `alerts_omitted_outside_window` |
| `scripts/check-ios-pbxproj.sh` (alert active period) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (alert active period) | PASS — no leaks |
| iOS `xcodebuild` (alert active period) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (alert active period) | NOT RUN — no system image / emulator binary on this agent |
| `OtpGtfsGraphQlTest` (planner trip id) | PASS — 5 tests; plan query requests `trip { gtfsId }`; bus leg trip id is `aurora:aurora:bus1:sa:out`; walk leg trip id stays null |
| `GtfsScheduleIT` (planner trip id) | PASS — 8 tests; OTP trip id `aurora:aurora:bus1:sa:out` maps to `xx-aurora.transit/schedules/aurora:bus1:sa:out`; unknown OTP trip stays null |
| Compose planner trip id | PASS — Saturday 09:00 College Green to Harbour bus leg returns Saturday trip and canonical id; Friday 07:55 returns weekday trip; opening the Saturday canonical trip returns 200 and operates; walk legs stay null; OTP UP; live polling off |
| `scripts/check-string-catalogs.sh` (planner trip id) | PASS — 624 Android keys and 624 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (planner trip id) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (planner trip id) | PASS — debug APK contains `plan_open_trip` |
| `scripts/check-ios-pbxproj.sh` (planner trip id) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (planner trip id) | PASS — no leaks |
| iOS `xcodebuild` (planner trip id) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (planner trip id) | NOT RUN — no system image / emulator binary on this agent |
| `VehicleTripDateFilterTest` + `GtfsRtFeedParserTest` + `RealtimeAliasQueryTest` (vehicle service date) | PASS — 3 + 4 + 5 tests; operating Friday keeps `aurora:vehicle:1001`; non-operating date and mismatched `start_date` omit the marker; parser sees vehicle `startDate` absent |
| `GtfsRtDeparturesIT` + `GtfsScheduleIT` (vehicle service date) | PASS — 5 + 7 tests; Saturday vehicle counts are date-aware and the non-operating note is present |
| Compose vehicles (vehicle service date) | PASS — Saturday 2026-12-19 bbox and feed endpoints return 0 GPS vehicles; notes say the trip does not operate; weekday trip `operatesOnServiceDate` is not true; Saturday trip still operates; OTP UP; live polling off |
| `make pack-aurora-gtfsrt` / `make validate-aurora-gtfsrt` (vehicle service date) | PASS — vehicle entities omit `start_date` |
| `scripts/check-string-catalogs.sh` (vehicle service date) | PASS — 623 Android keys and 623 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (vehicle service date) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (vehicle service date) | PASS — debug APK contains `vehicles_omitted_start_date` and `vehicles_omitted_not_operating` |
| `scripts/check-ios-pbxproj.sh` (vehicle service date) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (vehicle service date) | PASS — no leaks |
| iOS `xcodebuild` (vehicle service date) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (vehicle service date) | NOT RUN — no system image / emulator binary on this agent |
| `GtfsScheduleIT` (route service date) | PASS — 7 tests; Friday Harbour via Trinity uses `aurora:bus1:wd:out`; Saturday uses `aurora:bus1:sa:out`; Saturday inbound pattern does not operate |
| Compose route detail (route service date) | PASS — default Saturday route uses `aurora:bus1:sa:out`; Friday uses `aurora:bus1:wd:out` and opening that trip stays `LIVE_OPERATOR`; DST bridge operates on 2026-03-28 while the Saturday pattern does not; Christmas weekday patterns do not operate and Night Owl still does; OTP UP; live polling off |
| `scripts/check-string-catalogs.sh` (route service date) | PASS — 621 Android keys and 621 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (route service date) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (route service date) | PASS — debug APK contains `route_pattern_not_operating` |
| `scripts/check-ios-pbxproj.sh` (route service date) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (route service date) | PASS — no leaks |
| iOS `xcodebuild` (route service date) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (route service date) | NOT RUN — no system image / emulator binary on this agent |
| `TripDetailMergeServiceTest` (trip calendar) | PASS — Saturday weekday trip and Friday Saturday trip stay `SCHEDULED` with no delay; Friday delay and Saturday cancellation still merge |
| `GtfsRtDeparturesIT` + `GtfsScheduleIT` (trip calendar) | PASS — 5 + 7 tests; Saturday weekday trip `operatesOnServiceDate` is not true and stays `SCHEDULED`; Christmas weekday exception does not operate; owl Saturday still operates |
| Compose trip detail (trip calendar) | PASS — Saturday 2026-12-19 weekday trip stays `SCHEDULED` with Trinity `08:06:00` and no estimate; Friday weekday remains `LIVE_OPERATOR` delay 180 estimated `2026-12-18T08:09:00Z`; Friday Saturday trip stays `SCHEDULED`; Saturday trip remains `CANCELLED`; Christmas weekday does not operate; Night Owl still operates; OTP UP; live polling off |
| `scripts/check-string-catalogs.sh` (trip calendar) | PASS — 620 Android keys and 620 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip calendar) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (trip calendar) | PASS — debug APK contains `trip_not_operating` and `capabilities_note_departures` |
| `scripts/check-ios-pbxproj.sh` (trip calendar) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (trip calendar) | PASS — no leaks |
| iOS `xcodebuild` (trip calendar) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (trip calendar) | NOT RUN — no system image / emulator binary on this agent |
| `TripDetailMergeServiceTest` (trip update merge) | PASS — weekday delay 180 keeps published `08:06:00` and estimates `2026-12-18T08:09:00Z`; Saturday trip `CANCELLED`; stale pack rejected |
| `GtfsRtDeparturesIT` + `GtfsScheduleIT` (trip update merge) | PASS — live trip detail merges delay and cancellation; schedule-only owl trip stays `SCHEDULED` with Harbour `25:15:00` |
| Compose trip detail (trip update merge) | PASS — Friday 2026-12-18 `aurora:bus1:wd:out` `LIVE_OPERATOR` Trinity estimated `2026-12-18T08:09:00Z`; Saturday 2026-12-19 `aurora:bus1:sa:out` `CANCELLED`; Night Owl remains `SCHEDULED`; OTP UP; live polling off |
| `scripts/check-string-catalogs.sh` (trip update merge) | PASS — 619 Android keys and 619 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip update merge) | PASS — shared 59 / Android 54, 0 failures |
| APK resource dump (trip update merge) | PASS — debug APK contains `trip_updates_live`, `trip_updates_cancelled`, `trip_updates_stale`, and `trip_stop_delay` |
| `scripts/check-ios-pbxproj.sh` (trip update merge) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (trip update merge) | PASS — no leaks |
| iOS `xcodebuild` (trip update merge) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (trip update merge) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (error details) | PASS — 613 Android keys and 613 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (error details) | PASS — shared 59 / Android 54, 0 failures |
| `PublishedErrorMessageTest` (error details) | PASS — API JSON `message` extracted; plain text and invalid JSON unchanged |
| APK resource dump (error details) | PASS — debug APK contains `error_detail_server`, `error_detail_parse`, `invalid_canonical_id`, and `plan_unexpected_status` |
| Live API 404 body (error details) | PASS — missing Aurora stop returned JSON with `message` `Stop 'xx-aurora.transit/schedules/aurora:missing-stop' not found` |
| `scripts/check-ios-pbxproj.sh` (error details) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (error details) | PASS — no leaks |
| iOS `xcodebuild` (error details) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (error details) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `make pack-aurora-gtfsrt` + `make validate-aurora-gtfsrt` (current-board demo RT) | PASS — trip-update entities omit `start_date`; stale header still old |
| `:realtime:test` `GtfsRtFeedParserTest` `DeparturesMergeServiceTest` (current-board demo RT) | PASS — parsed start dates null; weekday delay 180; Saturday cancel leaves the overnight row `SCHEDULED`; stale pack still rejected |
| `:app:test` `GtfsRtDeparturesIT` (current-board demo RT) | PASS — March 2026 delay and cancellation still merge; stale rejection and vehicle/alert checks unchanged |
| Compose current boards (current-board demo RT) | PASS — Friday 2026-12-18 Trinity `aurora:bus1:wd:out` `LIVE_OPERATOR` delay 180 estimated `2026-12-18T08:09:00Z`; Saturday 2026-12-19 Trinity and College Green `aurora:bus1:sa:out` `CANCELLED`; default Trinity board uses Saturday 2026-12-19; nearby next remains Night Owl `SCHEDULED`; live polling off; realtime note remains trusted local GTFS-RT, not live NTA |
| `gitleaks detect --no-git` (current-board demo RT) | PASS — no leaks |
| iOS `xcodebuild` (current-board demo RT) | NOT RUN on Linux — no mobile code change |
| Android emulator UI (current-board demo RT) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (privacy and invalid ids) | PASS — 602 Android keys and 602 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (privacy and invalid ids) | PASS — shared 59 / Android 53, 0 failures |
| APK resource dump (privacy and invalid ids) | PASS — debug APK contains `settings_privacy_device`, `settings_capabilities_unavailable`, and `invalid_stop_id` |
| `scripts/check-ios-pbxproj.sh` (privacy and invalid ids) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (privacy and invalid ids) | PASS — no leaks |
| iOS `xcodebuild` (privacy and invalid ids) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (privacy and invalid ids) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (coverage notes) | PASS — 597 Android keys and 597 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (coverage notes) | PASS — shared 59 / Android 53, 0 failures |
| APK resource dump (coverage notes) | PASS — debug APK contains `coverage_note_licence_metadata`, `capabilities_note_polling_off`, `settings_no_regions`, and `favourites_reorder_routes_failed` |
| `scripts/check-ios-pbxproj.sh` (coverage notes) | PASS — 32 Swift sources |
| Live coverage and capability notes | PASS — `/v1/coverage` returned 3 notes and `/v1/capabilities?region=ie` returned 7 notes; those sentences match the new catalog mappings |
| `gitleaks detect --no-git` (coverage notes) | PASS — no leaks |
| iOS `xcodebuild` (coverage notes) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (coverage notes) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (honesty notes) | PASS — 577 Android keys and 577 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (honesty notes) | PASS — shared 59 / Android 53, 0 failures |
| APK resource dump (honesty notes) | PASS — debug APK contains `vehicles_local_protobuf_note`, `alerts_local_protobuf_note`, `vehicles_bbox_order`, `vehicles_omitted_no_gps`, and `alerts_list_truncated` |
| `scripts/check-ios-pbxproj.sh` (honesty notes) | PASS — 32 Swift sources |
| Live vehicle and disruption notes | PASS — bbox vehicles returned the local protobuf note, bbox order, and 1 omitted GPS entity; disruptions returned the local alerts protobuf note. Those strings match the new catalog mappings. |
| iOS `xcodebuild` (honesty notes) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (honesty notes) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `make pack-aurora-gtfs` + `scripts/validate-aurora-gtfs.py` (owl shape) | PASS — 7 trips, 29 shape points; Temple Quay is on `aurora:shape:bus1:owl`. The previous daytime shape was 315 m from Temple Quay. |
| `GtfsScheduleIT` (owl shape) | PASS — 7 tests; owl trip `shapeId` `aurora:shape:bus1:owl` and shape point Temple Quay `53.34560,-6.26400`; Harbour `25:15:00` still rolls to `2026-12-20T01:15:00Z` |
| `make stack` rebuild (owl shape) | PASS — stale graph rebuilt; OTP pattern geometry has 9 points including Temple Quay; `ShapeGeometryTooFar` absent; `HopSpeedSlow` remains for the published 24:05–25:15 hop. API readiness UP; live polling off; realtime note remains trusted local GTFS-RT, not live NTA. |
| Compose plans after owl shape rebuild | PASS — Saturday 08:55 and Friday 07:55 College Green to Harbour return walk plus B1. Saturday 23:40 returns the 736 s walk only. OTP filter debug on an isolated graph marked the owl ride deleted by `transit-vs-walk-filter` and `transit-vs-street-filter`. |
| second `make stack` (owl shape) | PASS — graph inputs matched; rebuild skipped; stack ready |
| iOS `xcodebuild` (owl shape) | NOT RUN on Linux — no mobile code change |
| Android emulator UI (owl shape) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (departure phrases) | PASS — 567 Android keys and 567 iOS keys; identical key sets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (departure phrases) | PASS — shared 59 / Android 53, 0 failures; `ScheduleCopyTest` custom copy replaces English nearby phrases |
| APK resource dump (departure phrases) | PASS — debug APK contains `nearby_no_remaining`, `cache_fetched_at`, `vehicles_synthetic_note`, `demo_origin_label`, `error_offline` |
| `scripts/check-ios-pbxproj.sh` (departure phrases) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (departure phrases) | PASS — no leaks |
| iOS CI @ `75f5708` | FAIL — `JourneyPlannerScreen.swift` `EndpointTarget.title` switched on `PlanWhen` cases (`leaveNow`, `departAt`, `arriveBy`). Unused property removed; `PlanWhen.title` already supplies those labels. |
| iOS `xcodebuild` (departure phrases) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (departure phrases) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `scripts/check-string-catalogs.sh` (journey screens) | PASS — 506 Android keys and 506 iOS keys; identical key sets; required journey keys present |
| `scripts/check-ios-pbxproj.sh` (journey screens) | PASS — 32 Swift sources; `Localizable.strings` registered in Resources |
| `:shared:testDebugUnitTest` (journey screens) | PASS — 58 tests / 0 failures |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (journey screens) | PASS — 53 Android unit tests; debug APK resource table includes `search_empty_body`, `plan_title`, `departures_board_line`, and `duration_minutes` |
| `gitleaks detect --no-git` (journey screens) | PASS — no leaks |
| iOS `xcodebuild` (journey screens) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (journey screens) | NOT RUN — no system image / emulator binary on this agent |
| `scripts/check-string-catalogs.sh` | PASS — 39 Android keys and 32 iOS keys; required tab/location/settings/freshness keys present |
| `scripts/check-ios-pbxproj.sh` (string catalogs) | PASS — 32 Swift sources; `Localizable.strings` registered in Resources |
| `:shared:testDebugUnitTest` (string catalogs) | PASS — 58 tests / 0 failures |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (string catalogs) | PASS — 53 Android unit tests; debug APK resource table includes `tab_nearby`, `location_optional_title`, and `settings_preferences_body` |
| iOS `xcodebuild` (string catalogs) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (string catalogs) | NOT RUN — no system image / emulator binary on this agent |
| `GtfsRouteModeTest` | PASS — 3 tests; basic types, extended coach/rail/tram ranges, unknown stays null |
| `GtfsScheduleIT` (mode and trip ISO) | PASS — 7 tests; B1 `mode` `BUS`; owl trip `serviceDate=2026-12-19` first stop planned `2026-12-19T23:45:00Z`; Harbour `25:15:00` planned `2026-12-20T01:15:00Z`; College Green serving route `mode` `BUS` |
| `NearbyDeparturesEnricherTest` (mode) | PASS — 4 tests; nearby next departure copies published mode |
| `:shared:testDebugUnitTest` (mode and trip ISO) | PASS — 58 tests, including route/trip/stop mode decode and nearby label with `BUS` |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (mode and trip ISO) | PASS — 53 Android unit tests |
| Compose mode and trip planned ISO | PASS — B1 route/search/departures/nearby `mode` `BUS`; College Green serving routes B1 `BUS` and T1 `TRAM`; owl trip Harbour `25:15:00` planned `2026-12-20T01:15:00Z`; estimated times null; OTP UP; live polling off |
| `scripts/check-ios-pbxproj.sh` (mode and trip ISO) | PASS — 32 Swift sources |
| `gitleaks detect --no-git` (mode and trip ISO) | PASS — no leaks |
| iOS `xcodebuild` (mode and trip ISO) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (mode and trip ISO) | NOT RUN — no system image / emulator binary on this agent |
| `EncodedPolylineTest` | PASS — 5 tests; Google example, OTP Aurora sample, malformed encoding stays empty, truncation keeps the last published point |
| `OtpGtfsGraphQlTest` (leg geometry) | PASS — 5 tests; query requests `legGeometry { points }`; decoded walk has 5 points; malformed BUS geometry stays empty |
| `:shared:testDebugUnitTest` (leg geometry) | PASS — 58 tests, including geometry decode on a BUS leg and empty WALK geometry |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (leg geometry) | PASS — 53 Android unit tests |
| Compose planner leg geometry | PASS — College Green to Harbour walk and B1 each returned 5 OTP points from `53.3444,-6.2597` to `53.3475,-6.25`; London OD stayed `NO_ROUTE`; OTP UP; live polling off |
| `make smoke-otp` (leg geometry) | PASS — WALK geometryChars 22 and B1 geometryChars 26 |
| `scripts/check-ios-pbxproj.sh` (leg geometry) | PASS — 32 Swift sources including `JourneyItineraryMap.swift` |
| `gitleaks detect --no-git` (leg geometry) | PASS — no leaks |
| iOS `xcodebuild` (leg geometry) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (leg geometry) | NOT RUN — no system image / emulator binary on this agent |
| `GtfsServiceInstantTest` | PASS — 3 tests; Dublin winter/summer offsets and overnight 25:15 roll-forward |
| `DeparturesMergeServiceTest` (ISO timestamps) | PASS — delayed planned `2026-03-16T08:05:00Z` and estimated `2026-03-16T08:08:00Z`; cancelled estimate null |
| `GtfsRtDeparturesIT` (ISO timestamps) | PASS — 5 tests; Trinity delayed planned `2026-03-16T08:06:00Z` and estimated `2026-03-16T08:09:00Z` |
| `:shared:testDebugUnitTest` (ISO timestamps) | PASS — 58 tests, including planned/estimated decode and caption |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (ISO timestamps) | PASS — 53 Android unit tests |
| Compose ISO departure timestamps | PASS — Trinity delayed `plannedDepartureAt` `2026-03-16T08:06:00Z`, `estimatedDepartureAt` `2026-03-16T08:09:00Z`; cancelled estimate null; Harbour `25:15:00` planned `2026-12-20T01:15:00Z`; nearby planned present; OTP UP; live polling off |
| `scripts/check-ios-pbxproj.sh` (ISO timestamps) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` (ISO timestamps) | PASS — no leaks |
| iOS `xcodebuild` (ISO timestamps) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (ISO timestamps) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `DeparturesMergeServiceTest` | PASS — Saturday cancel stays row-level; mixed board freshness `SCHEDULED` |
| `NearbyDeparturesEnricherTest` | PASS — 4 tests; cancelled soonest departure stays attached |
| `GtfsRtDeparturesIT` | PASS — 5 tests; College Green 2026-03-21 board freshness `SCHEDULED` with cancelled `aurora:bus1:sa:out` |
| `:shared:testDebugUnitTest` (cancelled honesty) | PASS — 58 tests, including cancelled nearby and board labels |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (cancelled honesty) | PASS — 53 Android unit tests |
| Compose Saturday cancelled board | PASS — College Green 2026-03-21 board `SCHEDULED`; `aurora:bus1:sa:out` `CANCELLED` at `09:00:00`; owl `23:45:00` `SCHEDULED`; Monday delay still `+180`; nearby still `xx-aurora.transit`; OTP UP; live polling off |
| `scripts/check-ios-pbxproj.sh` (cancelled honesty) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` (cancelled honesty) | PASS — no leaks |
| iOS `xcodebuild` (cancelled honesty) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (cancelled honesty) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `LocationExplanationGateTest` | PASS — first Nearby launch needs the explanation, then it stays recorded |
| `:shared:testDebugUnitTest` (location explanation) | PASS — 58 tests; shared schedule/realtime tests unchanged |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (location explanation) | PASS — 53 Android unit tests |
| Source Nearby explanation copy | PASS — Android and iOS explain optional location before the OS prompt; Search remains available from the tab bar |
| Android Settings preferences copy | PASS — metric units, language-ready English copy, TalkBack / large text / system dark mode |
| `scripts/check-ios-pbxproj.sh` (location explanation) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` (location explanation) | PASS — no leaks |
| iOS `xcodebuild` (location explanation) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (location explanation) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsTimeTest` (padded predicted hours) | PASS — 4 tests; `08:03:00` and `25:15:00` |
| `:shared:testDebugUnitTest` (delay labels) | PASS — 58 tests, including delay decode and board/nearby labels |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (delay labels) | PASS — 52 Android unit tests |
| Compose delayed/cancelled departures | PASS — Trinity 2026-03-16 `aurora:bus1:wd:out` returned `08:09:00`, scheduled `08:06:00`, delay 180, `LIVE_OPERATOR`; College Green 2026-03-21 Saturday trip `CANCELLED`; nearby still `xx-aurora.transit` |
| `scripts/check-ios-pbxproj.sh` (delay labels) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` (delay labels) | PASS — no leaks |
| iOS `xcodebuild` (delay labels) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (delay labels) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:shared:testDebugUnitTest` (viewport bbox) | PASS — 57 tests, including visible-region bbox spec order and oversized-span rejection |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (viewport vehicles) | PASS — 52 Android unit tests, including nearby/live viewport refetch and oversized withhold |
| Compose `GET /v1/vehicles?bbox=` (viewport vehicles) | PASS — College Green viewport returned `aurora:vehicle:1001` `LIVE_OPERATOR`; far bbox empty; span > 5 degrees returned 400; 1 no-GPS entity omitted |
| `scripts/check-ios-pbxproj.sh` (viewport vehicles) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` (viewport vehicles) | PASS — no leaks |
| iOS `xcodebuild` (viewport vehicles) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (viewport vehicles) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| tip ios @ 34f7a39 | PASS (pre-MapLibre SharedSdkHost) |
| tip CI @ 3b30c1d | backend/mobile/security PASS; ios FAIL (brace — fixed on tip) |
| tip ios @ 8df1476 | **PASS** MapLibre xcodebuild (run 49846080054) |
| tip mobile @ d89f1e5 | PASS |
| tip CI @ 87698db | IN FLIGHT (docs/SEC) |
| T6-COV `make coverage-report` | PASS offline (exit 0; networkCalls=0) |
| T6-COV `:registry:test` honesty | PASS |
| Android location unit | PASS (`NearbyViewModelTest` incl. setOrigin) | <!-- pragma: allowlist secret -->
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets | <!-- pragma: allowlist secret -->
| `make test` (loopback + live schedule) | PASS — backend `./gradlew test` + shared/android unit |
| `:androidApp:assembleDebug` | PASS |
| `gitleaks detect` | PASS — no leaks |
| Compose stack rebuild | PASS — readiness UP; Aurora fixture schedule + local GTFS-RT; live one-shot not started | // pragma: allowlist secret
| iOS `xcodebuild` | NOT RUN on Linux — deferred to macOS CI |
| PR #45 CI @ d46f037 | **PASS** backend + mobile + security + **ios** simulator xcodebuild (run 50458088757) |
| `scripts/check-ios-pbxproj.sh` (device search paths) | PASS — 28 Swift sources; iphoneos + iosArm64 paths present |
| iOS device unsigned xcodebuild | NOT RUN on Linux |
| PR #45 CI @ d388f7d | **PASS** backend + mobile + security + **ios** simulator and unsigned device xcodebuild (run 50458873176); staged `iosArm64` to `iphoneos` / `iphoneos26.5` |
| PR #4 CI @ 79ebfa5 | **PASS** backend + mobile + security + **ios** simulator and unsigned device xcodebuild (run 50460715121) |
| LAN :8080 after loopback bind | PASS — listen `::ffff:127.0.0.1:8080`; LAN `172.30.0.2`/`172.17.0.1`/`172.18.0.1` connection refused; loopback health 200 |
| NTA HTTPS reachability (no key) | HTTP 401 from `api.nationaltransport.ie` — egress/DNS/TLS OK; auth not claimed | <!-- pragma: allowlist secret -->
| Compose `api` readiness (this run) | PASS — `curl` readiness UP; PostGIS + schedule + local GTFS-RT |
| iOS Favourites reorder + glass (this tip) | Android compile PASS; `FavouritesRepositoryTest` PASS; `xcodebuild` deferred to macOS CI |
| tip CI @ 3923fa8 | **PASS** backend + mobile + security + **ios** (Favourites reorder + glass; Bash 3.2 stage) |
| tip CI @ d194fb5 | **PASS** backend + mobile + security + **ios** (stage + xcodebuild; Bash 3.2-safe staging) |
| tip mobile+backend @ 0b8c53c | PASS (CI) |
| tip `make test` @ 0b8c53c lineage | PASS (backend + shared + androidApp unit) | <!-- pragma: allowlist secret -->
| `LiveRtOneShotHttpIT` | PASS (loopback NTA-style auth + Aurora GTFS-RT → store) |
| Android Google Maps unit/assemble | PASS (`:androidApp:testDebugUnitTest` + `assembleDebug`) |
| TFI GTFS_All.zip open probe | PASS — streamed under new bounds (`IrelandGtfsPackProbeTest`, 3.7s) |
| TFI GTFS_Realtime.zip PostGIS import | PASS — `IrelandGtfsImportIT` published ie.nta/schedules in 8m27s; default CI skips without `VOYNELO_PROBE_GTFS_ZIP` | <!-- pragma: allowlist secret -->
| Ireland nearby/search after import | PASS — nearby at Busáras returned `ie.nta` stops; search hit `ie.nta`; default API nearby still `xx-aurora.transit` only |
| Default-region nearby/search scope | PASS — `PublishedScheduleScopeIT` falls back to Aurora, then prefers `ie.nta` once that provider is published |
| Import after existing snapshot | PASS — `GtfsImportAfterExistingSnapshotIT` imports a generated 20k stop-time pack after Aurora |
| Backend `./gradlew test` (this change) | PASS — 106 tests, 2 skipped, 0 failures |
| TFI pack import after Aurora snapshot | PASS — `IrelandGtfsImportIT` published `ie.nta` after Aurora in 536s; nearby/search returned only `ie.nta` |
| PR #4 CI @ e5e79be | **PASS** backend + mobile + security + **ios** |
| Mobile schedule honesty unit | PASS — `ScheduleHonestyTest` (5), `NearbyViewModelTest` (9), `SettingsViewModelTest` (4) |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` | PASS |
| `scripts/check-ios-pbxproj.sh` (honesty copy) | PASS — 28 Swift sources; helper lives in existing `ApiEnvironment.swift` |
| Default Compose nearby/search | PASS — College Green nearby and Harbour search still `xx-aurora.transit` only; live NTA still off |
| iOS `xcodebuild` (honesty copy) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| Mobile vehicle feed selection unit | PASS — `RealtimeFeedProbeTest` (2), `VehiclesViewModelTest` (4), `NearbyViewModelTest` (10) |
| Default Compose vehicle feeds | PASS — `ie.nta` vehicle-positions unloaded (`UNKNOWN`); Aurora demo feed `LIVE_OPERATOR` with 1 GPS vehicle |
| iOS `xcodebuild` (vehicle feed selection) | NOT RUN on Linux — deferred to macOS CI |
| `:routing:test` HTTP/1.1 OTP client | PASS — `OpenTripPlannerHttp11Test` posts GraphQL without an h2c upgrade |
| `make stack` + journey plan | PASS — readiness OTP UP; Saturday 09:00Z College Green → Harbour returned WALK and BUS B1; London OD returned `NO_ROUTE`; nearby still `xx-aurora.transit` |
| `gitleaks detect --no-git` | PASS — no leaks |
| Android `:androidApp:assembleDebug` (Plan copy) | PASS |
| iOS `xcodebuild` (Plan copy) | NOT RUN on Linux — deferred to macOS CI |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:routing:test` itinerary times | PASS — GraphQL parse maps OTP start/end, transfers, and route `B1` |
| `JourneyPlanClockTest` + `JourneyRepositoryTest` | PASS — Dublin depart/arrive clocks; new itinerary fields decode |
| `:androidApp:assembleDebug` (planner controls) | PASS |
| Compose plan depart 09:00Z | PASS — WALK and BUS B1 with OTP start/end; arrive-by 09:30Z returned itineraries; London OD `NO_ROUTE` |
| iOS `xcodebuild` (planner controls) | NOT RUN on Linux — deferred to macOS CI |
| `JourneyPlanClockTest` (planner endpoints) | PASS — 6 tests, including stop-to-endpoint and missing-coordinate rejection |
| `:androidApp:assembleDebug` (planner endpoints) | PASS |
| Compose search + plan from published stops | PASS — `GET /v1/search?q=College` and `q=Harbour` returned Aurora stop coordinates; depart 09:00Z with those coordinates returned WALK and BUS B1; London OD returned `NO_ROUTE` |
| `scripts/check-ios-pbxproj.sh` (planner endpoints) | PASS — 28 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (planner endpoints) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (planner endpoints) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:routing:test` OTP leg ids | PASS — GraphQL parse maps route and stop gtfsIds |
| `JourneyDisruptionMatchTest` + `JourneyRepositoryTest` | PASS — canonical alert ids match OTP graph ids; missing ids do not invent a match |
| `:androidApp:assembleDebug` (planner disruptions) | PASS |
| Compose plan + Aurora alerts | PASS — BUS B1 leg returned `aurora:aurora:bus1` / harbour stop ids; harbour-works alert matched; walk-only matched via selected demo stop ids; `ie.nta` alerts stayed `UNKNOWN` with no feed loaded |
| `scripts/check-ios-pbxproj.sh` (planner disruptions) | PASS — 28 Swift sources |
| iOS `xcodebuild` (planner disruptions) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (planner disruptions) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` route directions | PASS — B1 returns published stops and shape points; missing routes stay 404 |
| `ScheduleRepositoryTest` route directions | PASS — old metadata-only JSON still decodes; new payload maps stops and shape |
| `make verify` | PASS — backend `check` 107 tests / 2 skipped / 0 failures; `:androidApp:assembleDebug`; environment check after OTP was stopped for the startup invariant |
| Compose B1/T1 route detail | PASS — B1 weekday College Green → Trinity → Harbour with 5 published shape points; inbound via Museum; Night Owl includes Temple Quay; T1 both directions have 5 shape points |
| `scripts/check-ios-pbxproj.sh` (route geometry) | PASS — 29 Swift sources including `RouteShapeMap.swift` |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (route geometry) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (route geometry) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` trip detail | PASS — owl trip returns 4 stops, Harbour `25:15:00`, published shape; missing trip 404 |
| `ScheduleRepositoryTest` trip detail | PASS — overnight trip JSON maps stop times, shape, and `SCHEDULED` |
| Backend `./gradlew check` (trip detail) | PASS — 108 tests, 0 skipped, 0 failures. Opt-in `IrelandGtfsImportIT` ran because `VOYNELO_PROBE_GTFS_ZIP` is set on this agent | <!-- pragma: allowlist secret -->
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (trip detail) | PASS |
| Compose owl trip detail | PASS — B1 Night Owl, Europe/Dublin, College Green 23:45 / Temple Quay 23:52 / Trinity 24:05 / Harbour 25:15, 5 shape points; missing trip 404 |
| `make smoke` (trip detail) | PASS — trip detail overnight preserved. Smoke recreated the API with OTP disabled; `make stack` restored afterwards |
| `scripts/check-ios-pbxproj.sh` (trip detail) | PASS — 30 Swift sources including `TripDetailScreen.swift` |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (trip detail) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (trip detail) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `RealtimeAliasQueryTest` | PASS — bbox parse, GPS-in-box, preferred-region feed scope, disruptions unavailable vs filtered |
| `GtfsRtDeparturesIT` bbox/disruptions aliases | PASS — College Green bbox returns `aurora:vehicle:1001`; far bbox empty; missing bbox 400; disruptions return harbour `STOP_MOVED`; unmatched tram route returns 0 alerts with `LIVE_OPERATOR` |
| Backend `./gradlew check` (aliases) | PASS — 114 tests, 0 skipped, 0 failures |
| Compose bbox + disruptions | PASS — bbox returned 1 GPS vehicle and omitted 1 no-GPS entity; far bbox empty; missing bbox 400; disruptions returned 1 `STOP_MOVED` alert; live polling off; OTP restored after smoke |
| `make smoke` (aliases) | PASS — bbox vehicles, missing bbox 400, disruptions overnight stack still synthetic Aurora |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (aliases) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (aliases) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (mobile bbox) | PASS — shared 49 / Android 43, 0 failures; `RealtimeRepositoryTest` 5, `NearbyViewModelTest` 10 |
| Compose bbox + disruptions decode | PASS — College Green viewport returned `aurora:vehicle:1001` with GPS; disruptions returned harbour `STOP_MOVED` from labelled Aurora |
| `scripts/check-ios-pbxproj.sh` (mobile bbox) | PASS — 30 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (mobile bbox) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (mobile bbox) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (nearby route filter) | PASS — Android 44 tests / 0 failures; `NearbyMapModelTest` 8 including route filter |
| Compose nearby 800 m bbox | PASS — College Green viewport returned `aurora:vehicle:1001` about 169 m from the demo pin; freshness `LIVE_OPERATOR` |
| `scripts/check-ios-pbxproj.sh` (nearby vehicles) | PASS — 30 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (nearby vehicles) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (nearby vehicles) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `NearbyDeparturesEnricherTest` | PASS — 3 tests: countdown, missing board stays null, overnight 25:15 kept |
| `GtfsScheduleIT` nearby timezone | PASS — College Green nearby includes `Europe/Dublin` |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (nearby departure) | PASS — shared 50 / Android 44, 0 failures |
| Compose nearby next departure | PASS — College Green next is B1 Night Owl 23:45 `SCHEDULED`; Trinity 24:05; Harbour 25:15; Museum Stop has no remaining departure |
| `scripts/check-ios-pbxproj.sh` (nearby departure) | PASS — 30 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (nearby departure) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (nearby departure) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (vehicle route filter) | PASS — Android 44 tests / 0 failures; route filter keeps matching GPS rows and drops unrouted rows |
| `scripts/check-ios-pbxproj.sh` (vehicle route filter) | PASS — 30 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (vehicle route filter) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (vehicle route filter) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` stop detail | PASS — 7 tests / 0 failures; College Green returns published fields and serving routes; missing stop 404 |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (stop detail) | PASS — shared 52 / Android 44, 0 failures |
| Compose stop detail | PASS — College Green returns B1 and T1, `stopCode` null, no platform field; missing stop 404; departures path still 200 |
| `scripts/check-ios-pbxproj.sh` (stop detail) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (stop detail) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (stop detail) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (destination favourites) | PASS — shared 53 / Android 44, 0 failures; destination reorder and remove covered in `FavouritesRepositoryTest` |
| `scripts/check-ios-pbxproj.sh` (destination favourites) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (destination favourites) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (destination favourites) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (cached departure timestamps) | PASS — shared 56 / Android 48, 0 failures; `CachedScheduleTimestampTest` 3, `DeparturesViewModelTest` 4 |
| Compose College Green departures | PASS — HTTP 200, service date 2026-12-19, timezone Europe/Dublin, freshness SCHEDULED |
| `scripts/check-ios-pbxproj.sh` (cached departure timestamps) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (cached departure timestamps) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (cached departure timestamps) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |
| `GtfsScheduleIT` + `MigrationIT` (platform codes) | PASS — 7 schedule tests / 0 failures; College Green `platformCode` CG1; Harbour platform null; Flyway `platform_code` column present |
| Compose platform codes | PASS — Flyway applied V5; College Green nearby/stop detail returned `CG1`; Harbour and other Aurora stops stayed null |
| `:shared:testDebugUnitTest` `:androidApp:testDebugUnitTest` `:androidApp:assembleDebug` (platform codes) | PASS — shared 56 / Android 48, 0 failures |
| `scripts/check-ios-pbxproj.sh` (platform codes) | PASS — 31 Swift sources |
| `gitleaks detect --no-git` | PASS — no leaks |
| iOS `xcodebuild` (platform codes) | NOT RUN on Linux — deferred to macOS CI |
| Android emulator UI (platform codes) | NOT RUN — no system image / emulator binary on this agent |
| Live NTA auth | NOT VERIFIED — `NTA_API_KEY` unset in agent shell / Cloud Agent Secrets |

## Human blockers

1. NTA credentials + licence/`verify-before-publication`
2. Google Maps Android key (debug SHA-1) for local map preview; iOS uses Apple Maps
3. No merge to main / deploy / store publish without approval

## T5-IOS-OFFLINE (this branch / #42)

- Rebased onto tip `5a8046c` (preserves NearbyStopsScreen brace fix; includes T6-COV #39)
- iOS Nearby + Departures load via SharedSdk `ScheduleService` / `ScheduleIosFacade` JSON envelope
- Surfaces `ScheduleDataSource` NETWORK / CACHE / STALE with banners matching Android nearby copy
- Board/row observation freshness STALE/CANCELLED still via existing `StaleBannerView` (no invented GPS/ETAs) <!-- pragma: allowlist secret -->
- Nearby map/list UX and a11y headings preserved on tip via Apple Maps (MapLibre historical #37 superseded by ADR 0015)
- Shared unit test: `ScheduleFetchJsonTest` (Linux JVM)
- `scripts/check-ios-pbxproj.sh` PASS (28 Swift sources incl. LiquidGlass); `xcodebuild` NOT RUN on Linux

- T7-QA-MAP stood down — serial gates PASS; no duplicate docs PR

## Next

1. Live Ireland validation: put `NTA_API_KEY` in **Cloud Agent Secrets** (App Secrets do not inject into agent shells), then `make nta-dry-run` / one-shot <!-- pragma: allowlist secret -->
2. Published provider attribution, licence-status tokens, and freshness tokens stay as published. Planner date and clock validation map onto English catalog strings.
3. Ireland OTP graph remains out of scope until a licensed OSM extract and schedule graph are validated; local plans stay on the Aurora demo graph. Overnight Aurora plans can stay walk-only when OTP filters a slower Night Owl ride.
4. Hold merge to main / deploy until human approval
