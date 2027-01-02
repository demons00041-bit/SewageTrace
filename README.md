# UM RainPath (马大雨行) — Rainy-Season Campus Path Passability Forecast and Mutual-Aid App for UM

A native Android app for tropical heavy-rain conditions on the **Universiti Malaya (UM)** campus (WIA2007 Mobile Application Development course project, current version **`v2.1-demo` / `versionCode 5`**).

The app combines **live and short-range weather (Open-Meteo plus offline scenario simulation), past campus reports of mud and ponding, and on-site visual recognition results** to assess and forecast how passable 10 core walking and commuting segments on the UM campus are (easy to pass / pass with caution / hard to pass). It shows P0–P4 segment lines, covered walkways and mud-avoiding detours on a 2D/3D vector campus map. Students and staff can also report path hazards, follow campus clearance progress, and set a custom avatar, home campus zone and rainy-day travel preferences.

> **Document status and statement**: The app has completed full verification for "**SDG 13 UM Rainy-Season Path Passability Forecast (UM RainPath v2.1)**": **51** JVM unit tests pass, 730 English and Chinese strings are aligned 1:1, routes follow real OpenStreetMap road polylines, Open-Meteo live weather syncs every minute with a heavy-rain test scenario, NFR measurements and AI evaluation results are recorded, and the Debug APK builds successfully. To stay compatible with the configured Google OAuth SHA-1 and the existing directory structure, the internal Android package name remains `com.umrainpath.app` and the project directory remains `UM-RainPath/`.  
> **Disclaimer**: This app is a demonstration system for campus climate adaptation and travel assistance. It is not an official weather warning, traffic control measure or statutory inspection finding. In extreme rainfall, thunderstorms, deep ponding or fallen-tree situations, rely on actual site conditions and official Universiti Malaya safety notices (24-hour campus security hotline `03-7967-7070`).

---

## Contents

1. [Project Scope and SDG Alignment](#1-project-scope-and-sdg-alignment)
2. [Project Evolution](#2-project-evolution)
3. [Core Features (Five Modules)](#3-core-features-five-modules)
4. [Data Persistence and Key Security](#4-data-persistence-and-key-security)
5. [Build Environment and Quick Start](#5-build-environment-and-quick-start)
6. [Code Structure and Current Baseline](#6-code-structure-and-current-baseline)
7. [Demo Limitations and Licensing](#7-demo-limitations-and-licensing)

---

## 1. Project Scope and SDG Alignment

- **Sustainable Development Goal**: **SDG 13 — Climate Action**
  - **Target 13.3**: Strengthen the community's disaster-reduction and climate-adaptation capacity through real-time risk warnings, crowdsourced path-condition sharing and safe-passage guidance (Improve education, awareness-raising and human and institutional capacity on climate change mitigation, adaptation, impact reduction and early warning).
  - Note: the project aligns with **one target only (13.3)** and does not list 13.1 as an official target. Live weather, mud-avoiding/covered route guidance and campus path reporting all serve the "early warning – education – capacity building" path of 13.3.
- **Campus problem**: Universiti Malaya lies in a tropical rainforest climate zone. Frequent afternoon thunderstorms and heavy monsoon rain often leave campus walkways muddy and slippery, cause short-term ponding on low-lying segments, clog drains and bring down branches. This creates significant inconvenience and safety hazards for students walking and commuting daily between residential colleges (Kolej Kediaman), faculties and campus shuttle stops.

---

## 2. Project Evolution

The product theme of the current version (v2.0 onwards) is **UM RainPath (马大雨行) — an SDG 13 Target 13.3 rainy-season campus path passability forecast and mutual-aid app**. In its early stage (v1.0–v1.2) the team built an SDG 6 campus sewage-management prototype named SewageTrace; after campus research and a requirements review, the project moved fully to the current theme from v2.0. Screenshots, assets, development notes and installation packages from the old theme have been removed from the current repository and Releases. Only one Markdown history record is kept: [docs/SewageTrace-History.md](docs/SewageTrace-History.md).

- **v2.0 (2026-12-26)**: Integrated Open-Meteo live rainfall with fused passability forecasting for 10 UM segments (`PassabilityEngine`); launched the MapLibre 2D/3D map with the real OSM road network and mud-avoiding/covered routes (Dijkstra), P0–P4 obstruction grades, custom avatars and rainy-day travel preferences, and Room v3.
- **v2.1 (2026-12-28)**: Unified 20 s end-to-end deadline for cloud calls, location precision snapping before database writes, first AI performance evaluation (36 samples), and SDG target narrowed to 13.3. See [CHANGELOG.md](CHANGELOG.md).

---

## 3. Core Features (Five Modules)

[Requirements specification](docs/Requirements-Specification.md) · [Functional requirements (FR1.1–FR5.3)](docs/Functional-Requirements.md) · [Design document](docs/Design-Document.md) · [Implementation and testing evidence](docs/Implementation-and-Testing-Evidence.md) · [Supplemental test record (31 Dec 2026)](docs/test-evidence/v21-supplemental/README.md) · [References](docs/References.md)

The app uses 4 main navigation tabs to host the five functional modules:

| Navigation tab | Core responsibilities |
|---|---|
| **Map & Forecast** | Live weather and short-range rainfall status bar, MapLibre 2D/3D passability map, highlighting of easy/hard-to-pass segments, mud-avoiding/covered detour suggestions, long-press to add and manage custom path-condition markers |
| **Report** | Camera capture or gallery import → AI recognition of mud/ponding obstruction grade (P0–P4) → scene description and five-level manual confirmation → live path-condition update and campus clearance ticket dispatch |
| **Community** | Campus rainy-season contribution leaderboard, 8-stage progress tracking for personal clearance tickets, on-site photo re-check to confirm passability is restored, campus-wide path-condition feed, feedback and disputes |
| **Me** | Custom avatar, nickname and home campus zone, rainy-day travel preferences, personal report history, language/AI engine/location and privacy settings |

### Module 1: Weather-Driven Passability Forecast and Route Guidance

1. **Multi-source passability model (live data + rule-based estimation)**: Combines Open-Meteo live/short-range weather, photo reports submitted by students and staff within 72 hours, and physical segment attributes to dynamically compute an obstruction index (0–100) for 10 core real UM paths:
   ```text
   Predicted obstruction score = 40% × rainfall and weather intensity factor (current rainfall in mm/h and precipitation probability; multiplied by 0.30 on covered walkways)
                               + 35% × recent crowdsourced report factor (reports within 72 h and within 320 m of the real road polyline, weighted by time decay + multi-user corroboration)
                               + 25% × inherent segment prior (low-lying terrain, mud/slip susceptibility; scaled by 0.25 when it is dry with no reports, to prevent false alarms)
   ```
2. **Dual-mode weather and live road network**:
   - **Online mode (default, syncs automatically every minute)**: Uses a key-free public weather service (**Open-Meteo**) to fetch live precipitation, temperature and 1h/3h forecasts at the UM main campus coordinates (`3.1209, 101.6538`). The map page refreshes automatically every **60 seconds** and shows the sync timestamp. The **OpenStreetMap walking-route interface (`OsmRoadService`)** renders 10–31-node polylines along the real curved campus roads (offline, the app falls back smoothly to `UmOsmWaypoints`, a pre-extracted road network from the same source);
   - **Demo test mode (one-tap "⛈ Heavy Rain Test")**: For demonstrations on dry days, one tap switches to the heavy-rain test scenario (32.0 mm/h, 95% precipitation probability) or other rainfall scenarios, and pauses the 1-minute live overwrite. Switching back to `Live (1m)` resumes automatic sync.
3. **Five passability grades (P0–P4)**:

| Grade | Obstruction index | Path condition and advice | Visual marker | Dispatch policy |
|---|---|---|---|---|
| **P4 Severely obstructed** | ≥ 70 | ❌ **Hard to pass**: deep ponding, heavy mud or blocked by a fallen tree; detour strongly advised | Red | Ticket created automatically, with emergency/external support involved |
| **P3 Clearly obstructed** | 50–69 | ⚠️ **Fairly hard to pass**: obvious ponding or large muddy, slippery areas; covered walkway advised instead | Orange | Dispatched automatically to the responsible campus unit |
| **P2 Lightly muddy** | 30–49 | ⚡ **Pass with caution**: localised ponding, slight mud or a drain half-blocked by leaves; watch for slipping | Yellow | Dispatched automatically and marked on the campus map |
| **P1 Damp but passable** | 15–29 | 🟢 **Mostly easy to pass**: damp surface without obvious ponding or mud | Light green | Saved as a local draft only; no ticket |
| **P0 Dry and clear** | < 15 | ✅ **Easy to pass**: dry and clear, or covered by a walkway throughout | Green | Saved as a local draft only; no ticket |

4. **Covered and mud-avoiding guidance**: The map can be filtered by facility category (ponding/mud points / covered walkways and shelters / campus shuttle stops / campus maintenance units) and by passability grade (P0–P4). After choosing a start point and a destination faculty or residential college, the app first shows the high-risk points to avoid and the relatively dry alternative paths.

### Module 2: AI Visual Path Recognition and Crowdsourced Reporting

- **Photo capture and image validation**: Requests the `CAMERA` permission at runtime and opens the system camera through `ACTION_IMAGE_CAPTURE` + `FileProvider`. Gallery selection is also supported (images are copied to private storage so temporary URIs do not expire). Both camera capture and gallery import reject invalid/corrupt files of `≤ 1 KB`.
- **Three recognition modes and fallback**:
  - **Auto mode (default)**: When credentials are configured and the device is online, the app calls the cloud multimodal vision engine (DeepSeek `deepseek-flash`, total timeout budget **≤20 s**: `connect 8s + read 12s`). On failure or timeout it degrades gracefully to the on-device offline rule engine and shows the user the explicit fallback reason;
  - **On-device only**: Runs the rule engine fully offline (`rain-rule-2.0.0`, based on muddy-water colour, reflective ponding coverage, debris/fallen-branch texture, and sharpness/brightness quality checks) with zero network requests. Real photos that are severely out of focus, extremely dark at night, or overexposed with white-out glare are also graded `LOW` confidence and blocked from reporting;
  - **Cloud only**: Strictly calls the cloud vision interface (which can also perform semantic `is_road` non-road detection). If it is not configured, offline or failing, the app shows a localised error message directly, with options to retry or switch to Auto mode.
- **Manual review, abuse prevention and evaluation log**:
  - A scene description of up to 500 characters is supported, and choosing one of the five manual passability grades is mandatory;
  - Report routing uses `max(manual grade, AI grade)` so that high-risk ponding/mud points are not underestimated; a mismatch between the manual and AI grades is highlighted on the detail page;
  - Low-confidence or non-road images are blocked from reporting automatically, and P0/P1 are kept as local drafts by default. Across direct reports and manually submitted drafts, the same user can report at most 5 times within 24 hours. After coordinates are rounded to the selected location precision, a repeat report within 200 m shows the original record and the time when a retry is allowed, and the original ticket can be opened directly.
  - **Local AI evaluation log (`EvalLogger`)**: Each recognition automatically appends one evaluation record to `files/eval/ai_eval_log.csv` in the app's private directory (purely local, zero upload), which makes it easy to batch-test campus samples and export the confusion matrix, latency and blocking rate.

### Module 3: UM Campus Map Markers and Two-Tier Clearance Handling

- **Two-tier handling (`data/Campus.kt`)**:
  - **On campus (UM 1.4 km geofence)**: Reports are first assigned to the nearest responsible campus unit (**JPPHB, Department of Development & Estate Maintenance** / **Residential College Management Office** / **UM Security**). When a report is graded **P4**, or is **independently corroborated by ≥3 different users** within 300 m and 72 h on campus, it is escalated automatically and copied/referred to external municipal drainage support, while the campus unit keeps lead responsibility.
  - **Off-campus surroundings**: Assigned directly to the corresponding external municipal/drainage channel.
  - **P4 demo**: Uses the low-lying lakeside monitoring point at Tasik Varsiti, led by the campus unit with external support. At the default 50 m precision, the P4 example and the FSKTM slope example can each open a separate ticket. At 1 km precision, the two locations fall within the same grid cell.
- **Map point management (MAP-03)**: Long-press the map to create a photo-free manual path-condition draft. Users can edit, move (with a crosshair) and delete their own points. Points already linked to a clearance ticket have their coordinates and deletion locked to preserve evidence integrity.

### Module 4: Campus Community Contributions and Clearance Tracking

- **Transparent 8-stage progress tracking**: Ticket progress is strictly computed by a server-side formula from published stage weights, and the client displays it read-only. A reminder is triggered automatically when progress is below 25% with no update for 7 consecutive days.
- **On-site re-check and dispute loop**: Users can dispute ticket progress (which returns the ticket to "Site inspection"), or use "Open camera and re-check" to confirm whether ponding/mud has been cleared and passability restored.
- **Rainy-season contribution leaderboard**: Counts valid reports of P2 and above over 7 days, 30 days or all time, excluding drafts and rejected records. Reports by the same person within 1 km and 24 hours count only the first time. Anonymous users keep their points while the leaderboard hides their nickname and avatar. The campus leaderboard filters by report location and is hidden when fewer than 5 campus contributors have scored in the selected period. The All Zones leaderboard counts both on-campus and off-campus reports (since PR #12).

### Module 5: UM Authentication and Personalisation

1. **Authentication for the UM community**:
   - **`Sign in with Google`**: Based on Android Credential Manager + Google ID (`GoogleAuthHelper.kt`). The returned email must belong to `@siswa.um.edu.my` (students) or `@um.edu.my` (staff). If `GOOGLE_WEB_CLIENT_ID` is not configured, the app degrades smoothly to a local demo account selector. Signing out clears the system credential session.
   - **UM email + password**: Supports registration with student and staff UM email addresses, with local SHA-256 hash verification at sign-in.
   - **Registration-free demo entry**: `Continue with demo account` allows quick feature demonstrations (as with Google / UM email sign-in, users must first tick agreement to the user notice and privacy policy).
2. **Custom avatar**:
   - Users can pick and crop an image from the system gallery, take a photo with the camera, or choose one of the built-in campus-themed preset avatars; one tap restores the default initial-letter avatar.
   - The avatar thumbnail is stored persistently in the app's private directory, with its path recorded in the Room `users.avatarPath` field. It is shown on the profile page, the community leaderboard and non-anonymous report details.
3. **Custom profile and travel preferences**:
   - **Home campus zone**: Users can set their faculty or residential college (e.g. FSKTM, KK5, KK12, Faculty of Science, Engineering); the map and alert summary prioritise path conditions around that zone;
   - **Rainy-day route preference**: Users can customise the route suggestion strategy (`Covered walkways first` / `Avoid P3–P4 mud and ponding` / `Balanced`) and the heavy-rain alert threshold;
   - **Privacy and general preferences**: Live switching between English and Chinese (`AppCompatDelegate.setApplicationLocales`), an optional real-device GPS switch (off by default, using demo campus coordinates; can be enabled with one tap for on-site use on a real device), **location blurring precision (50 m / 500 m / 1 km, snapping coordinates to a coarse grid before database writes; see `data/CoarseLocation.kt`)**, and anonymous leaderboard display.

### Core Non-Functional Requirements (NFR, strictly ≤2)

The table lists targets. [Emulator results and evidence](docs/Non-Functional-Testing.md) record the re-measurement after the v2.1 fixes: the 20-second cloud deadline is now one end-to-end budget (slow-body case 10/10 within limit, median 19.5 s), and location precision is applied to stored coordinates (50 m / 500 m / 1 km grids measured on device). The AI evaluation is in [docs/AI-Performance.md](docs/AI-Performance.md) — 36 CC-licensed rainy-city photos, local rule engine exact grade 5/36 (13.9%), with the limitations stated there. A supplemental exploratory check on 11 real UM photos is in [real-um-photo-evaluation.md](docs/test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md) (exact 0/11, floods under-called, dry scenes over-called; local engine only — not an accuracy claim).

| ID | Target and measurable indicators | Verification and implementation |
|---|---|---|
| **NFR-1 Performance and offline availability** | End-to-end on-device recognition ≤5 s; cold start and first map frame ≤3 s; the overall deadline of a single cloud call is **≤20 s** (`connect 8s + read 12s`, bound by the same total budget), after which the app must fall back to the device and show the reason; photo recognition and local road-network forecasting still work offline in airplane mode | 10 consecutive timed runs on a device/emulator, reporting median and P95; 10 slow-response re-tests; airplane-mode verification of offline recognition and `UmOsmWaypoints` road-network rendering |
| **NFR-2 Privacy and explicit consent** | 0 image upload requests in packet captures when cloud AI is not enabled; when enabled, only images compressed to a long edge of ≤1280 px are sent, without personally identifiable information; when location precision is set to 50 m / 500 m / 1 km, **stored coordinates are snapped to that grid**; map/weather requests send only fixed public UM coordinates; every sign-in entry (Google / password / registration / demo) requires ticking agreement to the terms | Packet capture to verify zero outgoing images; blocking test with terms unticked (measured on all four paths); check of draft coordinates after precision snapping; check that anonymous leaderboard mode hides nickname and avatar |

---

## 4. Data Persistence and Key Security

### 4.1 Local Persistence (Room / SQLite)

- The core tables are `users` / `reports` / `tickets` / `ticket_logs` / `bookings`. The Room database is now at **version 3** (the `users` table has been extended with the custom fields `avatarPath`, `avatarPreset`, `campusZone` and `routePreference`; the old booking entry has been retired from the UI layer).
- Through `PersistentList`, `DemoRepo` automatically merges write operations within 250 ms into a single background transaction, and flushes immediately when the app goes to the background (`onStop`).
- Historical ticket logs and visual evidence are persisted using **string resource names** rather than compile-time `R.string` integer IDs, which avoids mismatched text after a version upgrade or language switch.

### 4.2 Reverse-Proxy Gateway and Key Isolation

To prevent third-party AI keys (`sk-`) from leaking through APK decompilation or exported device configuration, cloud visual recognition goes through a reverse proxy. The client stores only the `st:` device token issued by the gateway, encrypted with Android Keystore (AES-GCM):

```text
Android App ──(X-ST-Token: st:xxxx)──▶ Reverse-proxy gateway (gateway/) ──(Authorization: Bearer sk-key)──▶ api.deepseek.com
```

`gateway/` is a Node.js service with zero third-party npm dependencies. It has a built-in model whitelist, request-field whitelist, two-level per-minute/per-day rate limiting, hashed token storage and one-step revocation, and ships with 12 automated forwarding self-tests:

```bash
cd gateway
cp .env.example .env      # Set DEEPSEEK_API_KEY and ISSUE_SECRET
node server.js            # Start the reverse-proxy gateway (default port 8787)
node test/forward.test.js # Run 12 self-tests against a fake upstream (uses no real quota)
```

---

## 5. Build Environment and Quick Start

### Requirements

- **Android Studio**: Narwhal or later (with AGP 9.4.1 support)
- **JDK**: 17 or later (the final build and tests were verified on Temurin 25)
- **Android SDK**: **Platform 37** (`compileSdk = 37` / `targetSdk = 37`) + **Build-Tools 36.0.0**
- **Minimum supported system**: Android 8.0 (API 26)

### Build and Test from Source

```bash
git clone <this repository URL>
cd UM-RainPath
./gradlew :app:testDebugUnitTest   # Run unit tests (all 51 pass)
./gradlew :app:assembleDebug       # Build the Debug APK on macOS / Linux
gradlew.bat :app:assembleDebug     # Build the Debug APK on Windows
```

The build output is at `app/build/outputs/apk/debug/app-debug.apk` (about 62 MB, including MapLibre native libraries for all architectures).

### Optional: Enable Real Google Sign-In

Append the following to `UM-RainPath/local.properties` (this file is covered by `.gitignore`; do not commit it to the repository):

```properties
GOOGLE_WEB_CLIENT_ID=xxxxxxxx.apps.googleusercontent.com
```

Also register an Android client for the project in Google Cloud Console (package name `com.umrainpath.app` + the SHA-1 fingerprint of the matching signature). If this is not configured, the app automatically degrades to the local demo account selector.
### AI Usage Log and Submission Documents

- [AI Usage Log — Appendix 2(b) draft (v0.1)](docs/AI-Usage-Log-Appendix-2b-DRAFT.md) — Appendix 2(b) declaration + 19-entry prompt log; **draft**, each member must confirm tool/date/prompt before submission. No AI conversation links are recorded by design. Word version: `docs/AI-Usage-Log-Appendix-2b-DRAFT.docx`; workbook: [AI-Usage-Log.xlsx](docs/AI-Usage-Log.xlsx).
- [Submission Manifest](docs/Submission-Manifest.md) — single source of truth for the final commit, APK SHA-256, Release asset, test evidence and known open items.
- [Submission Readiness Review](docs/Submission-Readiness-Review.md) — PR #14 merge record, six-member roles with git evidence, gap analysis and remaining submission items.
- [JVM unit-test evidence (51 tests, 31 Dec 2026)](docs/test-evidence/unit-tests/README.md) — archived JUnit XML + Gradle HTML report from a forced re-run.
- [Stakeholder interview protocol and recordings log](docs/research/stakeholder-interviews/README.md) — two short recordings received 2 Jan 2027, stored privately outside git ([RECORDINGS-LOG.md](docs/research/stakeholder-interviews/RECORDINGS-LOG.md)); transcripts and consent confirmations pending.


---

## 6. Code Structure and Current Baseline

```text
.
├─ README.md                 UM RainPath requirement changes and technical overview (this document)
├─ CHANGELOG.md              Version history (v2.0–v2.1)
├─ docs/                     Requirements specification, design document, functional requirements, implementation and testing evidence, NFR measurements, AI evaluation, references and test-evidence/; SewageTrace-History.md archives the early theme
├─ scripts/                  Scripts for fetching and normalising AI evaluation samples and collecting NFR/AI evidence
├─ UM-RainPath/              Android project (Kotlin + Jetpack Compose Material 3; original directory name and package name com.umrainpath.app retained)
│  ├─ README.md              Build details, hard constraints of the cloud interface and troubleshooting guide
│  ├─ app/src/main/java/com/umrainpath/app/
│  │  ├─ ai/                 Offline rainy-path rule engine (rain-rule-2.0.0) / DeepSeek cloud vision (≤20s timeout) / camera and gallery validation / local EvalLogger CSV / demo scene synthesis
│  │  ├─ data/               WeatherService / OsmRoadService / UmOsmWaypoints / PassabilityEngine / AvatarStore / DemoRepo / ReportFlow / TicketService / Campus / GoogleAuthHelper
│  │  ├─ data/db/            Room v3 local database and mapping layer (including avatar, home campus zone and travel preference fields)
│  │  ├─ model/              Domain models, P0–P4 passability grades, weather snapshot and segment forecast models
│  │  └─ ui/                 4 main tabs (default home: path forecast map), detail pages and safety guide page
│  ├─ app/src/main/assets/   JSON configuration for UM campus facilities, P0–P4 scoring rules and the clearance workflow
│  └─ app/src/main/res/      English / Chinese resources (730 entries each, strictly aligned 1:1)
├─ gateway/                  Zero-dependency Node.js DeepSeek reverse-proxy gateway and self-test scripts
└─ screenshots/              Device screenshots of the current v2.1 flows (`v21_*`)
```

---

## 7. Demo Limitations and Licensing

### Scope of the Demo Version

| Dimension | Course demo scope | Needed for production deployment |
|---|---|---|
| Weather and passability forecast | Free public live weather (Open-Meteo, synced automatically every minute) + one-tap Heavy Rain Test scenario + rule-based fusion of three sources (no physical ground sensors) | Integration with official weather radar data (e.g. MetMalaysia) and campus IoT drainage/ponding sensors |
| Map and route guidance | MapLibre + OpenFreeMap vector basemap, live OpenStreetMap walking polylines (`OsmRoadService`) and Dijkstra mud-avoiding/covered route recommendations | A complete, fine-grained accessible campus topology down to walkway/staircase level, and an offline tile package |
| Campus maintenance tickets | Local Room persistence + simulated state-machine progress | Integration with UM's official facility repair platform and a real-time push service |
| Authentication and user profile | Credential Manager Google sign-in (local domain check) + local password hash + local avatar storage | Back-end ID Token signature verification, UM SSO and cloud sync with object storage |

### Licensing and Attribution

- The basemap uses OpenFreeMap / OpenMapTiles / OpenStreetMap data. The in-app legend must keep the attribution `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors` (ODbL).
- Campus unit contact details and demo ticket data are for teaching demonstration only and do not represent official Universiti Malaya channels.
- This project is for WIA2007 coursework and technical demonstration only.
