# UM RainPath (马大雨行) · Developer Handover Notes

An Android demo app for rainy-season travel on the Universiti Malaya (UM) campus (package name `com.umrainpath.app`): fuses live/simulated weather with crowdsourced path reports to forecast passability (P0–P4) for 10 UM campus segments → recommends mud-avoiding/covered routes on a 2D/3D map → recognises mud and ponding from photos with AI and reports them for campus clearance → community contribution leaderboard and personal custom avatar/home zone/travel preferences.

For the full requirements, architecture, NFR measurements and AI evaluation, see the documents in the repository root:

- [README.md](../README.md) — Project overview and code structure
- [docs/Requirements-Specification.md](../docs/Requirements-Specification.md) — Requirements specification (5 modules × 3 FR + 2 NFR)
- [docs/Functional-Requirements.md](../docs/Functional-Requirements.md) — Functional requirements
- [docs/Design-Document.md](../docs/Design-Document.md) — Architecture and design document (UI, colour scheme, database, AI architecture)
- [docs/Implementation-and-Testing-Evidence.md](../docs/Implementation-and-Testing-Evidence.md) — Implementation and testing evidence
- [docs/Non-Functional-Testing.md](../docs/Non-Functional-Testing.md) — NFR testing evidence
- [docs/AI-Performance.md](../docs/AI-Performance.md) — AI performance evaluation
- [docs/References.md](../docs/References.md) — References and citation guide
- [CHANGELOG.md](../CHANGELOG.md) — v2.0–v2.1 version changes

---

## 1. Environment and Build

| Item | Version / notes |
|---|---|
| Android Studio | Narwhal or later (must support **AGP 9.4.1**) |
| JDK | 17 or 21 |
| Android SDK | **Platform 37** + Build-Tools 36.0.0 (`compileSdk = 37`, `targetSdk = 37`) |
| Emulator / device | API 26 or later; API 35/36 recommended |

Open **this directory** in Android Studio (the level that contains both `settings.gradle.kts` and `app/`). The first Sync generates `local.properties` and downloads Gradle 9.6.0 and the dependencies.

```bash
# Windows
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest

# macOS / Linux
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Output: `app/build/outputs/apk/debug/app-debug.apk`.

Optional: add `GOOGLE_WEB_CLIENT_ID=xxx.apps.googleusercontent.com` to `local.properties` to enable real Google sign-in; if it is not configured, the app automatically degrades to the local demo account selector. `local.properties`, `gateway/.env` and any real API keys must never be committed to the repository.

---

## 2. Current Product Scope

| Main navigation tab | Features |
|---|---|
| **Forecast** (default home) | Automatic sync of Open-Meteo live/short-range weather (about every minute) + one-tap heavy-rain test and +1h/+3h forecasts; P0–P4 coloured segment lines on real OSM roads in MapLibre 2D/3D; mud-avoiding/covered route planning; shelters, shuttle stops and maintenance units; create, read, update and delete map markers |
| **Report** | Camera capture/gallery import or demo scene → AI recognises the mud/ponding obstruction index (P0–P4) and confidence → scene description and manual grade confirmation → report submitted and linked to the segment forecast |
| **Community** | Campus contribution leaderboard (custom avatar/anonymous), progress of my clearance tickets, on-site photo re-check and campus-wide path-condition feed |
| **Me** | Custom avatar, nickname, home campus zone, rainy-day travel preference, heavy-rain alerts, English/Chinese, AI engine, location and privacy settings, UM rainy-day safety and emergency contact guide |

Accounts support Google sign-in, registered UM email (`studentID@siswa.um.edu.my` / `account@um.edu.my`) + password, and demo accounts.

---

## 3. Code Structure

```text
UM-RainPath/
├─ app/src/main/
│  ├─ java/com/umrainpath/app/
│  │  ├─ MainActivity.kt / UmRainPathApp.kt   App entry points
│  │  ├─ model/Models.kt                      Data models, P0–P4 grades, weather/road-network/route/ticket models
│  │  ├─ ai/
│  │  │  ├─ OnDeviceClassifier.kt             On-device rule engine rain-rule-2.0.0
│  │  │  ├─ CloudClassifier.kt                DeepSeek cloud vision (end-to-end ≤20 s timeout with fallback)
│  │  │  ├─ AutoClassifier.kt                 Auto mode: cloud first, falls back to the device on failure
│  │  │  ├─ EvalLogger.kt                     Local evaluation log (private directory, zero upload)
│  │  │  ├─ CameraCapture.kt                  Camera capture + gallery import
│  │  │  └─ DemoPhotoFactory.kt               Synthesised demo scene images
│  │  ├─ data/
│  │  │  ├─ WeatherService.kt / OsmRoadService.kt / UmOsmWaypoints.kt
│  │  │  ├─ PassabilityEngine.kt              Passability forecast + mud-avoiding/covered routes
│  │  │  ├─ DemoRepo.kt / ReportFlow.kt / TicketService.kt
│  │  │  ├─ AvatarStore.kt / Settings.kt / SecretStore.kt / StatsService.kt
│  │  │  └─ db/                               Room v3 database and mappings
│  │  └─ ui/                                  AppViewModel, Nav, screens, components, theme
│  ├─ res/values/strings.xml                  English strings
│  ├─ res/values-zh/strings.xml               Chinese strings (1:1 with English, currently 729 entries each)
│  └─ assets/                                 JSON for campus facilities, P0–P4 scoring rules, clearance workflow and model notes
└─ (repository root) gateway/                 Node.js cloud recognition reverse-proxy gateway and self-tests
```

**Architecture in one sentence**: Single Activity + Jetpack Compose Material 3; `AppViewModel` holds the state, and `DemoRepo` is a singleton repository that persists automatically to Room v3.

---

## 4. Key Implementation Constraints

- **Three AI modes**: Auto (default; cloud first, falls back to the device on failure and shows the reason), on-device only (zero network requests), cloud only (reports an error on failure without falling back).
- **Cloud calls**: In `CloudClassifier`, connecting, reading response headers and reading the response body share the same wall clock, with a total budget of ≤20 s. Images are compressed to a long edge of ≤1280 px before base64 encoding. Images may only be placed in the `content` array of a `user` message. Set `max_tokens` high enough (currently 2000), otherwise empty content may be returned.
- **Key security**: The client does not store third-party `sk-` keys, only the `st:` device token issued by the gateway (encrypted with Keystore). The reverse-proxy gateway code is in `gateway/` at the repository root.
- **Location privacy**: Location precision of 50 m / 500 m / 1 km snaps coordinates to a grid before database writes (`data/CoarseLocation.kt`).
- **English and Chinese**: The keys in `values/strings.xml` and `values-zh/strings.xml` must match one-to-one; all user-visible text goes through string resources.
- **Disclaimer**: The app is a demonstration of rainy-season campus travel assistance and is not an official weather warning, traffic control measure or statutory finding. Do not delete the disclaimer from the UI.

---

## 5. Troubleshooting

| Symptom | Cause | Solution |
|---|---|---|
| Sync fails because SDK 37 cannot be found | Platform 37 not installed | Tick Android 37 and Build-Tools 36.0.0 in SDK Manager |
| `Unsupported class file major version` | JDK too old | Change the Gradle JDK to 17 or 21 |
| Dependency download times out | Network | Configure a proxy or mirror repository |
| App crashes after installation | Signature conflict | Run `adb uninstall com.umrainpath.app` first, then reinstall |
| Cloud recognition fails with `empty_content` | `max_tokens` too small | Check `max_tokens` in `CloudClassifier` |
| Cloud recognition returns 401 | Token invalid or revoked | Have the gateway issue a new device token |
| Chinese is not displayed | System language | Switch to Chinese manually in the app settings |

---

## 6. Licensing and Attribution

- The basemap must keep the attribution `© OpenFreeMap © OpenMapTiles © OpenStreetMap contributors` (ODbL).
- Campus unit contact details and demo ticket data are for teaching demonstration only and do not represent official Universiti Malaya channels.
- This project is for WIA2007 coursework and technical demonstration only.

> Project evolution: the early versions v1.0–v1.2 were themed as SewageTrace; the project moved fully to UM RainPath from v2.0. That history is archived only in [docs/SewageTrace-History.md](../docs/SewageTrace-History.md).
