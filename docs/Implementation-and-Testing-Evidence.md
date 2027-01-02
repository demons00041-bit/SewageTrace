# UM RainPath — Implementation and Testing Evidence

**WIA2007 Mobile Application Development · Group Project · SDG 13 Target 13.3**
Baseline: `v2.1-demo` (versionCode 5) · package `com.umrainpath.app` · `master`

> This document is the submission-ready index and summary of implementation and test evidence. Primary evidence remains in the repository: [Functional-Requirements.md](Functional-Requirements.md), [Non-Functional-Testing.md](Non-Functional-Testing.md), [AI-Performance.md](AI-Performance.md), [test-evidence/README.md](test-evidence/README.md), raw CSV/JSON under `docs/test-evidence/`, and screenshots under `screenshots/`.

---

## 1. Test baseline

| Item | Value |
| --- | --- |
| App under test | UM RainPath `2.1-demo`, versionCode 5, package `com.umrainpath.app`, launcher `.ui.MainActivity` |
| Source | GitHub `demons00041-bit/UM-RainPath` (`master`, repository content after cleanup commit `2a2dead`; new docs commit follows) |
| NFR / AI test environment | Android 17 (API 37), Medium Phone emulator, 1080 × 2400 / 420 dpi, 4 vCPU / 4 GB, JBR 25.0.3, Gradle 9.6.0, SDK 37.0, Build-Tools 36.0.0 |
| NFR test dates | 27 December 2026 (v2.0-demo, versionCode 4, source `60a8d83`); v2.1 re-measurement 28 December 2026 |
| AI evaluation date | 28 December 2026, `2.1-demo` (versionCode 5) |
| Nature of data | Bundled demo accounts/incidents, app-generated or CC-licensed rainy-city photos, fixed UM coordinates — no student photos or production AI service |

---

## 2. Collaborative development environment and coding conventions

### 2.1 Environment

- **VCS / collaboration**: Git + GitHub repository `demons00041-bit/UM-RainPath`; work is merged through pull requests referenced in the changelog (PR #1–#13), with versioned GitHub Releases (`v2.0`, `v2.1`) and a `master` branch. Multiple contributor accounts have commits in the repository history.
- **IDE / build**: Android Studio (Narwhal+), Gradle Kotlin DSL, Android Gradle Plugin 9.4.1, Gradle 9.6.0 wrapper, JDK 17/21, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 26`.
- **Languages**: Kotlin + Jetpack Compose (Material 3) for Android; JavaScript (Node.js, zero npm dependencies) for the optional cloud-AI reverse-proxy gateway; Python helper scripts for evaluation-image fetching/normalisation.
- **No proprietary dependencies**: MapLibre/OpenFreeMap/OpenStreetMap for maps, Open-Meteo for weather, Openverse for CC-licensed evaluation images.

### 2.2 Architecture and coding conventions

- Package-by-responsibility layout: `ai/` (classification), `data/` (services/repositories), `data/db/` (Room), `model/` (domain), `ui/` (screens, components, theme, navigation).
- Single-Activity Compose app: `AppViewModel` is the single state holder; `DemoRepo` is a singleton repository; no Fragments, Navigation Component or DI framework.
- Kotlin data classes/enums for immutable models; sealed `Screen` class for global routes; `Enum` persisted by name (not ordinal).
- All user-visible strings come from `values/strings.xml` (English) and `values-zh/strings.xml` (Chinese), maintained 1:1; ticket logs store resource names, not compiled IDs, so old logs re-render in the selected language.
- Deterministic rules are isolated in testable objects (`PassabilityEngine`, `ReportFlow`, `TicketService`, `CoarseLocation`); network/AI classes are thin and return a unified `AnalysisResult`.
- No real third-party API key in APK: gateway mode stores only a `st:` device token encrypted with Android Keystore AES-GCM; real key stays in `gateway/.env` on the server.
- Graceful degradation is a design rule: Auto mode always falls back to the local engine and reports why; Cloud-only errors are explicit; low-confidence/non-road results never create tickets.

### 2.3 Repository layout

```text
README.md / CHANGELOG.md             project overview and v2.0–v2.1 history
docs/                                requirements, design, testing evidence, AI evaluation, references
docs/test-evidence/                  raw CSVs/JSON and screenshots for NFR and AI evaluation
screenshots/                         v2.1 emulator screenshots (v21_*)
scripts/                             evaluation image fetch/normalise helpers
gateway/                             Node.js reverse-proxy gateway + its self-tests
UM-RainPath/                         Android project (Kotlin + Compose)
```

---

## 3. Representative source-code segments

Paths are relative to `UM-RainPath/app/src/main/java/com/umrainpath/app/`.

### 3.1 Weather + reports + segment-risk fusion and covered-walkway reduction

`data/PassabilityEngine.kt` (lines 152–183):

```kotlin
fun evaluate(
    segment: CampusSegment,
    weather: WeatherSnapshot,
    reports: List<Report>,
    now: Long = System.currentTimeMillis()
): SegmentForecast {
    val rawWeather = weatherFactor(weather)
    val effectiveWeather = if (segment.hasCoveredWalkway) rawWeather * 0.30 else rawWeather

    val nearby = reports.filter { r ->
        r.status != ReportStatus.DRAFT &&
            r.status != ReportStatus.REJECTED &&
            now - r.createdAt in 0L..(WINDOW_HOURS.toLong() * HOUR_MS) &&
            minDistanceToSegment(r.lat, r.lng, segment) <= NEARBY_RADIUS_M
    }
    val reportScore = reportFactor(nearby, now)
    val intrinsic = if (weather.rainMmPerHour < 0.4 && nearby.isEmpty()) {
        segment.intrinsicRisk * 0.25
    } else {
        segment.intrinsicRisk.toDouble()
    }

    val total = (0.40 * effectiveWeather + 0.35 * reportScore + 0.25 * intrinsic)
        .roundToInt()
        .coerceIn(0, 100)
    return SegmentForecast(
        segment = segment,
        index = total,
        level = SeverityLevel.of(total),
        nearbyReportCount = nearby.size
    )
}
```

This is FR1.2: 40% weather, 35% nearby valid reports (72 h window, ≤320 m), 25% intrinsic risk; covered walkways cut the weather term to 30%; dry conditions with no nearby reports damp intrinsic risk to 0.25 to reduce false alarms.

### 3.2 AI engine routing and graceful fallback

`ai/AutoClassifier.kt` (lines 47–83):

```kotlin
val cloudOnly = mode == Settings.AI_CLOUD
val wantCloud = cloudOnly || (mode == Settings.AI_AUTO && configured)

if (!wantCloud || !configured) {
    val reason = when {
        mode == Settings.AI_LOCAL -> "forced_local"
        key.isBlank() -> "no_key"
        proxy && gateway.isBlank() -> "no_gateway"
        else -> "no_key"
    }
    if (cloudOnly) throw CloudException(reason, reason)
    return EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = reason)
}
if (!NetworkState.online()) {
    if (cloudOnly) throw CloudException("no_network", "network unavailable")
    return EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = "no_network")
}

return try {
    val r = if (proxy) {
        CloudClassifier(
            apiKey = key,
            model = Settings.cloudModel,
            baseUrl = gateway,
            proxyMode = true
        ).analyze(photoPath)
    } else {
        CloudClassifier(key).analyze(photoPath)
    }
    EngineOutcome(r, usedCloud = true, fallback = null)
} catch (e: CloudException) {
    if (cloudOnly) throw e
    EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = e.reason)
} catch (e: Exception) {
    if (cloudOnly) throw CloudException("io", e.message ?: "network error")
    EngineOutcome(local.analyze(photoPath), usedCloud = false, fallback = "io")
}
```

This implements FR2.1 and NFR-1: Auto/Local/Cloud selection, gateway-token path, no silent failure in Cloud-only, and explicit fallback reason in Auto/Local.

### 3.3 Single end-to-end cloud deadline (NFR-1)

`ai/CloudClassifier.kt` (companion constants, lines 396–406):

```kotlin
/** NFR-1 total cloud timeout budget ≤20s (connect 8s + read 12s, all bound by one deadline) */
const val CONNECT_TIMEOUT_SECONDS = 8
const val DEFAULT_READ_TIMEOUT_SECONDS = 12
const val TOTAL_BUDGET_SECONDS = 20
// Keep a 500 ms margin for watchdog disconnect, exception propagation and thread scheduling
private const val SAFETY_MARGIN_MS = 500L
const val TOTAL_BUDGET_MS = TOTAL_BUDGET_SECONDS * 1000L - SAFETY_MARGIN_MS
```

`analyze()` computes `val deadlineMs = t0 + totalBudgetMs` once and passes it to `post(body, deadlineMs)`; the same absolute deadline governs connect, header and body reads (a watchdog closes the connection at the deadline). Measured result: 10/10 staged slow responses fell back within 20 s (see §6).

### 3.4 Location precision applied before persistence (NFR-2)

`data/CoarseLocation.kt` (lines 27–38):

```kotlin
/** Snaps coordinates to the centre of a grid of about [precision] metres (floor to the cell, then take its centre; always returns a cell centre) */
fun round(lat: Double, lng: Double, precision: Int): Pair<Double, Double> {
    val p = normalizePrecision(precision)
    if (p <= 0) return lat to lng
    val latStep = p / METERS_PER_DEGREE
    val rLat = (kotlin.math.floor(lat / latStep) + 0.5) * latStep
    // Longitude step uses the already rounded latitude, so round(round(x)) == round(x) (idempotent)
    val lngStep = p / (METERS_PER_DEGREE * cos(Math.toRadians(rLat)).coerceAtLeast(0.1))
    val rLng = (kotlin.math.floor(lng / lngStep) + 0.5) * lngStep
    return rLat to rLng
}
```

`ReportFlow.submit` and `MarkerService` call this before writing to Room; instrumented test `Nfr2PrecisionTest` measured shifts of 10.1 m / 188.4 m / 206.7 m for 50 m / 500 m / 1 km grids.

### 3.5 Human confirmation and "more severe wins"

`data/ReportFlow.kt` (line 85):

```kotlin
val effective = SeverityLevel.moreSevere(analysis.level, manualLevel)
```

Combined with the mandatory manual grade and the low-confidence/non-road block in the same flow, this implements FR2.2.

---

## 4. UI screenshots (v2.1 emulator, English)

All screenshots are in [`screenshots/`](../screenshots) and were captured on the v2.1 build.

| File | Screen / evidence |
| --- | --- |
| [v21_auth_en.png](../screenshots/v21_auth_en.png) | Sign-in screen (consent notice, Google/email/demo entry) |
| [v21_auth_consent_en.png](../screenshots/v21_auth_consent_en.png) | Consent required before entry |
| [v21_forecast_en.png](../screenshots/v21_forecast_en.png) | Default Forecast map with live weather bar, grade/facility filters, P-level route lines and Road Forecast (10) bottom sheet |
| [v21_report_en.png](../screenshots/v21_report_en.png) | Report flow (photo, note, manual P-level, submit) |
| [v21_community_en.png](../screenshots/v21_community_en.png) | Community tab |
| [v21_leaderboard_en.png](../screenshots/v21_leaderboard_en.png) | Contribution leaderboard |
| [v21_clearance_feed_en.png](../screenshots/v21_clearance_feed_en.png) | Clearance / ticket activity feed |
| [v21_profile_en.png](../screenshots/v21_profile_en.png) | Profile, avatar and settings |

---

## 5. Functional testing evidence

### 5.1 Automated JVM unit tests — 51 tests, 6 files

Command: `./gradlew :app:testDebugUnitTest` (from the inner `UM-RainPath/` project). The repository reports **51 tests passing** (CHANGELOG v2.1; README build section). Source counts of `@Test`:

| Test file (`app/src/test/java/com/umrainpath/app/`) | Tests | Main focus |
| --- | ---: | --- |
| `BugFixesTest.kt` | 14 | Regression fixes across evidence, saved items, auth/Google configuration, leaderboard and UI logic |
| `CloudDeadlineTest.kt` | 2 | NFR-1 budget constants and deadline boundaries |
| `MarkerAndCampusTest.kt` | 11 | Marker handling, campus boundary and agency assignment |
| `PassabilityEngineTest.kt` | 7 | FR1.x fusion scoring, route time/coverage and shelter weighting |
| `PersistenceMappingTest.kt` | 9 | Room entity ↔ domain mapping, including user preferences and saved items |
| `ReportingRulesTest.kt` | 8 | FR2.x/FR3.x reporting, severity, duplicate limits and escalation rules |
| **Total** | **51** | |

### 5.2 Instrumented (androidTest) tests — 3 files

| Test | Role |
| --- | --- |
| `AiPerfEvaluationTest.kt` | Runs the real local classifier on 36 labelled CC-licensed images, writes `ai_perf_log.csv` and `ai_perf_summary.json` (see §7) |
| `Nfr1DeadlineTest.kt` | Repeats the staged slow-response scenario 10 times; asserts ≤20 s and `timeout` fallback |
| `Nfr2PrecisionTest.kt` | Writes one report per precision and checks stored coordinate shift against the selected grid |

### 5.3 User testing with UM students (archived report)

Source: [UM-RainPath-9-User-Testing-Report.docx](test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx) (English translation; the Chinese original is archived in the same folder, `docs/test-evidence/user-testing/`). It reports a structured test with **9 non-team UM students** (UG/PG, local and international, residential-college and faculty scenarios) on `v2.1-demo` (versionCode 5), each following sign-in, forecast/route, photo report, map/ticket, community and settings flows.

| Item | Reported result |
| --- | --- |
| Functional checks | **14 of 15 FRs passed via UI testing**; FR4.3 (recheck/dispute) was verified by code/document review |
| Overall satisfaction | Mean **4.6 / 5** across 9 respondents |
| Positives noted | Colour-coded P-levels are easy to read at a glance; explainable AI result with engine/fallback label; duplicate-report dialog with retry time and "view existing report"; consent gate and anonymity/precision controls |
| Issues / suggestions | (1) Local rule engine is uncalibrated for road rain photos; (2) `Safe Route` preferences (Covered / Avoid mud / Balanced) produced the same result for the same FSKTM→Library pair; (3) manual P-level selector needed scrolling on the confirmation screen and the AI-suggestion label was easy to tap by mistake; (4) "86/100" obstruction index can be misread as an official measurement; (5) anonymous/self rows in the leaderboard can look like duplicate identities |

> **Reporting note:** the team confirmed that the nine-user testing is real and that participant consent has been obtained; the original report is archived in this repository. The numbers above are reproduced as recorded in that report; they were not re-run during this documentation pass. Attach the original report as an appendix when quoting it in the assessed report.

### 5.4 Functional verification highlights

- 15 FRs are specified in [Functional-Requirements.md](Functional-Requirements.md) / [Requirements-Specification.md](Requirements-Specification.md); implementation and test mapping is in §5 of the Requirements Specification.
- Core rule logic (`PassabilityEngine`, `ReportFlow`, `CoarseLocation`, `TicketService`, `CloudClassifier` deadline) is covered by the 51 JVM tests.
- UI-level checks of the 15 FRs are recorded in the 9-user report (§5.3), with the caveats listed there.

---

## 6. Non-functional testing evidence

Primary source: [Non-Functional-Testing.md](Non-Functional-Testing.md); raw data links below.

### 6.1 NFR-1 Performance and offline operation

Ten consecutive observations per series on one isolated emulator; nearest-rank P95 = max at this sample size.

| Check | Limit | Median | P95 | Within limit | Evidence |
| --- | ---: | ---: | ---: | ---: | --- |
| Cold process start (restored demo session) | 3 s | 0.850 s | 0.865 s | 10/10 | [timing/startup.csv](test-evidence/timing/startup.csv) |
| First Forecast frame with filters/markers | 3 s | 2.387 s | 2.682 s | 10/10 | [timing/startup.csv](test-evidence/timing/startup.csv) |
| Local recognition, Capture tap → visible score | 5 s | 0.758 s | 0.866 s | 10/10 | [timing/local-ui.csv](test-evidence/timing/local-ui.csv) |
| Auto fallback, unreachable receiver | 20 s | 8.034 s | 8.069 s | 10/10 | [timing/connect-timeout.csv](test-evidence/timing/connect-timeout.csv) |
| Auto fallback, receiver silent after request | 20 s | 12.030 s | 12.070 s | 10/10 | [timing/read-timeout.csv](test-evidence/timing/read-timeout.csv) |
| Auto fallback, staged late response — v2.0 | 20 s | 22.125 s | 22.150 s | **0/10 (failed)** | [timing/slow-response.csv](test-evidence/timing/slow-response.csv) |
| Auto fallback, staged late response — **v2.1 fixed** | 20 s | **19.506 s** | **19.517 s** | **10/10** | [timing/slow-response-v21.csv](test-evidence/timing/slow-response-v21.csv) |

- **Defect found in v2.0**: separate 8 s connect / 12 s read timeouts did not bound one wall clock; a response that sent headers immediately, first byte after 10 s and last byte 14 s later caused ~22 s total before fallback.
- **v2.1 fix**: single `deadlineMs` computed at the start of `CloudClassifier.analyze()` and shared by connect, header and body reads (watchdog disconnects at deadline); `Nfr1DeadlineTest` repeats the scenario 10 times and asserts ≤20 s and `timeout`.
- **Airplane mode** (after one prior online map load): predicted 10 segments from local geometry; switching to Heavy Rain Test changed "avoid" from 0 to 4; planner returned a covered FSKTM→Library route (2 segments, 19 min, worst P2); camera and demo scene produced local results with reason `no_network`. Evidence: `test-evidence/privacy/device-state.txt`, `test-evidence/performance/*.png`, `fallback-log.csv`.
- **Verdict**: NFR-1 passed on all measured checks in v2.1. Offline/startup runs were not re-taken in v2.1 (v2.0 numbers apply); first-ever offline launch without cached tiles is unverified.

### 6.2 NFR-2 Privacy and explicit consent

| Check | Finding (v2.1) | Evidence |
| --- | --- | --- |
| Local mode with connectivity + test gateway | Ten classifications → **0 image POSTs**, zero additional bytes transmitted by the app UID; capture contains only control pings/replies | [privacy/uid-traffic.csv](test-evidence/privacy/uid-traffic.csv), [packet-summary.csv](test-evidence/privacy/packet-summary.csv), [traffic.png](test-evidence/privacy/traffic.png) |
| Image upload in Auto mode | Ten decoded JPEGs at 540 × 720 px (<1280 px long edge); no EXIF fields; listed identifier checks (demo user ID, display name, UM email suffixes, campus-centre coordinate strings) had no matches | [privacy/image-requests.csv](test-evidence/privacy/image-requests.csv) |
| Weather / route coordinates | Fixed UM coordinates 3.1209, 101.6538 for weather; routing endpoints used the ten fixed campus waypoint sets. Native map-tile requests were outside this check | [privacy/service-urls.csv](test-evidence/privacy/service-urls.csv) |
| Location precision | 50 m / 500 m / 1 km selectable and persisted across restart; v2.1 applies the grid before persistence: measured shifts **10.1 m / 188.4 m / 206.7 m** | [privacy/precision_test.csv](test-evidence/privacy/precision_test.csv), [precision-50.png](test-evidence/privacy/precision-50.png), [precision-500.png](test-evidence/privacy/precision-500.png), [precision-1000.png](test-evidence/privacy/precision-1000.png) |
| Runtime permissions | Camera requested and worked with one-time grant; denying location left GPS off and both location permissions denied | [camera-permission.png](test-evidence/privacy/camera-permission.png), [location-permission.png](test-evidence/privacy/location-permission.png), [location-denied.png](test-evidence/privacy/location-denied.png) |
| Consent before entry | Google and demo entry blocked with unchecked notice, allowed after acceptance; password login and registration consent guards are **code-reviewed only** (no rendered screenshot in the run) | [consent-google.png](test-evidence/privacy/consent-google.png), [consent-demo.png](test-evidence/privacy/consent-demo.png) |
| Anonymous leaderboard | Demo account row changed from nickname+umbrella avatar to "Anonymous commuter (You)" with question-mark avatar; preference survived restart | [board-before.png](test-evidence/privacy/board-before.png), [board-after.png](test-evidence/privacy/board-after.png), [restart-settings.png](test-evidence/privacy/restart-settings.png) |

**Verdict**: NFR-2 passed for the tested paths (upload with one generated fixture, consent for Google/demo, precision snapping, anonymous board). **Update (31 Dec 2026):** password-registration and password-login consent guards were exercised in the UI in the supplemental run — unchecked consent is blocked for both and checked consent succeeds ([UI test record](test-evidence/v21-supplemental/ui/UI-Test-Record.md)); the earlier code-review-only gap is closed. The upload check still cannot exclude identifying details visible in other photos.

---

## 7. AI performance evaluation evidence

Primary source: [AI-Performance.md](AI-Performance.md). Raw results: [ai_perf_log.csv](test-evidence/ai-eval/ai_perf_log.csv) · [ai_perf_summary.json](test-evidence/ai-eval/ai_perf_summary.json). All numbers below are from the repository's v2.1 evaluation (28 December 2026), matching the raw JSON (`samples: 36`, `passed_strict: 5`).

### 7.1 Dataset and method

- **36 CC-licensed rainy-city photos** fetched from the Openverse API; per-image title/author/licence/source in `UM-RainPath/app/src/androidTest/assets/eval/CREDITS.md` and `manifest.json`.
- Groups: flood 6 (expected P4), heavy_rain 5 (P2), wet_road 8 (P2), dry 10 (P0), night 3 (LOW confidence → blocked), non_road 4 (blocked). Selection curated (46 fetched, 10 dropped after visual review); licence filter CC0 / CC BY / CC BY-SA / PDM.
- `AiPerfEvaluationTest` calls the **real local `OnDeviceClassifier`** twice per image (first call warm-up, second measured) and writes one CSV row; only asserts 36 rows are emitted (no accuracy floor asserted).
- **Not evaluated**: the cloud engine (`deepseek-flash`) — it requires a real key/network and was outside this run. No UM campus photos were labelled.

### 7.2 Results

| Metric | Result |
| --- | --- |
| Strict exact-grade pass | **5 / 36 = 13.9%** |
| Exact grade on the 29 P-graded samples | 5 / 29 = 17.2% |
| Within ±1 grade (29 P-graded samples) | 19 / 29 = 65.5% |
| Mean absolute grade error | 1.24 levels |
| P3 or P4 predictions | 23 / 36 = 63.9% |
| P0–P1 predictions | 3 / 36 = 8.3% |
| LOW-confidence predictions | 0 (including 3 night images) |
| `isNonWater` blocked predictions | 0 (including 4 non-road images) |
| Recognition time (local engine) | median 3 ms, max 7 ms |

| Group | Expected | Predicted | Exact | Within ±1 |
| --- | --- | --- | ---: | ---: |
| flood (6) | P4 | P3 ×5, P4 ×1 | 1/6 | 6/6 |
| heavy_rain (5) | P2 | P3 ×5 | 0/5 | 5/5 |
| wet_road (8) | P2 | P1 ×1, P2 ×4, P3 ×1, P4 ×2 | 4/8 | 6/8 |
| dry (10) | P0 | P1 ×2, P2 ×6, P3 ×2 | 0/10 | 2/10 |
| night (3) | LOW | P4 ×3 | 0/3 | — |
| non_road (4) | blocked | P3 ×2, P4 ×2 | 0/4 | — |

**Interpretation** (as recorded in the repository): the local rule engine is **not accurate on city rain photos** and is biased high. Its feature weights were inherited from the earlier prototype rather than trained on labelled road photos; darkness/low luminance and low saturation are read as more severe obstruction. The low-confidence/non-road safety gate did not engage on this set. These figures describe only the curated 36-image set, not UM campus-photo accuracy. Next step: train/calibrate on labelled road-passability photos.

### 7.3 Supplemental real UM campus-photo check (exploratory, 31 December 2026)

Added after the audit found no UM-specific labelled evidence. Eleven real UM photos (6 flood photos from the 26 Sep 2026 UM entrance flash flood + 5 dry campus/gate/road photos, including 4 Wikimedia Commons photos) were run through the app's own `Report → Choose from gallery` flow on `v2.1-demo` with **Auto mode and no DeepSeek key**, so every result came from the **on-device `rain-rule-2.0.0`** engine. Expected labels are our interpretation of the photo/news context, not an independent expert annotation.

| Metric | Result |
| --- | ---: |
| Exact grade | **0 / 11** |
| Within ±1 grade | **4 / 11 = 36.4%** |
| Mean absolute grade error | **2.09 levels** |
| Flood photos (expected P4) predicted P4 | **0 / 6** (4× P3, 2× P2) |
| Dry photos (expected P0) predicted P0 | **0 / 5** (2× P4, 1× P3, 2× P2) |
| Mean obstruction index — flood vs dry | **51.5 vs 57.8** (dry higher) |
| High-confidence results | **10 / 11**, including both P4 false alarms on dry roads |

**Interpretation:** on this small real-photo set the local engine under-called every flooded road and over-called every dry scene; “High confidence” did not mean correct. This is an exploratory error analysis, not a UM accuracy claim. Full report, per-photo output, source credits and limitations: [real-um-photo-evaluation.md](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md). The 36-image Openverse evaluation above remains the primary quantitative record; the cloud engine was not evaluated.

---

## 8. Reproducing the tests

```bash
# JVM unit tests (51)
cd UM-RainPath
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Gateway self-tests (12, fake upstream, no real quota used)
cd ../gateway
node test/forward.test.js

# Instrumented tests (install debug + androidTest APK on emulator first)
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.umrainpath.app.AiPerfEvaluationTest \
    com.umrainpath.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.umrainpath.app/files/eval/ai_perf_log.csv docs/test-evidence/ai-eval/
# NFR tests: Nfr1DeadlineTest, Nfr2PrecisionTest (same am instrument pattern)
```

---

## 9. Evidence index

| Evidence | Location |
| --- | --- |
| Functional requirements (15) | [Functional-Requirements.md](Functional-Requirements.md) · [Requirements-Specification.md](Requirements-Specification.md) |
| NFR definitions, timings, offline and privacy results | [Non-Functional-Testing.md](Non-Functional-Testing.md) |
| Test procedure and measurement definitions | [test-evidence/README.md](test-evidence/README.md) |
| Raw timing / privacy CSVs and screenshots | `docs/test-evidence/timing/`, `privacy/`, `performance/` |
| AI evaluation report | [AI-Performance.md](AI-Performance.md) |
| Raw AI evaluation results (36 rows + summary JSON) | `docs/test-evidence/ai-eval/` |
| Supplemental real UM photo evaluation (11 photos, exploratory) | [real-um-photo-evaluation.md](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md) · [CSV](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.csv) · [sources/rights](test-evidence/v21-supplemental/ai-um/SOURCES.md) |
| Supplemental UI / offline / accessibility session (31 Dec 2026) | [v21-supplemental/README.md](test-evidence/v21-supplemental/README.md) · [UI record](test-evidence/v21-supplemental/ui/UI-Test-Record.md) · [Offline record](test-evidence/v21-supplemental/offline/Offline-Test-Record.md) · [Accessibility record](test-evidence/v21-supplemental/accessibility/Accessibility-Test-Record.md) |
| Eval image credits/manifest | `UM-RainPath/app/src/androidTest/assets/eval/CREDITS.md`, `manifest.json` |
| Current UI screenshots (8) | `screenshots/v21_*.png` |
| 9-user feedback report (archived) | [UM-RainPath-9-User-Testing-Report.docx](test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx) |
| Stakeholder interview recordings | Two short clips received 2 Jan 2027 (1:24, 1:22), stored privately outside git; transcripts and consent confirmation pending — see [research/stakeholder-interviews/RECORDINGS-LOG.md](research/stakeholder-interviews/RECORDINGS-LOG.md); cite per [References.md](References.md) §4 once a transcript exists |
| Architecture and design | [Design-Document.md](Design-Document.md) |
| References | [References.md](References.md) |

---

## 10. Known gaps and honest reporting notes

1. AI evaluation: the **local rule engine** was measured on the primary 36-photo Openverse set (strict 5/36 = 13.9%; exact 13.9%) and a supplemental 11-real-UM-photo exploratory check (exact 0/11, within ±1 4/11; floods under-called, dry scenes over-called, 10/11 High confidence). A **host-side cloud API evaluation** of `Sage-S2.1-Flash` on the same 36 images (two full runs, identical predictions) gave strict 21/36 = 58.3%, exact 16/29 = 55.2%, within ±1 25/29 = 86.2%, MAE 0.586 levels; latency max 19.6 s then 25.2 s (2/36 > 20 s in run 2, so the app's 12 s read timeout would fall back on-device). The in-app cloud path was exercised end-to-end on the emulator via a local gateway (Capture 8,828 ms, re-check 3,262 ms). `deepseek-v4.1-flash-1214` returned empty content at `max_tokens 2000` (length; reasoning only) and is not usable under the current contract. Report all of these as limitations, not as passed accuracy targets.
2. NFR measurements are from one isolated emulator, with 10 runs per series; they do not prove performance on all physical devices or live campus networks.
3. First-ever offline cold launch without previously cached map tiles was verified on the TD Tech M40 (31 December 2026): the forecast list and local engine work, but the base map is blank until tiles have been cached once (see [real-device-tdt-m40-2026-12-31/README.md](test-evidence/real-device-tdt-m40-2026-12-31/README.md)).
4. Consent for password login and registration was verified in the UI on 31 December 2026 (blocked without consent, succeeded with consent); Google and demo paths were verified earlier. See the [supplemental UI record](test-evidence/v21-supplemental/ui/UI-Test-Record.md).
5. User-testing figures come from the archived team report ([UM-RainPath-9-User-Testing-Report.docx](test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx)); the team confirmed the testing is real and participant consent has been obtained. Attach the original report as an appendix when quoting it in the assessed report.
6. Release v2.1 APK and a later `master` debug build may differ by commit; state which APK/commit the demo video uses.
7. Two short interview recordings (1:24 and 1:22) were received on 2 January 2027 and are stored privately outside git ([RECORDINGS-LOG.md](research/stakeholder-interviews/RECORDINGS-LOG.md)). They are not yet transcribed, and participant codes/roles and consent confirmations are not yet confirmed; this document makes no claims about interview findings.
8. Accessibility is **not fully compliant**: the 31 December 2026 run found an unreadable default-light-theme AuthScreen input (1.08:1 contrast), WCAG-AA-failing amber/green status colours on light surfaces, unlabeled icon-only actions, missing selected-state semantics on planner/filter chips, and a clipped Home weather sub-line at font scale 1.5. See [Accessibility-Test-Record.md](test-evidence/v21-supplemental/accessibility/Accessibility-Test-Record.md).
9. Supplemental real-photo evidence uses public press/Commons photos under attribution; press images are not open-licence assets and must be replaced with own consented photos before public redistribution. The 11-photo sample is small, mostly one flood event/gate area, and ground truth is evaluator-assigned.

---

## 11. Supplemental test session — 31 December 2026

A second hands-on emulator session on `v2.1-demo` (Android 17 / API 37, `emulator-5554`) added the records requested after the audit. Full bundle: [docs/test-evidence/v21-supplemental/README.md](test-evidence/v21-supplemental/README.md).

| Test | Result | Record |
| --- | --- | --- |
| FR4.3 follow-up photo re-check + dispute (demo ticket) | Pass for exercised branches: dry-path sample returned index 34 / P2 / 66% local and did **not** clear the path; dispute note was logged as a “Me (objection)” entry and the ticket returned to **Site inspection** (12%, 3 log entries). Positive `<30 → clear` branch not exercised because the demo sample scored 34. | [UI-Test-Record.md](test-evidence/v21-supplemental/ui/UI-Test-Record.md) |
| Password registration / login consent | Pass functionally: blocked with “Please accept the notice before continuing” when unchecked; succeeded after checking consent; sign-out and password sign-in also verified. | [UI-Test-Record.md](test-evidence/v21-supplemental/ui/UI-Test-Record.md) |
| Offline (airplane mode, Wi-Fi/data off, cold relaunch) | Pass for exercised branches: “Offline · fallback” badge, 10 segments (6 passable / 4 caution / 0 avoid), Safe Route 19 min / 100% covered / worst P1, local demo P4 86/100 with `rain-rule-2.0.0`. Network restored afterwards. | [Offline-Test-Record.md](test-evidence/v21-supplemental/offline/Offline-Test-Record.md) |
| Accessibility (TalkBack, font 1.5, contrast, descriptions) | Partially passing / not fully compliant. TalkBack bound and focus navigation worked with TTS synthesis logged; found critical AuthScreen light-theme input contrast (1.08:1), amber/green status contrast failures, unlabeled icon controls, missing chip selected-state semantics and a clipped weather line at 1.5×. | [Accessibility-Test-Record.md](test-evidence/v21-supplemental/accessibility/Accessibility-Test-Record.md) |

No application source code was changed in this session; only documentation and test evidence were added. The QA account and disputed demo ticket existed only in emulator storage and the emulator app data was cleared after evidence collection.
