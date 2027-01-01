# Changelog

This file records the externally visible changes in each version of UM RainPath (v2.0 onwards). The full record of the early SewageTrace versions (v1.0–v1.2) is archived in
[docs/SewageTrace-History.md](docs/SewageTrace-History.md). The APK and source package of the current version are available under
[Releases](https://github.com/demons00041-bit/UM-RainPath/releases).

---

## v2.1.0 — 2026-12-28 (versionName `2.1-demo`, versionCode 5)

Fixes for defects found during NFR measurement + first AI performance evaluation + SDG target narrowed to 13.3.

### 1. NFR-1: Cloud calls now use a single end-to-end deadline (20 s)

- `ai/CloudClassifier.kt`: `analyze()` takes one `deadlineMs` on entry (`TOTAL_BUDGET_MS = 20 000 − 500 ms` scheduling margin);
  connecting, reading response headers and reading the response body share the same wall clock. Any timeout throws `CloudException("timeout")`, and the upper layer falls back to the on-device engine.
- Instrumented test `Nfr1DeadlineTest`: a staged slow response (headers returned immediately, first byte after 10 s, then a further 14 s stall) was run 10 times.
  Measured result: **10/10 fell back within 20 s**, median 19 506 ms, maximum 19 517 ms, all with reason `timeout`.
  Evidence: `docs/test-evidence/timing/slow-response-v21.csv` (the v2.0 `slow-response.csv` is kept as the pre-fix comparison).
- JVM unit test `CloudDeadlineTest` asserts that the budget constants match the NFR-1 limit.

### 2. NFR-2: Location precision now actually applies to stored coordinates

- Added `data/CoarseLocation.kt`: `normalizePrecision()` (12 → 50) and `round()` (snaps latitude/longitude to the cell centre of a grid of the selected size in metres;
  the longitude step is computed from the already rounded latitude, which guarantees idempotence: `round(round(x)) == round(x)`).
- `data/ReportFlow.kt` (`submit`/`submitDraft`) and `data/MarkerService.kt` (`create`) call it before writing to the database,
  so the stored coordinates are the coarse-grid coordinates. The de-duplication distance threshold in `TicketService` is still computed from real coordinate differences and is not affected.
- Instrumented test `Nfr2PrecisionTest`: measured displacement for the three levels is 50 m → 10.1 m, 500 m → 188.4 m, 1000 m → 206.7 m
  (all within one cell diagonal), and the test verifies that coordinates stored through the submission path are indeed snapped.
  Evidence: `docs/test-evidence/privacy/precision_test.csv`.

### 3. AI performance evaluation (first run)

- Added `scripts/fetch_ai_eval_images.py` (fetches CC-licensed images through the Openverse API and records author/licence/source page for each one) and
  `scripts/normalize_ai_eval_images.py` (resizes to ≤1024 px, applies uniform HEX naming, rebuilds `manifest.json` and `CREDITS.md`).
- Samples: 36 rainy-city images (flood 6 / heavy_rain 5 / wet_road 8 / dry 10 / night 3 / non_road 4),
  packaged with the test APK in `app/src/androidTest/assets/eval/`.
- `AiPerfEvaluationTest` now outputs both `ai_perf_log.csv` (with a new `outcome` column) and `ai_perf_summary.json`
  (sample count, strict pass count, expected → predicted confusion matrix); it no longer asserts an accuracy threshold.
- Results: [docs/AI-Performance.md](docs/AI-Performance.md). **The on-device rule engine's strict grade match is 5/36 = 13.9%**
  (among the 29 P-graded samples: 5/29 = 17.2%; within ±1 grade: 19/29 = 65.5%; mean absolute error 1.24 grades).
  Of the 36 images, 23 were graded P3/P4 and 0 triggered low-confidence or non-road blocking. The report states explicitly that this is an architectural mismatch caused by
  reusing early rule-engine weights for rainy-season path conditions, and that no tuning was done on this sample set.

### 4. SDG target narrowed to 13.3

- The README keeps **SDG 13 — Target 13.3** as the only official alignment target and no longer lists 13.1.

### 5. Screenshots and documentation

- Added `v21_*` to `screenshots/` (sign-in consent page, path forecast home, report page, community leaderboard, task feedback and profile page, in English).
- Added a v2.1 re-test block and an "after fix" conclusion row to `docs/Non-Functional-Testing.md`; the original v2.0 evidence is kept in full.
- Updated the build/test commands in `README.md` to 43 JVM unit tests and added the AI evaluation link.

---

## v2.0.0 — 2026-12-26 (versionName `2.0-demo`, versionCode 4)

This version establishes the project theme as **"SDG 13 UM Rainy-Season Path Passability Forecast and Mutual-Aid App (UM RainPath / 马大雨行)"** (the early theme is archived in [docs/SewageTrace-History.md](docs/SewageTrace-History.md)). The underlying UM authentication (including real Google OAuth), MapLibre 2D/3D vector map, Room persistence, dual-engine visual recognition and reverse-proxy gateway are retained, and the following refactoring and new features were completed in stages:

### 1. Domain model upgrade and Room v3 database

- Switched the severity codes from `R0–R4` to the path obstruction grades **`P0–P4`** (the underlying enum names are kept for compatibility with historical mappings; the new `SeverityLevel.parseCode()` accepts both `P0–P4` and `R0–R4`).
- Added weather and road-network domain models: `WeatherCondition`, `ForecastHorizon`, `WeatherSnapshot`, `RoutePreference`, `CampusZone`, `CampusSegment`, `SegmentForecast`, `RouteRecommendation`.
- Extended `User` / `UserEntity` and `LeaderRow` with `avatarPath`, `avatarPreset`, `campusZone` and `routePreference`; upgraded the Room database to **version 3**.

### 2. Weather-driven passability forecast and real OSM mud-avoiding/covered road network

- Added `data/WeatherService.kt`: the key-free public weather interface **Open-Meteo** is enabled by default (fetching current, +1h and +3h rainfall and probability at the UM main campus coordinates `3.1209, 101.6538`). The map page **syncs automatically every minute**, and a one-tap **"⛈ Heavy Rain Test"** demo scenario at the top makes it easy to show mud/ponding alerts and covered detours on dry days.
- Added `data/OsmRoadService.kt` and `data/UmOsmWaypoints.kt`: integrated OpenStreetMap walking-route interfaces (`routing.openstreetmap.de` / `router.project-osrm.org`). The 7 campus zones are aligned with real OSM coordinates, and the 10 campus segments and recommended routes are rendered with multiple nodes along the real curved roads (10–31 vertices; they also follow the basemap when offline).
- Added `data/PassabilityEngine.kt`: computes the P0–P4 obstruction index in real time as `40% weather and rainfall + 35% crowdsourced reports within 72h/320m (time decay + multi-user corroboration) + 25% inherent segment risk` (rainfall factor multiplied by 0.30 on covered walkways), and implements Dijkstra-based `recommendRoute()` for mud-avoiding/covered route planning.

### 3. UM campus facilities, demo path conditions and dual-engine AI adaptation

- Refactored `AgencyType` and `DemoRepo` / `agencies.json`: focused on UM campus maintenance units (JPPHB, UM Security `03-7967-7070`, Residential College Management Office), 3 covered-walkway hubs, 2 sheltered UM shuttle stops, flood-prone drainage monitoring points and DBKL municipal emergency response. Preloaded 7 UM rainy-season path reports (keeping 2 nearby reports within 72h so that the 3-person corroboration escalation can be demonstrated).
- Upgraded the `CloudClassifier` prompt and `OnDeviceClassifier` (`rain-rule-2.0.0`) to recognise mud, ponding, blocked drains, fallen trees and moss on paths; updated the 7 demo scenes in `DemoPhotoFactory` to perspective composites of rainy walkways with simulated telemetry for rainfall, water depth and mud coverage.

### 4. Rebranding, map as default home and rainy-day interaction upgrades

- Renamed the brand to **UM RainPath** (Chinese name: **马大雨行**); kept the package name `com.umrainpath.app` so the Google OAuth SHA-1 is not affected.
- Reordered the bottom navigation bar and made the **path forecast map (Forecast)** the default home after sign-in.
- Added to the map page: a weather and passability forecast bar at the top (Live UM refresh, dry/light/moderate/heavy rain scenarios, Now/+1h/+3h forecasts, clear/caution/avoid summary), dynamic MapLibre P0–P4 segment lines with a recommended-route highlight layer, a **rainy-day mud-avoiding/covered route planner** dialog, and a bottom switch between two views, "Segment forecast / Shelters and units".
- Retired the old booking and standards pages, which were unrelated to rainy-season passability, and replaced them with the **"UM Rain Safety & Emergency Guide"**.
- Completed the full migration of English and Chinese strings (`values/strings.xml` and `values-zh/strings.xml`, **729 entries** each, aligned exactly 1:1, 0 missing, 0 duplicated).

### 5. Custom avatars and personal rainy-day travel preferences

- Added `data/AvatarStore.kt` and a reusable `UserAvatar` component: users can pick an image from the gallery, take a photo with the camera (automatically centre-cropped to a 256×256 JPEG and stored in the app's private directory), choose one of 6 preset badges themed on the UM rainy season, or restore the default initial-letter avatar with one tap. The avatar is shown on both the profile page and the community contribution leaderboard.
- Added to the profile page: a nickname dialog, **UM home campus zone** selection (FSKTM / KK12 / KK5 / Library / Science / Engineering / Tasik Varsiti), a **default rainy-day travel preference** (covered walkways first / avoid mud and flooding first / balanced travel time) and a **heavy-rain mud alert** switch (linked to the heavy-rain alert highlight at the top of the map).

### 6. NFR and AI evaluation alignment fixes (2026-12-27)

- **NFR-1 cloud timeout tightened**: `CloudClassifier` uses connect 8 s + read 12 s; the total timeout budget is strictly kept within **≤20 s**, after which the app must fall back to the device and show the reason.
- **Real-photo quality blocking and gallery validation**: `OnDeviceClassifier` now detects low confidence in real photos that are out of focus, extremely dark at night or overexposed (automatically downgraded to `LOW`, which blocks reporting); `CameraCapture.copyFromUri` likewise rejects invalid images of `≤1 KB`.
- **AI performance evaluation log**: Added `ai/EvalLogger.kt`; each recognition automatically appends one record to `files/eval/ai_eval_log.csv` in the app's private directory (purely local, zero upload), making it easy to batch-export the confusion matrix and latency.
- **Details and privacy**: Removed leftover old-brand actor names from `TicketService` logs; `RankService` now actually hides the nickname and custom avatar for anonymous leaderboard display (localised as `Anonymous commuter` in English and its equivalent in Chinese); the demo sign-in entry in `AuthScreen` now also checks that the terms have been ticked.

### Verification record (2026-12-27)

- `./gradlew :app:testDebugUnitTest`: **all 40 unit tests passed** (`MarkerAndCampusTest`, `PersistenceMappingTest`, `BugFixesTest`, `PassabilityEngineTest`).
- `./gradlew :app:assembleDebug`: **BUILD SUCCESSFUL**, producing an installable Debug APK (`versionName = 2.0-demo`, `versionCode = 4`).
