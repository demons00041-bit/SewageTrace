# UM RainPath non-functional test results

**27 December 2026 · Android 17 (API 37) · Medium Phone emulator · 2.0-demo (4) · `60a8d83`**

The app opened the map and returned local results within the specified limits. **The 20-second fallback deadline failed in all ten slow-response trials.** In the privacy checks, local mode sent no image requests. Selecting 1 km changed the precision setting but left the original coordinates in a local draft.

[Functional requirements](Functional-Requirements.md) · [Build, test procedure and measurement definitions](test-evidence/README.md)

## NFR-1 — Performance and offline operation

A student checking an exposed walkway needs a result before setting out, even when campus connectivity is poor. We measured cold start, the first usable map, photo recognition and automatic fallback on one isolated emulator.

### Timings

Each row uses ten consecutive observations on the same device. The nearest-rank P95 is the largest observation at this sample size. Times are in seconds, rounded to three decimal places. Each limit applies to individual trials.

| Check | Limit | Median | P95 | Within limit | Evidence |
| --- | ---: | ---: | ---: | ---: | --- |
| Cold process start, restored demo session | 3 s | 0.850 | 0.865 | 10/10 | [Android timings](test-evidence/timing/startup.csv) |
| First Forecast frame with filters and map markers | 3 s | 2.387 | 2.682 | 10/10 | [Frame timings](test-evidence/timing/startup.csv) |
| Local recognition, Capture tap to visible score | 5 s | 0.758 | 0.866 | 10/10 | [UI and classifier timings](test-evidence/timing/local-ui.csv) |
| Auto fallback, unreachable test receiver | 20 s | 8.034 | 8.069 | 10/10 | [Connection series](test-evidence/timing/connect-timeout.csv) |
| Auto fallback, receiver accepts the image but stays silent | 20 s | 12.030 | 12.070 | 10/10 | [Read series](test-evidence/timing/read-timeout.csv) |
| Auto fallback, response body arrives in stages | 20 s | 22.125 | 22.150 | **0/10** | [Client timings](test-evidence/timing/slow-response.csv) · [Server timings](test-evidence/timing/slow-server.csv) |

The map and photo measurements include screenshot transfer time. The map cache was retained. Recognition used the same built-in heavy-rain scene each time. These trials measure responsiveness on the emulator. They do not establish accuracy on campus photos.

**Why the deadline failed.** The receiver sent response headers immediately, delivered one byte after 10 seconds and paused for 14 seconds. The client waited about 12 more seconds after that first byte. The separate 8-second connection and 12-second read timeouts in [CloudClassifier](../SewageTrace/app/src/main/java/com/sewagetrace/app/ai/CloudClassifier.kt) do not enforce one end-to-end deadline. All 30 timeout trials returned a local result with reason `timeout`. A separate [screen capture](test-evidence/performance/timeout-fallback.png) confirms the visible explanation. A future fix should enforce one elapsed-time budget and repeat the delayed-body case.

### Airplane mode

| Check | Observed behaviour | Evidence |
| --- | --- | --- |
| Restart and predict | With no default network, the app listed ten segments. Switching from offline fallback to Heavy Rain Test changed the number marked “avoid” from 0 to 4. The Tasik Varsiti Lakeside Trail changed from P2 to P4. | [Device state](test-evidence/privacy/device-state.txt) · [Before](test-evidence/performance/offline-forecast.png) · [Heavy rain](test-evidence/performance/offline-rain.png) |
| Plan a route | From FSKTM to the library, the planner returned two covered segments via the Faculty of Science, 19 minutes in total, with P2 as the worst grade. | [Route](test-evidence/performance/offline-route.png) |
| Capture and classify | The emulator camera produced a low-confidence result that the app marked as blocked. The separate P4 demo scene produced an unblocked local result. Both recorded `no_network`. | [Camera](test-evidence/performance/offline-camera.png) · [Demo scene](test-evidence/performance/offline-scene.png) · [App log](test-evidence/performance/fallback-log.csv) |

**Verdict.** The tested offline workflows passed after an earlier online map load. Availability of uncached map tiles on a first-ever offline launch remains unverified. NFR-1 as a whole did not pass because of the slow response.

| Heavy rain in airplane mode | Covered route | Local demo result |
| --- | --- | --- |
| <img src="test-evidence/performance/offline-rain.png" width="225" alt="Forecast marks four segments to avoid during heavy rain"> | <img src="test-evidence/performance/offline-route.png" width="225" alt="A 19-minute covered route to the library"> | <img src="test-evidence/performance/offline-scene.png" width="225" alt="The local engine returns P4 while offline"> |

## NFR-2 — Privacy and explicit consent

Reporters may photograph routes near residences and teaching buildings. These checks distinguish what leaves the device, what remains in a local record and what other commuters can see.

| Check | Finding | Evidence |
| --- | --- | --- |
| Local mode with connectivity and a test gateway | **Passed.** Ten classifications, zero image POSTs and zero additional bytes sent by the app UID. The emulator capture contained only the two control pings and their replies. | [UID counters](test-evidence/privacy/uid-traffic.csv) · [Packet records](test-evidence/privacy/packet-summary.csv) · [Capture summary](test-evidence/privacy/traffic.png) |
| Image sent in Auto mode | **Passed for the fixture.** The receiver decoded ten 540 × 720 JPEGs from the 1080 × 1440 test image. Each was below the 1280 px long-edge limit. The selected identifier checks found no matches and the JPEGs contained no EXIF fields. | [Receiver observations](test-evidence/privacy/image-requests.csv) |
| Weather and route coordinates | **Verified for the two request builders.** Weather used 3.1209, 101.6538. Both routing endpoints used the same ten sets of fixed campus waypoints. This check does not cover native map tile requests. | [Generated URLs](test-evidence/privacy/service-urls.csv) · [WeatherService](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/WeatherService.kt) · [OsmRoadService](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/OsmRoadService.kt) |
| Location precision | **Selection passed.** All three options were selectable and 1 km survived a restart. **Storage limitation.** A manual draft at the public campus reference point retained 3.1209, 101.6538 alongside `precision=1000`. Do not rely on this preference to round stored coordinates. | [50 m](test-evidence/privacy/precision-50.png) · [500 m](test-evidence/privacy/precision-500.png) · [1 km](test-evidence/privacy/precision-1000.png) · [Restart](test-evidence/privacy/restart-settings.png) · [Draft](test-evidence/privacy/draft-precision.csv) |
| Runtime permissions | **Passed for the tested choices.** The camera requested access and worked with a one-time grant. Denying location left the GPS switch off and both location permissions denied. | [Camera prompt](test-evidence/privacy/camera-permission.png) · [Location prompt](test-evidence/privacy/location-permission.png) · [After denial](test-evidence/privacy/location-denied.png) |
| Consent before entry | **Partially verified.** With the notice unchecked, Google and demo entry displayed the consent warning. Accepting the notice allowed demo entry. Password login and registration have consent guards in the source. Those two paths received code review only. | [Google](test-evidence/privacy/consent-google.png) · [Demo](test-evidence/privacy/consent-demo.png) · [AuthScreen](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/AuthScreen.kt) |
| Anonymous leaderboard | **Passed.** In All Zones, the demo account at rank 5 changed from its nickname and umbrella avatar to “Anonymous commuter (You)” and a question mark. The preference survived a restart. | [Before](test-evidence/privacy/board-before.png) · [After](test-evidence/privacy/board-after.png) · [Restart](test-evidence/privacy/restart-settings.png) |

**Verdict.** NFR-2 is partially verified. The upload test covers one generated image and the listed fields. It cannot exclude identifying details visible in other photos. The GPS test used a public reference point, and the login tests did not use real accounts. No report was submitted to an outside agency.

### Local traffic and permissions

The capture below shows the four control packets recorded around the ten local classifications. The app's transmit counter stayed at 119,932 bytes. The test receiver separately checked the ADB tunnel for image uploads.

![Four ICMP control packets and no app traffic during ten local classifications](test-evidence/privacy/traffic.png)

| Camera access | Location access | Consent required |
| --- | --- | --- |
| <img src="test-evidence/privacy/camera-permission.png" width="225" alt="Android requests permission to use the camera"> | <img src="test-evidence/privacy/location-permission.png" width="225" alt="Android asks whether to grant location access"> | <img src="test-evidence/privacy/consent-demo.png" width="225" alt="Demo entry is blocked with the consent box unchecked"> |
