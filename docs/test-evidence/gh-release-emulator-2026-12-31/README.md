# GitHub Release APK — emulator verification (31 December 2026)

**Purpose:** download the published APK from GitHub Release `v2.1` (do not trust a local build), install it on the `UmRainPath_AVD` emulator, and exercise the flows that were previously unverified or only code-reviewed.

## 1. Artifact downloaded

- Command: `gh release download v2.1 --repo demons00041-bit/UM-RainPath --pattern UM-RainPath-v2.1-demo.apk --dir _qa_tmp/gh-download --clobber`
- File: `UM-RainPath-v2.1-demo.apk` — 65,017,663 bytes
- SHA-256: `669560B81A29DADBC1E2D24F753CD512AFA991E44118176CC695BAD61D22E7CB` — matches `docs/Submission-Manifest.md` §1–§2 and the published GitHub asset digest.
- Package on device after install: `com.umrainpath.app`, `versionName=2.1-demo`, `versionCode=5`, `firstInstallTime=2026-12-31 15:44:46 UTC`.

## 2. Emulator and install notes

- AVD: `UmRainPath_AVD` (local folder `UM RainPath/avd/UmRainPath_AVD.avd`, on D:), Android 17 / API 37, `google_apis_playstore_ps16k/x86_64`, 1080×2424 at 420 dpi, 4 vCPU, headless (`-no-window -no-snapshot -no-boot-anim -gpu swiftshader_indirect -port 5554`).
- The AVD already contained an older install signed with a different debug certificate, so `adb install -r` returned `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. The old package was uninstalled and the **GitHub-downloaded APK was installed clean** (app data from the 29 Dec session was discarded).
- Host note: the emulator was started with all Android user/home paths on D: (a PowerShell read-only `$HOME` variable clash initially sent the emulator to `C:\Users\50439`; renamed to `$dhome`, after which no C-path errors occurred). That is a test-host detail, not an app finding.
- First `am start -W` after install: `LaunchState: COLD`, `TotalTime: 3289 ms` (first boot-time launch after install; not part of the 10-run NFR-1 series).

## 3. Results (all on the GitHub-downloaded APK)

| # | Flow / check | Observed result | Evidence |
|---|---|---|---|
| 1 | Consent gate — tap “Sign in with Google” with checkbox unticked | Blocked; message **“Please accept the notice before continuing”** | `02_google_no_consent.png/.xml` |
| 2 | Consent ticked + Google tap with no `GOOGLE_WEB_CLIENT_ID` in this build | Dialog titled **“Choose a UM Google account”**, description: **“Demo fallback dialog when Google OAuth is not configured.”** Shows demo account `Aisyah Rahman (a12345678@siswa.um.edu.my)`; choosing it signs in as the demo user. This is the documented fallback, **not** a real Google login. | `03_google_consented_demo_picker.png/.xml` |
| 3 | Home after demo sign-in, online | `UM 24.7°C`, `Live · 1m sync`, `0.1 mm/h · 67% rain · Synced 15:45:25 · auto 1m`; MapLibre map loaded; 10 road segments in sheet. | `04_home_after_demo.png/.xml` |
| 4 | Demo P4 scene (“Tasik Varsiti low path”) → local classifier | Index **86/100**, **P4 Impassable**, confidence **Medium**, hazard “Deep flash flood / submerged path”, model `rain-rule-2.0.0`, banner “No DeepSeek key configured, so the on-device road engine was used.” | `06_after_demo_capture_tap.png/.xml` |
| 5 | Manual P4 + auto-file + 50 m default → Confirm | Report `r-mybqkmp7-794` persisted (`IN_TICKET`, local, R4/86) and ticket `t-mybqkmp7` created: agency **UM Security & Flood Response**, stage `SUBMITTED`, progress **0%**, `reportCount=1`, `escalated=0`, `referredAgencyName=KL Flood & Civil Defence Response`. DB after: 8 reports, 8 tickets. Ticket detail shows “Severity P4 (Impassable) on campus: referred to KL Flood & Civil Defence Response for joint response while campus unit leads.” This is the campus-P4 automatic referral, not witness-count escalation. | Ticket detail: `13_ticket_detail.png/.xml`; DB copy inspected with SQLite (`_qa_tmp/emulator-run/inspect_db.py`) |
| 6 | FR4.3 re-check using **“Re-check with dry-path sample (demo)”** on ticket `t-mybqkmp7` | Result: **“Still muddy / wet — Index 34 · grade P2 · confidence 66% — Engine: local”**. The path was **not** cleared and progress stayed 0%. The positive branch “photo scores below 30 → clearance advances” is **still not verified**: the built-in clean/dry sample still scores 34 on this APK. | `15_recheck_dry_sample.png/.xml` |
| 7 | Low-confidence photo gate — demo scene “Low confidence · photo of a screen” | Result: Index **25/100**, **P1 Damp**, confidence **Low · Too blurry, dark, or obstructed. Result is indicative only.** Selecting manual **P3** and tapping “Confirm & report hazard” did **not** create a ticket. DB: report `r-mybqngo4-275`, status `DRAFT`, level `R1`, aiLevel `R1`, manualLevel `R3`, `ticketId=null`, confidence `LOW`, engine `local`; reports 8→9, tickets stayed 8. UI panel: **“Not filed — Confidence is low, so no maintenance ticket was opened to prevent false alerts. It is saved locally — retake with better lighting and a kerb or drain in frame.”** + “Back to retake”. | `19_low_confidence_screenshot_scene.png/.xml`, `22_low_conf_message_scrolled.png/.xml`; DB inspection |
| 8 | Offline after an online session — airplane mode on, `svc wifi/data disable`; `Active default network: none`; force-stop + cold launch | `TotalTime: 1654 ms`; Home shows **“Offline · fallback”**, `UM 31.5°C`, `0.0 mm/h · 10% rain`. MapLibre still draws the **previously cached** campus map and route lines. Summary chips: 3 passable / 4 caution / 3 avoid. Tasik Varsiti Lakeside Trail now **P3 / 58 / “3 recent report(s)”**, reflecting the newly submitted report. Airplane mode was then disabled and default network restored. | `23_offline_home.png/.xml` |
| 9 | Post-condition | No `FATAL EXCEPTION` in logcat during flows; app remained foreground after launch and tab switches. | — |

## 4. What this does and does not prove

- **Proved on the published APK:** clean install and cold start on API 37; demo fallback gating and consent; local classifier UI for a P4 scene (index 86); report → ticket creation with campus-P4 external referral; low-confidence UI block saves a DRAFT and creates no ticket; offline cold start after a cached session shows fallback weather/forecast and cached map tiles; report submission increases the nearby Tasik segment to P3/58 with “3 recent report(s)”.
- **Not proved:** real Google OAuth (the APK has no Web client ID → demo fallback only); any DeepSeek/cloud call (no working API key); FR4.3 positive `<30` auto-clear (dry sample returns 34); first-ever offline launch with **no** cached tiles was not tested on the emulator (but is covered by the real-device fresh-install test); Android instrumented `androidTest` suite was not run.
- **Minor observation:** after tapping “Confirm & report hazard” the screen stayed on the form (the generated report/ticket card sits below the fold); the data layer completed correctly (DB verified). This may be worth a UI polish note rather than a functional failure.

## 5. Files in this folder

- `01_auth.png/.xml` — first screen after install.
- `02_google_no_consent.png/.xml` — blocked Google tap without consent.
- `03_google_consented_demo_picker.png/.xml` — demo fallback dialog after consent.
- `04_home_after_demo.png/.xml` — Home with live weather after demo sign-in.
- `05_report_tab.png/.xml` — Report tab with demo scenes.
- `06_after_demo_capture_tap.png/.xml` — local P4 result (86, Medium).
- `13_ticket_detail.png/.xml` — created ticket `t-mybqkmp7` with agency and external referral.
- `15_recheck_dry_sample.png/.xml` — FR4.3 dry-path re-check result (Index 34, P2, local).
- `19_low_confidence_screenshot_scene.png/.xml` — low-confidence scene result (25, P1, Low).
- `22_low_conf_message_scrolled.png/.xml` — “Not filed … saved locally” panel.
- `23_offline_home.png/.xml` — airplane-mode cold launch with cached map and fallback weather.
