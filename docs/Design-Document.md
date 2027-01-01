# UM RainPath — Architecture and Design Document

**WIA2007 Mobile Application Development · Group Project · SDG 13 Target 13.3**
Baseline: `v2.1-demo` (versionCode 5) · package `com.umrainpath.app` · `master`

> Companion documents: [Requirements Specification](Requirements-Specification.md) · [Functional Requirements](Functional-Requirements.md) · [Testing Evidence](Implementation-and-Testing-Evidence.md) · [AI Performance](AI-Performance.md)

---

## 1. Design goals and principles

| Goal | Design response |
| --- | --- |
| Useful during rain and in poor connectivity | Offline-first local rule engine, cached campus route geometry, local Room storage, 20 s hard cloud deadline with visible fallback |
| Trustworthy, explainable AI | Every assessment returns score, grade, confidence and supporting observations; engine and fallback reason shown; human grade required; more severe of AI/manual used |
| Privacy by design | Local mode sends no images; uploads are downsized and stripped of metadata; coordinates snapped to 50 m / 500 m / 1 km grids before storage; consent gate before any entry |
| Focused on one UM problem | Only SDG 13 Target 13.3; five modules around wet-weather campus travel; old water-quality theme archived and removed from the current product |
| Usable by a diverse UM community | English and Chinese string resources; P-level shown with code, label and colour (not colour alone); demo positioning for classroom use; optional real GPS for field use |
| Low operational complexity for a course demo | Single-Activity Compose app, one ViewModel, singleton repository; no Fragments, Navigation Component or DI framework; zero-dependency Node.js gateway |

---

## 2. System architecture

### 2.1 Technology stack

| Layer | Technology |
| --- | --- |
| Language / UI | Kotlin, Jetpack Compose, Material 3, single `AppCompatActivity` host |
| Map | MapLibre Native Android SDK with OpenFreeMap/OpenMapTiles vector tiles (2D/3D) |
| Routing data | OpenStreetMap walking/cycle routing endpoints (`routing.openstreetmap.de`, `router.project-osrm.org`), plus pre-extracted campus waypoint geometry for offline use |
| Weather | Open-Meteo daily/hourly API (no key), refreshed about every 60 s while Forecast is live |
| Local persistence | Room (SQLite) v3, `SharedPreferences` for settings, app-private files for photos/avatars/eval CSV |
| Credentials | Android Credential Manager + Google ID; Android Keystore AES-GCM for stored secrets |
| Cloud AI | DeepSeek `deepseek-flash` over OpenAI-compatible `/chat/completions`, optionally through the repository's Node.js reverse-proxy gateway |
| Build | Gradle 9.6.0 (wrapper), Android Gradle Plugin 9.4.1, JDK 17/21, compileSdk/targetSdk 37, minSdk 26 |

### 2.2 Layered view

```text
┌───────────────────────────────────────────────────────────────────────┐
│ Presentation (Jetpack Compose)                                        │
│  MainActivity (ui) → UmRainPathTheme → sealed Screen routing          │
│  AuthScreen · HomeShell(MapScreen | DetectScreen | RankScreen |       │
│  ProfileScreen) · ReportResult/TicketDetail/Standards · Agency screens│
│  ApiKeyScreen · Achievements                                         │
└───────────────────────────────┬───────────────────────────────────────┘
                                │ calls / observes state
┌───────────────────────────────▼───────────────────────────────────────┐
│ State holder                                                          │
│  AppViewModel (single ViewModel, Compose state; navigation, form,    │
│  analysis, reporting, tickets, profile, settings orchestration)       │
└───────────────────────────────┬───────────────────────────────────────┘
                                │ uses
┌───────────────────────────────▼───────────────────────────────────────┐
│ Domain & data services                                                │
│  PassabilityEngine + WeatherService + OsmRoadService + UmOsmWaypoints │
│  ReportFlow · TicketService · Campus · MarkerService · StatsService   │
│  DemoRepo (singleton repository) · AvatarStore · Settings · SecretStore│
│  AutoClassifier → CloudClassifier | OnDeviceClassifier · EvalLogger    │
└───────┬───────────────────────┬───────────────────────┬───────────────┘
        │                       │                       │
┌───────▼────────┐   ┌──────────▼──────────┐   ┌────────▼──────────────┐
│ Room v3        │   │ App-private files   │   │ External services      │
│ umrainpath.db  │   │ photos, avatars,    │   │ Open-Meteo · OSM routing│
│ 5 tables       │   │ eval CSV            │   │ MapLibre tiles · DeepSeek│
│ + SharedPrefs  │   │ + Keystore secrets  │   │ via optional gateway    │
└────────────────┘   └─────────────────────┘   └─────────────────────────┘
```

### 2.3 Package structure (source)

```text
UM-RainPath/app/src/main/java/com/umrainpath/app/
├─ MainActivity.kt                 AppCompatActivity in package .ui; Compose root and Screen routing
├─ UmRainPathApp.kt                Application entry; initialises repository and settings
├─ model/Models.kt                 Domain classes and enums (SeverityLevel, Report, Ticket, Weather, Route…)
├─ ai/                             CameraCapture, DemoPhotoFactory, OnDeviceClassifier,
│                                   CloudClassifier, AutoClassifier, EvalLogger
├─ data/                           WeatherService, OsmRoadService, UmOsmWaypoints, PassabilityEngine,
│                                   DemoRepo, ReportFlow, TicketService, Campus, MarkerService,
│                                   StatsService, AvatarStore, Settings, SecretStore, CoarseLocation,
│                                   GoogleAuthHelper, LocationHelper, Support
│  └─ db/                          AppDatabase (entities, DAO), Store, Mappers, PersistentList
├─ map/MapConfig.kt                Map defaults
└─ ui/                             AppViewModel, AppState, Nav, components/, screens/, theme/
```

`gateway/` at repository root is a separate zero-npm-dependency Node.js reverse proxy for cloud AI calls.

---

## 3. Navigation and activity (screen) design

### 3.1 Single-Activity model

`MainActivity` (declared in the manifest as `.ui.MainActivity`, class in package `com.umrainpath.app.ui`) hosts the Compose tree. A sealed class `Screen` represents the global page stack in `ui/Nav.kt`; there are four bottom-navigation tabs in `enum class Tab`.

| Route / Tab | Screen file | Purpose |
| --- | --- | --- |
| `Screen.Auth` | `AuthScreen.kt` | Consent notice, Google / email-password / demo entry, registration |
| `Screen.Home(Tab.MAP)` — **default after login** | `HomeShell.kt` + `MapScreen.kt` | Weather/passability forecast, 2D/3D map, safe route planner, facility filters, long-press markers |
| `Screen.Home(Tab.DETECT)` | `DetectScreen.kt` | Camera/gallery/demo scene, AI analysis, manual grade, submit report |
| `Screen.Home(Tab.RANK)` | `RankScreen.kt` | Leaderboards (UM Campus / All Zones; 7 d / 30 d / all time), tickets and community feed |
| `Screen.Home(Tab.PROFILE)` | `ProfileScreen.kt` | Avatar, nickname, campus zone, route preference, language, AI mode, location precision, anonymity |
| `Screen.ReportResult(reportId)` | `DetailScreens.kt` | Assessment result, evidence/confidence, ticket link |
| `Screen.TicketDetail(ticketId)` | `DetailScreens.kt` | Eight-stage ticket progress, history, recheck/dispute |
| `Screen.AgencyDetail(agencyId)` | `AgencyScreens.kt` | Shelter / campus unit / shuttle stop details |
| `Screen.Booking` | `AgencyScreens.kt` | "Shelter & route info" detail page (identifier retained from an earlier prototype for compatibility) |
| `Screen.Standards` / `Screen.About` | `DetailScreens.kt` | UM rain-safety and emergency guide; about/disclaimer |
| `Screen.Achievements` | `DetailScreens.kt` | Personal contribution achievements |
| `Screen.ApiKey` | `ApiKeyScreen.kt` | Configure local/cloud AI and gateway device token |

### 3.2 Main flows (draft activity diagram)

```mermaid
flowchart TD
    A[Launch] --> B{Signed in?}
    B -- No --> C[Auth / consent]
    C --> D[Home: Forecast map default]
    B -- Yes --> D
    D --> E[Tab: Report]
    D --> F[Tab: Community]
    D --> G[Tab: Me / Profile]
    E --> H[Capture or choose photo / demo scene]
    H --> I[AI assessment: score, grade, confidence, evidence]
    I --> J[Confirm manual grade + optional note]
    J --> K{Submit rules}
    K -- Low confidence / non-road --> L[Blocked, explain]
    K -- P0/P1 or auto-report off --> M[Saved as draft/local]
    K -- Eligible P2-P4 --> N[ReportResult + ticket created]
    N --> O[TicketDetail: 8 stages]
    F --> P[Leaderboard / my tickets / community feed]
    P --> O
    O --> Q[Photo recheck or dispute clearance]
    G --> R[Avatar, zone, route preference, AI mode, precision, anonymity]
    D --> S[Safe Route planner / marker long-press / facility detail]
```

**Text-only description of the main activity flow (for the report body; the diagram above is optional).** On launch the app checks whether a local signed-in session exists. If there is none, the user first sees the privacy-consent notice and the authentication screen (Google sign-in, UM email/password sign-in and registration, or the clearly labelled local demo accounts). After consent and authentication, the app opens the Home shell with the Forecast map tab selected by default. The Home shell has four bottom tabs: Forecast map (default), Report (photo capture), Community (leaderboard, own tickets and recent feed), and Me (profile and settings). The Report flow is deliberately linear: the user captures, selects or loads a demo photo; the app runs the local or cloud classifier and shows score, grade, confidence and evidence; the user must then confirm a manual P0–P4 grade and may add a note of up to 500 characters; finally the submit rules decide the outcome. Low-confidence or non-road results are blocked with an explanation. P0/P1 results, or any result while automatic reporting is off, are kept as a local draft. An eligible P2–P4 result creates a ticket and opens the result screen, from which the user can open Ticket Detail to see the eight-stage progress, request a photo re-check or dispute the clearance. From the Community tab the same Ticket Detail screen is reachable from "my tickets". From the Forecast map the user can open the Safe Route planner, long-press to create a photo-free report marker, or open a facility/agency detail page. The Me tab leads to profile, campus zone, route preference, language, AI mode, location precision, anonymity, the safety guide and About.

### 3.3 Key activity decisions

- **Forecast map is the landing tab** after login (not the camera), because the most frequent need is "should I go now / which way".
- **Report flow is deliberately linear**: capture → assessment → confirmation → result; the manual grade cannot be skipped and is not pre-selected (FR2.2).
- **Community tab combines recognition and accountability**: leaderboard, own tickets and feed sit together so contribution and outcomes are visible in one place.
- **Detail routes are thin**: report/ticket/facility/safety-guide screens are secondary routes from the four tabs; there is no deep nested navigation stack.

---

## 4. UI layout, colour and interaction design

### 4.1 Screen-level layout

| Screen | Layout elements |
| --- | --- |
| Forecast (`MapScreen`) | Top weather card (current temperature, rain rate, rain probability, live-sync timestamp, auto-refresh label, `Heavy Rain Test` and weather scenario chips); grade/facility filter chips; full-screen MapLibre map with P0–P4 coloured segment lines and markers; 2D/3D toggle, recentre, zoom; draggable bottom sheet with two tabs — "Road Forecast (10)" and "Shelters & Units (11)"; planner entry `Safe Route` |
| Report (`DetectScreen`) | Photo preview/camera + gallery actions; demo scene selector; scene description field with counter (0/500); five-level manual passability selector (P0–P4) with AI suggestion label; location precision display; submit action; analysis/fallback message card |
| Community (`RankScreen`) | Period and zone selectors; leaderboard rows with avatar/nickname or anonymous placeholder, score; my tickets list; recent campus reports/feed |
| Me (`ProfileScreen`) | Profile header with custom avatar; nickname; campus zone; route preference; language switch; AI engine mode and gateway/token entry; location precision; GPS toggle; leaderboard anonymity; safety guide; about |
| Report result / details | Score ring, grade, confidence, suspected type, evidence dimensions; engine/fallback note; ticket link; dispute/recheck actions on ticket detail |

Current screenshots (v2.1 emulator, English): `screenshots/v21_*.png` — see the visual index in [Implementation-and-Testing-Evidence.md](Implementation-and-Testing-Evidence.md).

### 4.2 Colour scheme

Defined in `ui/theme/Theme.kt` (light/dark Material 3 schemes, following system dark mode) and `assets/severity-rubric.json` (P-level colours). Base brand colour is deep teal ("water") with amber as a warning secondary.

| Token | Value | Use |
| --- | --- | --- |
| Water900 | `#06232B` | Dark on-primary / deep background accent |
| Water800 | `#0B1418` | Dark background |
| Water700 | `#0E7490` | Light primary, launcher background |
| Water500 | `#0891B2` | Teal accent families |
| Water300 | `#67E8F9` | Dark primary |
| Amber | `#F59E0B` | Secondary / attention |
| Danger | `#DC2626` | Error, P4 |
| SurfaceDark / SurfaceDark2 | `#11212A` / `#172C36` | Dark surfaces |
| Light background / surface | `#F4F8F9` / `#FFFFFF` | Light scheme |
| Dark on-surface / light on-background | `#E6F1F4` / `#0B1A20` | Text |

**P0–P4 semantic colours** (`severity-rubric.json`): P4 `#DC2626` (red), P3 `#F97316` (orange), P2 `#EAB308` (yellow), P1 `#84CC16` (lime), P0 `#22C55E` (green).

Typography scale (`AppTypography`): display 34 sp bold; headline 26/21 sp; title 19/16 sp; body 15 sp (22 sp line height) and 13.5 sp (20 sp); labels 14/11 sp.

### 4.3 Usability and accessibility considerations

- **Not by colour alone**: P-levels always carry the code (P0–P4) and a text label; the manual selector uses number, label, check mark and border; evidence uses text plus dimension names.
- **Bilingual, live switch**: all user-visible text lives in `values/strings.xml` and `values-zh/strings.xml` (1:1 key alignment); `AppCompatDelegate.setApplicationLocales` switches at runtime.
- **Explainable output**: score, grade, confidence, suspected type, evidence, engine name and fallback reason are displayed; the app does not present the score as an official measurement.
- **Consent and privacy controls are in the flow**: consent is required before entry; anonymity, precision and AI mode are first-class settings that persist.
- **Permission denial is recoverable**: if camera or location is denied, the UI explains the consequence and offers a route to settings; the app still works with demo positioning or local engine.
- **Human override is safe**: manual grade is mandatory; final grade takes the more severe of manual and AI; disagreement is highlighted.
- **Not yet formally audited**: WCAG 2.2 / Android accessibility checks (TalkBack, font scaling, contrast audit) were not systematically run; this should be listed as a limitation and future work.

---

## 5. Data design

### 5.1 Room database `umrainpath.db` (version 3)

Defined in `data/db/AppDatabase.kt`. Entities: `UserEntity`, `ReportEntity`, `TicketEntity`, `TicketLogEntity`, `BookingEntity`.

```text
users (1) ────< reports (n)        reports.userId
reports (n) >── 1 tickets          reports.ticketId (nullable: drafts/markers have none)
tickets (1) ───< ticket_logs (n)   ticket_logs.ticketId
users (1) ────< bookings (n)       bookings.userId
agencies: static seed loaded at start, not persisted in Room
```

**Text-only description of the data model (ER view).** The Room database `umrainpath.db` (version 3) contains five tables. `users` stores one row per local account/profile and is referenced by `reports.userId` and `bookings.userId`, so one user can own many reports and many saved bookings. `reports` stores each crowd-sourced hazard report or long-press marker; `reports.ticketId` is nullable and, when present, points to the single ticket that groups that report, so one ticket can group zero or more reports. `tickets` stores the maintenance ticket (agency, stage, progress, SLA, escalation/referral flags); `ticket_logs` stores one row per dated ticket-history event and belongs to exactly one ticket via `ticket_logs.ticketId`. `bookings` stores the saved shelter/facility information item (the identifier is retained for compatibility). Agencies, the severity rubric and the workflow stages are static seed data loaded from `assets/*.json` at start and are not Room tables. For the classroom prototype the schema deliberately has no database-level foreign-key constraints (the application layer maintains consistency); enums and localised log text are stored as names, not compiled resource integers, so resource renumbering cannot corrupt old rows.

| Table | Entity | Purpose and key fields |
| --- | --- | --- |
| `users` | `UserEntity` | Local account/profile: `id` (PK), `nickname`, `phone`, `city`, `realName`, `anonymous`, `createdAt`, `isDemoUser`, `studentEmail`, `passwordHash`, `avatarPath`, `avatarPreset`, `campusZone`, `routePreference` |
| `reports` | `ReportEntity` | Crowd-sourced hazard report: `id` (PK), `userId`, `waterbodyName` (location/segment name), `lat`, `lng`, `precision`, `capturedAt`, `createdAt`, `level` (AI grade), `index`, `confidence`, `suspectedType`, `evidenceJson`, `note`, `photoPath`, `status`, `ticketId`, `userAdjusted`, `aiIndex`, `aiLevel`, `manualLevel`, `levelSource`, `dedupCounted`, `engine`. Indexed on `userId`, `ticketId` |
| `tickets` | `TicketEntity` | Maintenance ticket: `id` (PK), `reportIdsJson`, location name/region, `agencyId`, `agencyName`, `stage`, `progress`, `createdAt`, `slaDeadline`, `reporterUserId`, `reportCount`, `escalated`, `urged`, `disputed`, `thanked`, `referredAgencyName` |
| `ticket_logs` | `TicketLogEntity` | Dated history per ticket: `id` (PK), `ticketId`, `at`, `actorRoleKey`, `actorName`, `stage`, `progressAfter`, `textKey`, `formatArgsJson`, `photoPath`, `isDispute`. Indexed on `ticketId` |
| `bookings` | `BookingEntity` | Saved shelter/facility info item (identifier kept for compatibility): `id` (PK), `userId`, `agencyId`, `agencyName`, `slotDate`, `slotTime`, `testsJson`, `materialsJson`, `status`, `createdAt`, `code`, `reportJson`. Indexed on `userId` |

### 5.2 Data design decisions

1. **Enums stored as names (TEXT), not ordinals** — reordering an enum cannot corrupt historical rows.
2. **Localised log text stored as resource names, not compiled `R.string` integers** — integer IDs change between builds and would mis-render old logs after an upgrade or language switch.
3. **Nested small lists stored as JSON text** (evidence, format arguments, report IDs, materials) — small, read/written as a whole, avoiding extra tables.
4. **No foreign-key constraints in the demo** — allows ordering such as "ticket before report" in seed/demo flows; consistency is managed in the application layer.
5. **Whole-table snapshot writes** — `AppDao.replaceAll` clears and re-inserts each table inside a `@Transaction`; the demo has only tens of rows, so this is simpler and avoids partial writes. `DemoRepo` uses `PersistentList` to coalesce writes (250 ms debounce) into one background transaction and flushes on app stop.
6. **Destructive migration for the demo** (`fallbackToDestructiveMigration(true)`) — acceptable for a classroom prototype; production needs explicit migrations.

### 5.3 Other stored data

| Store | Content |
| --- | --- |
| `SharedPreferences` (`umrainpath_settings_v1`) | Language, AI mode, gateway URL, cloud model, GPS toggle, location precision, anonymity, route preference, alert settings; API key / gateway token stored encrypted through `SecretStore` |
| App-private files | Captured/copied photos, avatar JPEGs (256×256), local eval CSV (`files/eval/ai_eval_log.csv`) |
| Android Keystore | AES-GCM encrypted secrets / gateway device token (`st:` prefix), handled by `SecretStore` |
| `assets/` | `agencies.json` (campus shelters, shuttle stops, maintenance units), `severity-rubric.json` (P0–P4 rubric), `workflow.json` (8-stage ticket weights), `model-card.json` (engine card) |

---

## 6. AI architecture and data flow

### 6.1 Components

| Component | File | Role |
| --- | --- | --- |
| `SeverityClassifier` interface + `AnalysisResult` | `ai/OnDeviceClassifier.kt` | Common output contract: score (0–100), `SeverityLevel` (P0–P4), confidence, suspected type, evidence list, model version, non-road flag, elapsed time, engine, fallback reason |
| `OnDeviceClassifier` | `ai/OnDeviceClassifier.kt` | Offline rule engine `rain-rule-2.0.0`: image downsampling, colour/texture/quality features, rubric weights, confidence gating, scene prior for demo scenes. **Not a trained model** |
| `CloudClassifier` | `ai/CloudClassifier.kt` | Optional DeepSeek `deepseek-flash` vision call (OpenAI-compatible `/chat/completions`); image downscale + base64 in `user` message; JSON response parsing; single 20 s wall-clock deadline; direct-key or gateway mode (`X-ST-Token`) |
| `AutoClassifier` | `ai/AutoClassifier.kt` | Routing between Auto / Local / Cloud, online check, graceful fallback (except Cloud-only, which errors), result + engine + fallback reason |
| `EvalLogger` | `ai/EvalLogger.kt` | Appends one local CSV row per assessment for offline evaluation; never uploads |
| `CameraCapture` / `DemoPhotoFactory` | `ai/` | System camera/gallery import with ≤1 KB validity checks; synthetic demo photos/scenes for classroom demonstration |

### 6.2 On-device rule rubric (`rain-rule-2.0.0`)

Six weighted features, normalised then clamped to 0–100 (from `assets/severity-rubric.json`):

| Weight | Feature ID | Meaning |
| ---: | --- | --- |
| 25 | `colorTurbidity` | Muddy/stagnant water area on the path |
| 20 | `floatables` | Broken branches and debris blocking the path or drain |
| 15 | `foamOil` | Runoff flow and slippery water reflection |
| 20 | `waterBodyState` | Path edge, drain overflow and submerged kerb state |
| 10 | `eutrophication` | Wet green moss and wet leaf litter |
| 10 | `captureQuality` | Reference scale and capture quality (blur, darkness, over-exposure) |

Grades: P4 ≥ 70 (red, impassable), P3 50–69 (orange, flooded/difficult), P2 30–49 (yellow, muddy/caution), P1 15–29 (lime, damp), P0 < 15 (green, dry). Low-confidence or non-road assessments are blocked from creating tickets. The engine's feature weights are inherited from the earlier prototype and were **not trained on labelled road photos**; this limitation is measured in [AI-Performance.md](AI-Performance.md).

### 6.3 Cloud path and privacy boundary

```text
Photo (app-private file)
   │ downscale to long edge ≤ 1280 px, JPEG, base64 data URL
   ▼
CloudClassifier ──(direct key: Authorization: Bearer sk-…)──────────────┐
      │          └─(gateway mode: X-ST-Token: st:… → gateway/server.js)──┤
      ▼                                                                 ▼
DeepSeek /chat/completions (model deepseek-flash) ◀── real sk- key only on gateway
      │ JSON: index, level, confidence, type, evidence, is_road…
      ▼
AnalysisResult ──► AutoClassifier outcome (engine = cloud; fallback = null)
```

**Text-only description of the cloud path.** A photo stored in app-private storage is downscaled to a long edge of at most 1280 px, encoded as JPEG and base64. `CloudClassifier` then chooses one of two transports. In direct-key mode it sends an `Authorization: Bearer sk-...` header straight to the DeepSeek-compatible `/chat/completions` endpoint (model `deepseek-flash`). In gateway mode it sends `X-ST-Token: st:...` to the repository's Node.js gateway (`gateway/server.js`); the gateway validates the device token and then forwards the request to DeepSeek using the real `sk-` key held only on the server. The model returns JSON with `index`, `level`, `confidence`, `type`, `evidence` and `is_road`; `CloudClassifier` maps these into an `AnalysisResult` and hands it back to `AutoClassifier`, with `engine = cloud` and no fallback reason. The whole call shares one wall-clock budget (`TOTAL_BUDGET_MS = 20 000 − 500 ms`), starting before the image is read and encoded and covering connect, headers and body. On timeout or any cloud error, Auto mode returns the on-device result with a visible fallback reason, while Cloud-only mode reports an error instead of silently substituting the local result.

- The client never ships a third-party `sk-` key in gateway mode; the gateway validates the device token, applies model/field allow-lists and rate limits, then forwards with the server-side key.
- A single deadline starts before reading/encoding the image (`TOTAL_BUDGET_MS = 20 000 − 500 ms` safety margin); connection, header and body reads share it. On timeout or any cloud error in Auto mode, the local engine result is returned and the reason (`timeout`, `no_key`, `no_network`, `io`…) is shown to the user.
- Cloud-only mode never silently falls back: it reports the error and lets the user retry or switch to Auto.

### 6.4 End-to-end assessment and reporting data flow

```text
Capture/select/demo photo
   → AutoClassifier.run(path)
       ├─ Local / Auto fallback → OnDeviceClassifier
       └─ Auto or Cloud → CloudClassifier → (gateway) → DeepSeek
   → AnalysisResult (score, P0–P4, confidence, evidence, engine, fallback)
   → EvalLogger appends local CSV row
   → Report screen: user reads result, writes ≤500-char note, picks manual P0–P4
   → ReportFlow.submit:
         coordinates snapped to selected precision grid (CoarseLocation.round)
         effective grade = more severe of AI grade and manual grade
         low confidence / non-road → blocked
         P0/P1 or auto-report off → draft/local
         eligible P2–P4 → duplicate check (same user, 200 m, 24 h), five-report daily limit
         accepted → Report persisted in Room + Ticket created/updated
   → TicketService: nearest campus unit / external referral / 3-reporter escalation
   → PassabilityEngine re-evaluates affected segments (reports within 320 m, 72 h)
   → Map / Community screens reflect updated grades, ticket progress and leaderboard
```

**Text-only description of the end-to-end assessment and reporting flow.** The user supplies a photo (camera, gallery or synthetic demo scene). `AutoClassifier.run(path)` decides the engine: Local mode, or Auto without a usable cloud credential, runs `OnDeviceClassifier`; Auto with a usable credential, or Cloud-only mode, calls `CloudClassifier` and then the DeepSeek model (directly or through the gateway); failed cloud calls fall back to the on-device engine only in Auto mode. The resulting `AnalysisResult` contains score, P0–P4, confidence, evidence, engine and fallback reason, and `EvalLogger` appends one local CSV row (never uploaded). On the Report screen the user reads the result, writes an optional note of at most 500 characters and confirms a manual P0–P4 grade; the manual grade cannot be skipped. On submit, `ReportFlow` first snaps coordinates to the selected 50 m / 500 m / 1 km grid (`CoarseLocation.round`), takes the more severe of the AI grade and the manual grade as the effective grade, blocks low-confidence or non-road results, and keeps P0/P1 or automatic-reporting-off results as local drafts. An eligible P2–P4 result is checked against the same-user duplicate rule (200 m, 24 h) and the rolling five-report daily limit. If accepted, the report is persisted to Room and a ticket is created or updated by `TicketService`, which selects the nearest campus unit on campus or the external agency off campus, applies the campus-P4 external referral, and escalates to external referral when at least three distinct users report the same campus incident within 300 m (1 km off campus) and 72 h. `PassabilityEngine` then re-evaluates affected segments using reports within 320 m and 72 h, and the Forecast map, Community leaderboard and ticket progress reflect the update.

---

## 7. Security and privacy design

| Concern | Design |
| --- | --- |
| Who can enter | Consent gate before Google/email/demo entry; UM email-domain allow-list (`@siswa.um.edu.my`, `@um.edu.my`); local password hash; Google account email checked against the same domains |
| Secrets in the APK | No third-party API key in gateway mode; device token (`st:`) stored encrypted with Android Keystore AES-GCM; real key lives only on the gateway |
| Data minimisation | Local AI sends no images; cloud upload is downscaled and carries no account identifiers; weather/routing use fixed campus coordinates; demo positioning is default, real GPS is opt-in |
| Location privacy | Selected 50 m / 500 m / 1 km precision is applied to stored coordinates before persistence (`CoarseLocation.round`, idempotent grid snapping) |
| Identity in public views | Leaderboard anonymity masks nickname and avatar together while retaining score; demo mode never contacts a real agency |
| Network robustness | 8 s connect / 12 s read defaults plus one end-to-end 20 s budget; Cloud-only errors are explicit; Auto always explains fallback |
| Limits of the prototype | Local auth and simulated ticket routing are not production-grade; production needs server-side ID-token verification, UM SSO, real backend authorisation and migration testing |

---

## 8. Non-functional design mapping

| Requirement | Design mechanism | Verified by |
| --- | --- | --- |
| NFR-1 Performance & offline | Local rule engine; 20 s single cloud deadline; offline waypoint geometry; Room local store; visible fallback | [Non-Functional-Testing.md](Non-Functional-Testing.md) — timings, slow-response v2.1 and airplane-mode checks |
| NFR-2 Privacy & explicit consent | Local mode zero upload; downscale ≤1280 px; coordinate snapping; permission prompts; consent gate; anonymous leaderboard | [Non-Functional-Testing.md](Non-Functional-Testing.md) — traffic, upload field, precision tests |

---

## 9. Known design limitations and future work

- The local rule engine is uncalibrated on road rain photos (strict exact-grade 13.9% on the 36-image curated set); a model trained on labelled UM path photos is the main future work. The cloud engine was wired but not evaluated in the v2.1 AI run.
- No formal accessibility audit (TalkBack, font scaling, contrast) has been completed against WCAG 2.2.
- The demo uses local authentication, local-only tickets and simulated agency assignment; production requires a real backend, UM SSO/ID-token verification and secure sync.
- First-ever offline map-tile availability was not verified; the offline test followed an earlier online map load.
- Some internal identifiers and one legacy table (`bookings`) keep earlier names for database/API compatibility; user-visible behaviour is limited to the current rain-safety scope.
