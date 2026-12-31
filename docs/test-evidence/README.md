# Emulator test protocol

[Results and verdicts](../Non-Functional-Testing.md) · [Functional requirements](../Functional-Requirements.md) · [Supplemental v2.1-demo session (31 Dec 2026)](v21-supplemental/README.md)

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
