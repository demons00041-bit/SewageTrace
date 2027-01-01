# SewageTrace History (Archived)

> Status: **historical archive**, not documentation for the current app. The current product is **UM RainPath (马大雨行)**.

## Overview

- **Product name**: SewageTrace (the project directory name UM-RainPath was used in the early stage)
- **Stage**: Early prototype of the WIA2007 course project, v1.0.0 – v1.2.0 (2026-10-17 to 2026-12-23)
- **Theme**: SDG 6 (Clean Water and Sanitation), campus water-pollution recognition and treatment tracking — take a photo → AI determines the pollution level (R0–R4) → a ticket is generated automatically → treatment progress is tracked.
- **Team and course**: Universiti Malaya · WIA2007 Mobile Application Development Group Project.
- **Evolution**: After campus research and a requirements review, the team fully refactored the theme from v2.0.0 on 2026-12-26 into **SDG 13 Target 13.3 · UM RainPath, a rainy-season campus path passability forecast and mutual-aid app**.

## What was kept and what was removed

- This file is the **only** SewageTrace record kept in the current repository.
- Flow screenshots from the SewageTrace period, the water-quality discharge standards asset (`standards.json`), the old developer handover README and the v1.x changelog have been removed from the current working tree. The three old release packages (`SewageTrace-demo.apk` / `SewageTrace-source.zip`) and their Releases have been deleted from GitHub Releases.
- The old code and screenshots can still be found in the Git commit history; this record is not updated with features of the current version.
- The `screenshots/` files mentioned in the archived log (`p01_*`–`p03_*`, `r01_*`–`r30_*`, `v12_*`, `v13_*`) have all been removed from the current repository and exist only in the Git history.

- Some internal identifiers in the current code (such as the `R0–R4` compatibility mapping, `Booking`, `AgencyType` and `EvidenceDim.EUTROPHICATION`) keep their original names for compatibility with the existing database/interfaces. Everything users see from them has been mapped to UM RainPath's rainy-season path features, and they are not SewageTrace assets.

## Original changelog (v1.2.0 – v1.0.0, archived)

## v1.2.0 — 2026-12-23 (versionName `1.2-demo`, versionCode 3)

This version deepens photo recognition, replaces the map with a real vector map, moves the scenarios to the UM campus,
and moves data from memory into a Room database. It merges PR #1–#5 (including bug fixes, UM student and staff accounts, and
real Google sign-in).

### 1. Photo recognition: scene description + five manual levels (PR #1, `8a745ce`)

- Added a **scene description** field to the recognition page: optional, up to 500 characters, live count, with a clear button.
  Text is kept when switching images and cleared on "Retake".
- Added a **five-level manual sewage level** selector (R0 none → R4 severe, green → red):
  mandatory, not preselected, showing only an "AI suggestion"; code + text + tick icon + bold border,
  so levels are not distinguished by colour alone.
- **Report routing changed to `max(manual, AI)`**: the manual level can only make a case more severe, never play down a serious one,
  which avoids missed reports caused by underestimation. The submit button is disabled with a prompt until a level is chosen.
- Data model: added `manualLevel` and `levelSource` to `Report`; `aiLevel`, `aiIndex` and `userAdjusted`,
  previously declared but unused, are now written; added the derived properties
  `displayLevel` (for display, manual first), `effectiveLevel` (for routing) and
  `levelMismatch` (manual ≠ AI, highlighted on the detail page). Added `rank` to `SeverityLevel`.
- The detail page shows "Manual level" and "AI level" side by side, with an orange notice card when they differ.
- **Fix**: English level names existed in two sets that were one level out of step (for the same R4 result, the card said Heavy while the AI suggestion said Severe);
  they are now unified. The English badge changed from `R4 Heavy` to `R4 Severe`; Chinese was not affected.

### 2. Map: hand-drawn Canvas → real vector map with MapLibre + OpenFreeMap (PR #2, `dbf491a`)

- The basemap now uses **MapLibre Native + OpenFreeMap** vector tiles: open source, no key, no cost,
  with a tilted 3D view and 2D switching. Dependency: `org.maplibre.gl:android-sdk-opengl:13.7.1`.
- Controls: overview, my location, zoom in/out, 2D/3D switch; the zoom range is hard-limited to 3–19.
- Layout: full-screen map + filter chips at the top + draggable bottom panel; tapping a marker flies the camera to it and opens a detail card.
- The attribution is tappable and opens the OSM copyright page.
- **Offline degradation**: if the basemap fails to load, a message and a retry button are shown, and the list below remains usable.

### 3. Two-tier handling on the UM campus (PR #2, `6f5b924`)

- Added `data/Campus.kt`; the campus boundary and routing rules are defined only here.
- When a report is within 1.4 km of the UM campus, it goes first to the nearest campus unit
  (JPPHB / UM Sustainability Centre / Residential College Management Office). It is referred to an external agency if either condition is met:
  ① graded **R4** manually or by AI (copied as soon as the ticket is created); ② corroborated by ≥3 different users within 300 m and 72 h on campus.
  After referral the campus unit remains the lead and the external agency only assists; the ticket detail shows "External support" separately.
- Added 4 campus units (3 functional departments + the Faculty of Science teaching laboratory, where sample testing can be booked);
  all 6 original external agencies are kept.
- Demo scenes carry coordinates: Tasik Varsiti, the residential college drain and Sungai Pantai are on campus;
  the Klang River industrial section and Sungai Kerayong are off campus.
- 7 preloaded reports (4 on campus / 3 off campus), 2 of them at Tasik Varsiti within 72 h:
  reporting once more with the "Algae and foam" scene demonstrates "3-person corroboration → escalation → referral to an external agency" live.
- The map frames the campus on first open (pink dashed line), and an "On campus" filter was added.
- **Fix**: opening the processing log of an escalated ticket crashed the app (the string format used `%1$d` but received a string).

### 4. Room persistence + create/read/update/delete for map markers (PR #2, `01f8acf`)

- **Persistence**: 5 Room (SQLite) tables, `users` / `reports` / `tickets` / `ticket_logs` /
  `bookings`; agencies are static configuration and are not stored in the database. Data remains after the process is killed and the app is reopened.
  The table structure and design trade-offs are described in the comment at the top of `data/db/AppDatabase.kt`.
- No changes for callers: the lists in `DemoRepo` were replaced with `PersistentList`; writes within 250 ms are merged into one
  background transaction, and data is written immediately when the app goes to the background.
- Log text is stored as a **resource name** rather than an `R.string` integer ID, so old logs do not show the wrong sentence after recompilation.
- Added "Reset demo data" to the profile page. Tapping it before recording a video is recommended; otherwise time-dependent demos will stop working.
- **Map markers (option B: marker = your own report point)**:

  | Action | How to use | Rules |
  |---|---|---|
  | Create | Long-press the map → enter name, manual level, description | Creates a photo-free draft (`engine = manual`); no ticket, not counted towards the daily limit, not included in duplicate checks or multi-user corroboration |
  | Edit | Tap your own point → Edit | Name, manual level and description can be changed; routing for photo records still uses `max(manual, AI)` |
  | Move | Tap your own point → Move → drag the map to align the crosshair → Confirm | Only points **not yet in a ticket** can be moved |
  | Delete | Tap your own point → Delete → Confirm | Same as above; a location already in a ticket is evidence |

- Filter markers by pollution level (R4–R0); "View on map" on the record detail page focuses at zoom level 16.
- Other people's drafts are not shown; your own points have a thicker outline, and drafts are semi-transparent.
- **Fix**: other people's drafts were also counted towards multi-user corroboration; only records actually reported are counted now.
- 19 unit tests: `MarkerAndCampusTest` (10) and `PersistenceMappingTest` (9).

### 5. Version number (PR #3, `1d121ec`)

- `versionCode` 2 → 3, `versionName` `1.1-demo` → `1.2-demo`.

### Artifacts

| File | Size | SHA-256 |
|---|---|---|
| `UM-RainPath-demo.apk` | 63,699,783 bytes (60.7 MiB) | `173A68239B0B71257CFFC33B8FFCADE4E539E1E4EC8D59ECA84A5E7885DAB01E` |

- Debug build, APK Signature Scheme v2, zipaligned; minSdk 26, targetSdk 37.
- **The APK grew from about 20 MB to about 64 MB**: the MapLibre native library `libmaplibre.so` is packaged once for each of 4 ABIs
  (`arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`), at about 10 MB each.
  A release version can be slimmed down by splitting per ABI (App Bundle).

### Verification record (2026-12-23)

| Item | Result |
|---|---|
| `./gradlew :app:testDebugUnitTest` | All 19 passed (0 failures, 0 errors) |
| `./gradlew :app:assembleDebug` | BUILD SUCCESSFUL |
| APK installed on emulator (API 37) | Succeeded, `versionName=1.2-demo`, `versionCode=3` |
| Launch | Opens the sign-in page; `topResumedActivity` is `.ui.MainActivity` |
| Map tab | MapLibre basemap renders normally, with `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors` at the bottom |
| Long-press to add a marker | The "New marker" dialog opens, showing `3.11360, 101.65538 · On campus`; with no level chosen, the button says "Choose a level to save"; saving succeeds after choosing R2 and entering a name |
| Persistence | After `am force-stop` and reopening, the marker is still there; the Room database has 5 business tables, with 8 rows in `reports`, including `m-mxzs7ef4` / `Tasik Varsiti` / `R2` / `engine=manual` / `status=DRAFT` |
| Photo recognition (scene description + manual level) | Scene "Moderate · algae and foam" → index 72, R4 Severe, on-device engine `rule-engine-1.1.0`; cannot submit without a manual level; submitting after choosing R2 is rejected with "Already reported within 24 hours: Tasik Varsiti · north bank" (preloaded data, expected behaviour) |
| Source and APK consistency | 512 entries fully identical; 5 assets JSON files differ only in CRLF line endings and are byte-identical after normalisation |

### 6. Bug fixes and feature completion (PR #4, 6 commits including `32a557f`)

- **Cloud evidence crash**: the display crashed when `noteResId = 0`; it now uses `null`, and the new `resolveEvidenceNote` handles resource IDs, key names and free text from the cloud.
- **Booking**: fixed the state not being reset for duplicate time slots; "Reschedule" now actually works (`ReportFlow.rescheduleBooking` + `startReschedule`).
- **Tickets**: visual re-checks are isolated per ticket (`resolveResults` Map, no more cross-talk) and now use real photo re-checks (`CameraCapture` + permission request).
- **Level display**: the record list, statistics and leaderboard consistently use `displayLevel` / `effectiveLevel`; statistics and rankings exclude drafts.
- **Feedback cards**: the 4 feedback actions on the ranking page are tappable and open a dialog where notes can be entered.
- **Accounts**: supports `@siswa.um.edu.my` and `@um.edu.my`; added UM email + password sign-in (local SHA-256); the Google selector dynamically lists registered UM email addresses; added a `passwordHash` column in Room v2.
- **AI**: cloud-only mode strictly reports errors without falling back (`CloudException`); the `no_gateway` message is localised.
- **Location**: added optional real GPS (`LocationHelper` + settings switch), off by default.
- **Other**: aligned `agencies.json` with `DemoRepo` and synchronised version numbers; added `BugFixesTest` (9 tests), for 28 unit tests in total.

### 7. Real Google sign-in (PR #5, `a08bef2`)

- Introduced Android **Credential Manager + Google ID** (`credentials:1.5.0`, `credentials-play-services-auth:1.5.0`, `googleid:1.1.1`).
- `GoogleAuthHelper.kt`: reads `GOOGLE_WEB_CLIENT_ID` from `local.properties` (injected through `resValue`);
  automatically degrades to the demo account selector if it is not configured; the terms must be ticked before sign-in; signing out clears the Google session.
- The returned email goes through a UM domain check (students `@siswa.um.edu.my` / staff `@um.edu.my`).
- Added 1 unit test, for **29** in total.

### Known limitations (from the individual PRs)

1. Moving a marker uses "crosshair positioning" (dragging the map to align with the screen centre) rather than dragging the point directly, which differs from the "drag" described in the requirements document.
2. Campus unit names follow UM's actual structure, but **coordinates and phone numbers are placeholders**; replacing them with real points before recording a video is recommended.
3. The database is rebuilt whenever the table structure changes (a demo-version approach); a release version needs data migrations.
4. Demo photos are still placeholder images generated by `DemoPhotoFactory`; replacing them with real campus photos later is recommended.
5. `v12_*` / `v13_*` have been added to `screenshots/` (MapLibre map, markers, manual levels, feedback, etc.);
   `r01_*`–`r30_*` are still the old v1.1 images, kept for comparison.
6. The ID Token from Google sign-in currently only goes through a local domain check and is not sent to a back end for verification; passwords use local unsalted SHA-256. Both are demo implementations.

---

## v1.1.0 — 2026-11-06 (versionName `1.1-demo`, versionCode 2)

- Photo capture now actually opens the system camera: requests `CAMERA` at runtime, using `ACTION_IMAGE_CAPTURE` + `FileProvider`;
  a guidance card is shown if permission is denied; added "Choose from gallery"; captures smaller than 1 KB are treated as failed.
- Accounts are limited to UM students: sign-in uses `Sign in with Google`, and registration requires
  `studentID@siswa.um.edu.my`; other domains are rejected.
- Fixes: the same photo was analysed twice; the reason for a rejected report was hard-coded in English and now follows the UI language.

---

## v1.0.0 — 2026-10-17 (versionName `1.0-demo`, versionCode 1)

First installable demo version: four tabs (Recognise sewage / Map / Community / Me), pollution index and R0–R4 levels,
automatic reporting and 8-stage ticket progress, map and booking for in-person sample testing, city and national leaderboards, English and Chinese,
DeepSeek cloud recognition and the reverse-proxy gateway.

---

This is a demo project, not a statutory testing tool. Recognition results score how visually abnormal an image looks; they are unrelated to national standard limits
and must not be used as a basis for law enforcement. Agency names and ticket data are fictional.
