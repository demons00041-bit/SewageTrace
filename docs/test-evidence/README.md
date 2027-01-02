# Emulator test protocol

[Results and verdicts](../Non-Functional-Testing.md) · [Functional requirements](../Functional-Requirements.md) · [Supplemental v2.1-demo session (31 Dec 2026)](v21-supplemental/README.md) · [GitHub APK emulator verification (31 Dec 2026)](gh-release-emulator-2026-12-31/README.md) · [TD Tech M40 real-device verification (31 Dec 2026)](real-device-tdt-m40-2026-12-31/README.md) · [Cloud API evaluation (1 Jan 2027)](cloud-ai-eval-2027-01-01/README.md) · [Interview recordings log (2 Jan 2027)](../research/stakeholder-interviews/RECORDINGS-LOG.md)

## Build and device

| Item | Recorded value |
| --- | --- |
| Test date | 27 December 2026, UTC |
| App | UM RainPath 2.0-demo (4), debug APK, `com.umrainpath.app` |
| Revision | [60a8d83](https://github.com/demons00041-bit/UM-RainPath/commit/60a8d83d73c270435e85d7b32c36dcddb340b9ca) |
| APK SHA-256 | `c67ba33305e25097f39ff0ac912a8f28fa8071a13e50a85a401f70882b1b9651` |
| Toolchain | JBR 25.0.3, Gradle 9.6.0, Android SDK 37.0, Build Tools 36.0.0 |
| Emulator | Android Emulator 37.2.12.0, Medium Phone profile, Android 17 (API 37), Google Play x86_64, build CE2A.260420.019 |
| Display and host | 1080 × 2400, 420 dpi, four virtual CPU cores, 4096 MB RAM, Windows Hypervisor Platform, host GPU |
| Test data | Bundled demo account and incidents, simulated camera, app-generated rain scene and fixed UM coordinates. No student photos, real credentials or production AI service. |

Run `./gradlew :app:assembleDebug` inside the inner `UM-RainPath/` directory. On this Windows host the build also used `-Pandroid.overridePathCheck=true` for a Unicode path. Install the debug APK in a fresh test AVD. The app code and network timeouts were unchanged. Separate Android instrumentation exercised the installed debug app for the service-level checks.

## Timing measurements

Each series has ten sequential observations. Calculate the median as the mean of sorted values 5 and 6. Nearest-rank P95 is observation 10, the maximum in this small sample. Compare unrounded times against the limits. Host and emulator timestamps identify runs. Durations use one clock per measurement.

1. **Cold start and map.** Complete demo sign-in and open Forecast once on Wi-Fi. Before each start, force-stop the package, wait one second and verify no process remains. Run `adb shell am start -W -n com.umrainpath.app/.ui.MainActivity`. Record Android's `TotalTime` for a `COLD` launch. Retain app data and map caches between runs.
2. **Map visibility.** Start a host monotonic timer before the start command. Poll full-screen PNGs after the command returns. Stop at the first frame showing both filters and campus markers. The elapsed time includes ADB and capture overhead. It bounds first visibility from above and does not measure completion of every tile or live weather update.
3. **Local recognition.** In Report, use Auto mode without a key. Open the first P4 demo scene once to prepare the image. For each measured run, tap Retake, check that the previous score disappeared, then time the next Capture tap to the first screenshot with the red result score. Require one new `EvalLogger` entry. Its `latency_ms` measures the classifier alone. The UI measurement excludes human and camera capture time.
4. **Timeouts.** Use the same generated JPEG through `AutoClassifier().run(path)` without a scene prior. In Auto mode, configure a dummy gateway marker on a validated emulator network. Measure elapsed time around the entire call, including encoding, the attempted request, local fallback and logging. Read the engine and fallback reason from the returned outcome. Leave 300 ms after each call before sampling transmitted bytes. An additional UI run exercised the timeout message.

### Frame detection

Coordinates refer to the full-size portrait screenshots. These checks are specific to this display, theme and seeded data.

| Signal | Pixel region (left, top, right, bottom) | Detection rule |
| --- | --- | --- |
| Forecast filter controls | (20, 415, 1035, 649) | More than 5,000 pixels of `#0E7490` |
| Map markers | (0, 660, 890, 1420) | At least 120 pixels of `#10B981` and at least 120 combined pixels of `#F97316` or `#DC2626` |
| Result score | (75, 1140, 300, 1260) | More than 2,000 pixels of `#DC2626` after capture, fewer than 1,000 before capture |

The [startup CSV](timing/startup.csv) gives the start of the last negative frame and the end of the first positive frame. Inspect [map run 4](performance/map-run-04.png) and [local run 6](performance/local-run-06.png) for the slowest observed frames.

### Gateway conditions

| Series | Receiver behaviour |
| --- | --- |
| [Connection attempt](timing/connect-timeout.csv) | The host alias did not reach the receiver. No request body arrived. The elapsed times are consistent with the 8 s connect setting. |
| [Silent receiver](timing/read-timeout.csv) | Forward emulator loopback to a host-only HTTP receiver with ADB reverse. After reading each request, wait 24 s without replying. The [request metadata](privacy/image-requests.csv) confirms receipt. |
| [Slow response](timing/slow-response.csv) | Send HTTP 200 headers immediately with a two-byte body length. Wait 10 s, send and flush the first byte, then wait 14 s before attempting the last byte. Compare against the [server timing log](timing/slow-server.csv). |

The threshold applies to the entire call. Separate connect and read limits cannot guarantee that deadline. A late first byte can start a new wait for the next byte.

## Privacy and offline checks

- **Local traffic.** Use local mode with a configured test gateway and a validated cellular connection. Keep the map activity closed. Run ten classifications under the app UID and read Android `TrafficStats.getUidTxBytes` before and after each. Use the emulator console's `network capture` command with one control ping before and one after the batch. Count POSTs independently at the local receiver because the capture does not cover the ADB tunnel. The [capture viewer](privacy/traffic.png) renders the decoded PCAP rows and UID counters. The [frame export](privacy/packet-summary.csv) omits packet payloads and addresses.
- **Upload fields.** Decode the image part of each of the ten read-timeout requests at the test receiver. Inspect dimensions, format, EXIF entry count and top-level JSON keys. Check for the demo user ID, display name, UM email suffixes and campus-centre coordinate strings. Retain only metadata. This is a check of these fixtures and fields.
- **Public coordinates.** With the emulator offline, a separate test process recorded the HTTPS URLs at construction and stopped each connection before transmission. Exercise the three forecast horizons with their default coordinates and the ten routing segments on both endpoints. The [deduplicated URL list](privacy/service-urls.csv) contains the requests built by the app. MapLibre tile traffic was outside this check.
- **Offline operation.** Enable airplane mode, verify that no default network remains, then cold-launch the app. Select Heavy Rain Test and request a covered route from FSKTM to the library. Capture an emulated image and select the P4 demo scene. Check the [app log excerpt](performance/fallback-log.csv) and [device state](privacy/device-state.txt). The AVD had previously loaded the online map.
- **User controls.** Check the notice gate before entering the demo account. Exercise all three precision choices, deny GPS permission, enable anonymity and compare All Zones before and after the change. Restart and check both selections again. Use a local manual draft at the public UM reference point to check whether the stored location changes at 1 km precision.

## Supplemental v2.1-demo session (31 December 2026)

The original protocol above describes the 27–28 December 2026 v2.0/v2.1 runs. A follow-up hands-on emulator session on `UM RainPath-v2.1-demo.apk` added UI, offline, real-UM-photo AI and accessibility records; see [v21-supplemental/README.md](v21-supplemental/README.md). Key additions: FR4.3 re-check/dispute with the demo ticket; password sign-up/sign-in consent screenshots; offline relaunch/route/local-demo evidence; an exploratory 11-real-UM-photo local-engine evaluation (exact 0/11; limitations stated); and TalkBack/font-scale/contrast checks with actionable defects (AuthScreen light-theme input contrast, status colours, unlabeled icon controls, missing chip selected-state semantics, clipped weather line at 1.5×).

## Final JVM unit-test re-run (31 December 2026)

The final source revision `bc72892` was re-tested with `gradlew.bat testDebugUnitTest --rerun-tasks --no-build-cache --no-watch-fs --console=plain` (JDK 25): **51 tests, 0 failures, 0 errors, 0 skipped** across 6 classes, `BUILD SUCCESSFUL`. JUnit XML, Gradle HTML report and the full command log are archived in [unit-tests/](unit-tests/README.md). The build identity and APK SHA-256 are recorded in [Submission-Manifest.md](../Submission-Manifest.md). This is a JVM unit-test re-run; the existing emulator/instrumented records above were not re-measured on that APK in the same session.

## GitHub-downloaded APK verification (31 December 2026)

The published `v2.1` asset was downloaded again from GitHub Release and installed on both a fresh emulator (`UmRainPath_AVD`, Android 17 / API 37) and the **TD Tech M40** real phone (`EVER521B05000991`, Android 10 / API 29, arm64-v8a). Download hash matched `docs/Submission-Manifest.md` §1–§2 (`669560B8…22E7CB`).

- **Emulator** — [gh-release-emulator-2026-12-31/README.md](gh-release-emulator-2026-12-31/README.md): consent gate, demo fallback, online Home, local P4 index 86 → report/ticket with KL external referral, FR4.3 dry-path recheck still index 34/P2 (positive `<30` branch still unverified), low-confidence photo scene → manual P3 saved as DRAFT with no ticket and “Not filed … saved locally” message, offline cold launch after cache shows fallback weather + cached map tiles.
- **Real TD Tech M40** — [real-device-tdt-m40-2026-12-31/README.md](real-device-tdt-m40-2026-12-31/README.md): fresh install of the GitHub APK, cold launch 1952 ms, consent gate, demo sign-in, phone already offline in airplane state; Home shows `Offline · fallback`, forecast list works, **fresh-install base map is blank (no cached tiles)**; local P4 index 86 → report `r-mybqsxz0-209` + ticket `t-mybqsxz0` with KL external referral persisted in Room DB; no crash.
- **Still open from that published build:** real Google OAuth on the published APK (it has empty `GOOGLE_WEB_CLIENT_ID`; a local rebuild with a real Web Client ID exists — see below), in-app cloud AI path, FR4.3 positive clearance branch (dry sample still 34), route-preference difference. The instrumentation `androidTest` suite was later run on 1 January 2027 — see below. See [Submission-Manifest.md](../Submission-Manifest.md) §5.

## Cloud AI host-side evaluation (1 January 2027)

The 书生·端砚 Token Plan key was used for a **host-side API harness** (not in-app end-to-end) on the same 36 curated images. `Sage-S2.1-Flash`: 36/36 HTTP 200 and parsed; strict pass **21/36 = 58.3%**; exact grade 16/29 = 55.2%; within ±1 grade 25/29 = 86.2%; MAE 0.586 levels; latency median 10.4 s, max 19.6 s. Eight requests exceeded the app's 12 s read timeout and would fall back on-device in the current build. A **repeat run** later the same day produced **identical predicted levels and pass for all 36 samples** (same 21/36, 16/29, 25/29, MAE 0.586) but latency varied: min 4.9 s, median 9.1 s, p90 12.8 s, max 25.2 s; 7/36 > 12 s, 4/36 > 15 s, **2/36 > 20 s** (samples 2 and 35). `deepseek-v4.1-flash-1214` returned empty content with `finish_reason=length` at `max_tokens 2000` (2,000 reasoning tokens; 5,913 reasoning characters) in a one-sample pilot. Record, raw responses and caveats: [cloud-ai-eval-2027-01-01/README.md](cloud-ai-eval-2027-01-01/README.md).

## Local Google-enabled rebuild (1 January 2027)

A new debug APK was built locally with a real Google Cloud OAuth Web Client ID (project `MAD2007`, app name `UM RainPath`, External/Testing, test user `25057798@siswa.um.edu.my`; package `com.umrainpath.app` with debug SHA-1 registered as an Android client). `local.properties` is git-ignored and the Web Client ID is embedded in the APK's `resources.arsc`. This rebuild is **not committed and not uploaded to GitHub Release**. It was installed on the TD Tech M40 on 1 January 2027; tapping **Sign in with Google** reached the real Credential Manager path but failed because the phone has **no Google Play Services / Play Store packages** (`getCredentialAsync no provider dependencies found`; logcat `requires the Google Play Store, but it is missing`). Real Google sign-in therefore remained unverified on the phone; see [real-google-phone-2027-01-01/README.md](real-google-phone-2027-01-01/README.md). That 00:53 rebuild (66,326,508 B, `4B5932…58C7`) was later superseded: it was signed by a debug keystore whose SHA-1 was not the registered Android OAuth client's, and a rebuild signed by the registered keystore (65,017,735 B, `2125E80C…2A96C`) completed real Google sign-in on the emulator — see the last section. Build identity and remaining open items are recorded in [Submission-Manifest.md](../Submission-Manifest.md).

## Android instrumentation tests (1 January 2027)

On `emulator-5554` (`UmRainPath_AVD`, Android 17 / API 37, `sdk_gphone16k_x86_64`) with the local debug APK and fresh `app-debug-androidTest.apk`, the three `androidTest` classes were executed: **5 tests, 0 failures**. `AiPerfEvaluationTest` 1/1 OK (36 rows; `passed_strict=5`); `Nfr2PrecisionTest` 2/2 OK (grid shifts 10.1 m @ 50 m, 188.4 m @ 500 m, 206.7 m @ 1000 m); `Nfr1DeadlineTest` 2/2 OK (10 slow-response trials all `reason=timeout`, elapsed 19,519–19,630 ms ≤ 20 s, median 19,550 ms). Logs and pulled CSV/JSON: [androidtest-2027-01-01/README.md](androidtest-2027-01-01/README.md).

## Real Google sign-in check on TD Tech M40 (1 January 2027)

The Google-enabled local APK was installed on the phone (`adb install -r` Success). After signing out, the Auth screen showed the real **Sign in with Google** button; with consent ticked the app displayed `Google sign-in failed — check network and OAuth SHA-1 setup (getCredentialAsync no provider dependencies found …)` instead of the old demo fallback. The phone has zero packages matching `gms|vending|gsf|google`; logcat confirms `GooglePlayServicesUtil: com.umrainpath.app requires the Google Play Store, but it is missing.` The phone cannot complete real Google sign-in without GMS; evidence (screenshots + device log): [real-google-phone-2027-01-01/README.md](real-google-phone-2027-01-01/README.md).

## GMS install attempt on TD Tech M40 (1 January 2027)

microG Huawei edition `v0.3.19.252432-hw` was installed first and rejected by the app's Play-services check (`requires Google Play services, but their signature is invalid`), then uninstalled. Official `com.google.android.gms` **26.43.30 (100400-1006944126)** and `com.android.vending` **52.9.21-24 [0] [PR] 968642861** were then installed with `adb install -r` (`Success`). After relaunching the app, tapping the real **Sign in with Google** button now shows **“No Google account available on this device (ensure Google Play Services is signed in)”** — the provider/signature error is gone and Credential Manager reaches GMS. The phone has no active network (Wi-Fi disconnected, mobile data off) and Play Store crashes on launch (`Failed to load configurations for FinskyApp`). **Real Google sign-in is still unverified on the phone** (it was later verified on the emulator — see the last section). Record: [real-google-gms-install-2027-01-01/README.md](real-google-gms-install-2027-01-01/README.md).

## In-app cloud end-to-end, FR4.3 positive branch and route preference (1 January 2027)

On `emulator-5554` with the local Google-enabled rebuild: the app was put in **Gateway mode** (`st:…` device token, gateway URL `http://192.168.100.177:8787`, model `Sage-S2.1-Flash`) talking to the host `gateway/server.js` + local shim → real TokenPlan endpoint. Connection test `Gateway OK · Sage-S2.1-Flash · quota 48`. A demo-scene Capture returned HTTP 200 in **8,828 ms** with prediction **index 62 / P3 / low confidence** (app showed 62/100, P3, Low); Confirm applied the low-confidence gate and saved `r-mybv846k-778` as `DRAFT`, `engine=cloud`, no ticket. FR4.3: “Re-check with dry-path sample (demo)” on ticket `t-demo-6` used the cloud path and returned **index 8 / P0** (3,262 ms) → “Path looks clear … Engine: cloud”; ticket progress **55 → 70** with a new `ticket_logs` row. Route preference under Heavy Rain Test, **KK5 → TASIK**: Covered walkways **26 min · 100% covered · worst P3** vs Avoid mud & floods **21 min · 24% covered · worst P4** vs Balanced **21 min · 24% covered · P4** (FSKTM → LIBRARY and LIBRARY → ENGINEERING were identical under all three). Record, screenshots, UI XML, redacted shim log and DB rows: [in-app-cloud-e2e-2027-01-01/README.md](in-app-cloud-e2e-2027-01-01/README.md).

## Real Google sign-in on the emulator (1 January 2027)

On `emulator-5554` (Android 17 / API 37, GMS 26.49.34, Play Store 55.1.15) with the account `25057798@siswa.um.edu.my` (`Jun Jiang`) added to GMS through Play Store sign-in (the user completed the 2FA prompt on their Xiaomi 13 Ultra), the rebuilt local APK (65,017,735 B, SHA-256 `2125E80C…2A96C`, signer SHA-1 `DA:5F:D1:…:CC` = the registered Android OAuth client) completed **Sign in with Google** end-to-end: Credential Manager `GetSignInWithGoogleOption` → GMS `GoogleSignInActivity` “Choose an account to continue to UM RainPath” → Google consent “Allow Google to sign you in to UM RainPath” → Agree and share → Home (`UM 24.5°C · Live · 1m sync · Synced 19:19:18`, Road Forecast 10) → Me tab **Jun Jiang · FSKTM · 25057798@siswa.um.edu.my**. Session pref `u-myby6hx6`; Room `users` row `('u-myby6hx6','Jun Jiang', isDemoUser=0, '25057798@siswa.um.edu.my', 'FSKTM','covered', 1798744747579)`. The earlier 00:53 rebuild failed with `UNREGISTERED_ON_API_CONSOLE` / `Account reauth failed` because its signer `7A:14:87:…:07:B0` (from `_qa_tmp\android-home\debug.keystore`) was not the registered `DA:5F:D1:…:CC`. Screenshots, UI XML and logcat extract: [emulator-google-signin-2027-01-01/README.md](emulator-google-signin-2027-01-01/README.md).
