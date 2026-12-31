# UM RainPath non-functional test results

**27 December 2026 · Android 17 (API 37) · Medium Phone emulator · 2.0-demo (4) · `60a8d83`**

The app opened the map and returned local results within the specified limits. **The 20-second fallback deadline failed in all ten slow-response trials.** In the privacy checks, local mode sent no image requests. Selecting 1 km changed the precision setting but left the original coordinates in a local draft.

> **v2.1 re-measurement (28 December 2026, `2.1-demo`, versionCode 5)** — after fixing both defects:
> - **NFR-1 slow-response deadline:** 10/10 trials now within 20 s, median **19,506 ms**, max **19,517 ms**, all
>   returned `timeout` and fell back to the local engine. The classifier enforces one end-to-end budget
>   (`TOTAL_BUDGET_MS = 20 000 − 500 ms` safety margin, started before reading/encoding the image). Raw data:
>   [slow-response-v21.csv](test-evidence/timing/slow-response-v21.csv).
> - **NFR-2 location precision:** the selected grid is now actually applied to stored coordinates before
>   persistence (`data/CoarseLocation.kt`, called by `MarkerService` and `ReportFlow.submit`); the API is
>   idempotent. Instrumented check `Nfr2PrecisionTest` wrote one report per precision and measured the
>   shift: 50 m → 10.1 m, 500 m → 188.4 m, 1000 m → 206.7 m (all within one grid cell). Raw data:
>   [precision_test.csv](test-evidence/privacy/precision_test.csv) (generated on device).
> - Verdict after the fix: **NFR-1 passed** on all measured checks; **NFR-2 passed** for the tested
>   paths (upload, consent, precision snap, anonymous board).

[Functional requirements](Functional-Requirements.md) · [Build, test procedure and measurement definitions](test-evidence/README.md) · [AI evaluation](AI-Performance.md)

## NFR-1 — Performance and offline operation

A student checking an exposed walkway needs a result before setting out, even when campus connectivity is poor. We measured cold start, the first usable map, photo recognition and automatic fallback on one isolated emulator.

### Timings

Each row uses ten consecutive observations on the same device. The nearest-rank P95 is the largest observation at this sample size. Times are in seconds, rounded to three decimal places. Each limit applies to individual trials.

| Check | Limit | Median | P95 | Within limit (v2.0) | Within limit (v2.1) | Evidence |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| Cold process start, restored demo session | 3 s | 0.850 | 0.865 | 10/10 | 10/10 | [Android timings](test-evidence/timing/startup.csv) |
| First Forecast frame with filters and map markers | 3 s | 2.387 | 2.682 | 10/10 | 10/10 | [Frame timings](test-evidence/timing/startup.csv) |
| Local recognition, Capture tap to visible score | 5 s | 0.758 | 0.866 | 10/10 | 10/10 | [UI and classifier timings](test-evidence/timing/local-ui.csv) |
| Auto fallback, unreachable test receiver | 20 s | 8.034 | 8.069 | 10/10 | 10/10 | [Connection series](test-evidence/timing/connect-timeout.csv) |
| Auto fallback, receiver accepts the image but stays silent | 20 s | 12.030 | 12.070 | 10/10 | 10/10 | [Read series](test-evidence/timing/read-timeout.csv) |
| Auto fallback, response body arrives in stages | 20 s | 22.125 | 22.150 | **0/10** | **10/10** (median 19.506, P95 19.517) | [v2.0 client](test-evidence/timing/slow-response.csv) · [v2.0 server](test-evidence/timing/slow-server.csv) · [v2.1 series](test-evidence/timing/slow-response-v21.csv) |

The map and photo measurements include screenshot transfer time. The map cache was retained. Recognition used the same built-in heavy-rain scene each time. These trials measure responsiveness on the emulator. They do not establish accuracy on campus photos.

**Why the v2.0 deadline failed.** The receiver sent response headers immediately, delivered one byte after 10 seconds and paused for 14 seconds. The client waited about 12 more seconds after that first byte. The separate 8-second connection and 12-second read timeouts in [CloudClassifier](../UM-RainPath/app/src/main/java/com/umrainpath/app/ai/CloudClassifier.kt) did not enforce one end-to-end deadline. All 30 timeout trials returned a local result with reason `timeout`.

**v2.1 fix.** `CloudClassifier` now computes a single deadline at entry to `analyze()` (`TOTAL_BUDGET_MS`, 20 s minus a 500 ms scheduling margin) and passes it down to every socket read, so the connection, the header read and the body read share one wall clock. The instrumented test `Nfr1DeadlineTest` repeats the staged-body scenario ten times and asserts both the ≤20 s bound and the `timeout` reason. This does not change the reading of the v2.0 evidence above — it is a second measurement taken after the change, kept alongside the original.

### Airplane mode

| Check | Observed behaviour | Evidence |
| --- | --- | --- |
| Restart and predict | With no default network, the app listed ten segments. Switching from offline fallback to Heavy Rain Test changed the number marked “avoid” from 0 to 4. The Tasik Varsiti Lakeside Trail changed from P2 to P4. | [Device state](test-evidence/privacy/device-state.txt) · [Before](test-evidence/performance/offline-forecast.png) · [Heavy rain](test-evidence/performance/offline-rain.png) |
| Plan a route | From FSKTM to the library, the planner returned two covered segments via the Faculty of Science, 19 minutes in total, with P2 as the worst grade. | [Route](test-evidence/performance/offline-route.png) |
| Capture and classify | The emulator camera produced a low-confidence result that the app marked as blocked. The separate P4 demo scene produced an unblocked local result. Both recorded `no_network`. | [Camera](test-evidence/performance/offline-camera.png) · [Demo scene](test-evidence/performance/offline-scene.png) · [App log](test-evidence/performance/fallback-log.csv) |

**Verdict (v2.0 run).** The tested offline workflows passed after an earlier online map load. Availability of uncached map tiles on a first-ever offline launch remains unverified. NFR-1 as a whole did not pass because of the slow response. **v2.1 re-run: the slow-response check now passes 10/10** (see the re-measurement block at the top); offline and startup checks were not re-taken, and the v2.0 numbers above still describe them.

| Heavy rain in airplane mode | Covered route | Local demo result |
| --- | --- | --- |
| <img src="test-evidence/performance/offline-rain.png" width="225" alt="Forecast marks four segments to avoid during heavy rain"> | <img src="test-evidence/performance/offline-route.png" width="225" alt="A 19-minute covered route to the library"> | <img src="test-evidence/performance/offline-scene.png" width="225" alt="The local engine returns P4 while offline"> |

## NFR-2 — Privacy and explicit consent

Reporters may photograph routes near residences and teaching buildings. These checks distinguish what leaves the device, what remains in a local record and what other commuters can see.

| Check | Finding | Evidence |
| --- | --- | --- |
| Local mode with connectivity and a test gateway | **Passed.** Ten classifications, zero image POSTs and zero additional bytes sent by the app UID. The emulator capture contained only the two control pings and their replies. | [UID counters](test-evidence/privacy/uid-traffic.csv) · [Packet records](test-evidence/privacy/packet-summary.csv) · [Capture summary](test-evidence/privacy/traffic.png) |
| Image sent in Auto mode | **Passed for the fixture.** The receiver decoded ten 540 × 720 JPEGs from the 1080 × 1440 test image. Each was below the 1280 px long-edge limit. The selected identifier checks found no matches and the JPEGs contained no EXIF fields. | [Receiver observations](test-evidence/privacy/image-requests.csv) |
| Weather and route coordinates | **Verified for the two request builders.** Weather used 3.1209, 101.6538. Both routing endpoints used the same ten sets of fixed campus waypoints. This check does not cover native map tile requests. | [Generated URLs](test-evidence/privacy/service-urls.csv) · [WeatherService](../UM-RainPath/app/src/main/java/com/umrainpath/app/data/WeatherService.kt) · [OsmRoadService](../UM-RainPath/app/src/main/java/com/umrainpath/app/data/OsmRoadService.kt) |
| Location precision | **Selection passed.** All three options were selectable and 1 km survived a restart. **v2.1 update:** the selected grid is now applied to stored coordinates before persistence ([CoarseLocation.kt](../UM-RainPath/app/src/main/java/com/umrainpath/app/data/CoarseLocation.kt)); `Nfr2PrecisionTest` on the device measured shifts 10.1 m / 188.4 m / 206.7 m for 50 m / 500 m / 1 km. | [50 m](test-evidence/privacy/precision-50.png) · [500 m](test-evidence/privacy/precision-500.png) · [1 km](test-evidence/privacy/precision-1000.png) · [Restart](test-evidence/privacy/restart-settings.png) · [v2.1 grid csv](test-evidence/privacy/precision_test.csv) · [v2.0 draft](test-evidence/privacy/draft-precision.csv) |
| Runtime permissions | **Passed for the tested choices.** The camera requested access and worked with a one-time grant. Denying location left the GPS switch off and both location permissions denied. | [Camera prompt](test-evidence/privacy/camera-permission.png) · [Location prompt](test-evidence/privacy/location-permission.png) · [After denial](test-evidence/privacy/location-denied.png) |
| Consent before entry | **Verified for all four paths.** Google and demo entry displayed the consent warning when unchecked (earlier run). In the 31 Dec 2026 supplemental UI run, **password registration and password sign-in were both blocked** with “Please accept the notice before continuing” when unchecked, and both **succeeded after consent was checked**. | [Google](test-evidence/privacy/consent-google.png) · [Demo](test-evidence/privacy/consent-demo.png) · [Sign-up blocked](test-evidence/v21-supplemental/ui/auth-02-signup-consent-blocked.png) · [Sign-in blocked](test-evidence/v21-supplemental/ui/auth-04-password-consent-blocked.png) · [Sign-in success](test-evidence/v21-supplemental/ui/auth-05-password-signin-success.png) · [AuthScreen](../UM-RainPath/app/src/main/java/com/umrainpath/app/ui/screens/AuthScreen.kt) |
| Anonymous leaderboard | **Passed.** In All Zones, the demo account at rank 5 changed from its nickname and umbrella avatar to “Anonymous commuter (You)” and a question mark. The preference survived a restart. | [Before](test-evidence/privacy/board-before.png) · [After](test-evidence/privacy/board-after.png) · [Restart](test-evidence/privacy/restart-settings.png) |

**Verdict (v2.0 run).** NFR-2 is partially verified. The upload test covers one generated image and the listed fields. It cannot exclude identifying details visible in other photos. The GPS test used a public reference point, and the login tests did not use real accounts. No report was submitted to an outside agency. **v2.1 update (31 Dec 2026):** location precision now snaps stored coordinates (measured above) and `ReportFlow.submit` uses the snapped values; password registration/login consent was exercised in the supplemental UI run (blocked without consent, succeeded with consent), so all four login/registration paths now have UI evidence — see [UI-Test-Record.md](test-evidence/v21-supplemental/ui/UI-Test-Record.md). The upload test still covers only one generated image and listed fields; it cannot exclude identifying details in other photos.

### Local traffic and permissions

The capture below shows the four control packets recorded around the ten local classifications. The app's transmit counter stayed at 119,932 bytes. The test receiver separately checked the ADB tunnel for image uploads.

![Four ICMP control packets and no app traffic during ten local classifications](test-evidence/privacy/traffic.png)

| Camera access | Location access | Consent required |
| --- | --- | --- |
| <img src="test-evidence/privacy/camera-permission.png" width="225" alt="Android requests permission to use the camera"> | <img src="test-evidence/privacy/location-permission.png" width="225" alt="Android asks whether to grant location access"> | <img src="test-evidence/privacy/consent-demo.png" width="225" alt="Demo entry is blocked with the consent box unchecked"> |

---

## Supplemental v2.1-demo checks — 31 December 2026

- **Offline/fallback (pass for exercised branches):** airplane mode with Wi-Fi and mobile data disabled; cold relaunch showed the **“Offline · fallback”** badge; 10 segments remained (6 passable / 4 caution / 0 avoid); Safe Route returned **19 min, 100% covered, worst P1**; local demo scene classified **P4, 86/100, `rain-rule-2.0.0`**. The emulator had cached map tiles from an earlier online session; first-ever offline launch was not tested. See [Offline-Test-Record.md](test-evidence/v21-supplemental/offline/Offline-Test-Record.md).
- **UI / FR4.3 (pass for exercised branches):** dry-path demo re-check returned index 34 / P2 / 66% local and did not clear the path; a dispute note was logged as “Me (objection)” and returned the ticket to **Site inspection** (12%, 3 log entries). Positive `<30 → clear` branch was not exercised. See [UI-Test-Record.md](test-evidence/v21-supplemental/ui/UI-Test-Record.md).
- **Accessibility (partially passing — NOT fully compliant):** TalkBack bound with touch exploration and focus traversal, and Google TTS synthesis was requested; font scale 1.5 mostly reflows and scrolls. However, this run found a **critical AuthScreen input-contrast defect (1.08:1)** in the default light system theme, light-theme amber/green status colours failing WCAG AA (2.15:1 / 2.28:1 on white), unlabeled icon-only controls, missing selected-state semantics on planner/filter chips, and a clipped Home weather sub-line at 1.5×. See [Accessibility-Test-Record.md](test-evidence/v21-supplemental/accessibility/Accessibility-Test-Record.md).
- **Real UM photo AI evaluation (exploratory; fails accuracy on this sample):** 11 real UM photos (6 flood expected P4, 5 dry expected P0); exact **0/11**, within ±1 **4/11 (36.4%)**, MAE **2.09** levels; floods were under-called (4× P3, 2× P2) and dry scenes over-called (2× P4, 1× P3, 2× P2); mean index dry 57.8 > flood 51.5; High confidence on 10/11. Local engine only; cloud engine not evaluated. See [real-um-photo-evaluation.md](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md).

Full bundle: [v21-supplemental/README.md](test-evidence/v21-supplemental/README.md).
