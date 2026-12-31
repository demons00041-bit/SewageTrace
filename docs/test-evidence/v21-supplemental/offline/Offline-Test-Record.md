# Supplemental offline test record — v2.1-demo

**Date:** 31 December 2026 (22:01–22:02, Asia/Singapore)  
**Device:** `emulator-5554`, Android 17 (API 37), 1080 × 2424 px  
**App:** UM RainPath `v2.1-demo` (5), signed in as the synthetic QA account  
**Network control:** `adb shell cmd connectivity airplane-mode enable`; `adb shell svc wifi disable`; `adb shell svc data disable`. Verified `settings get global airplane_mode_on` = **1**, `wifi_on` = **0**.

---

## 1. Steps and observations

| Step | Action | Observed | Evidence |
| --- | --- | --- | --- |
| 1 | Online baseline (before airplane mode) | Home showed live weather and 10 road forecasts. | [`01-online-forecast.png`](01-online-forecast.png) |
| 2 | Enable airplane mode, disable Wi-Fi and mobile data, force-stop app, cold-launch `.ui.MainActivity` | App launched to Home without a crash. Weather card showed **UM 31.5 °C**, badge **“Offline · fallback”**, **“0.0 mm/h · 10% rain”**; counts: **6 passable · 4 caution · 0 avoid**; 10 road forecasts available. | [`02-offline-forecast.png`](02-offline-forecast.png) · [`02-offline-forecast.xml`](02-offline-forecast.xml) |
| 3 | Tap **Safe Route** while still offline | “Rainy-Day Safe Route” sheet opened; From `FSKTM`, To `LIBRARY`, preference `Covered walkways`. Recommendation: **“19 min walk · 100% covered · worst P1”**; two covered segments: FSKTM – Faculty of Science Covered Link (14 min, P1) and Faculty of Science – Central Library Spine (5 min, P1); “No severe muddy or flooded segments detected under current weather.” | [`03-offline-route-planner.png`](03-offline-route-planner.png) · [`03-offline-route-planner.xml`](03-offline-route-planner.xml) |
| 4 | Open **Report** tab while offline | Report screen showed engine mode **Auto**, label **“On-device road engine · add an API key for online AI”**, and the bundled demo scene cards. | [`04-offline-report-screen.png`](04-offline-report-screen.png) · [`04-offline-report-screen.xml`](04-offline-report-screen.xml) |
| 5 | Tap the first demo scene: “P4 Impassable · flash flood & blocked drain” | Local result screen appeared with **P4 Impassable**, obstruction index **86/100**, confidence **Medium** (“Usable, though rain glare, distance or tight framing limits detail.”), hazard type **“Deep flash flood / submerged path”**, model **`rain-rule-2.0.0`**. Banner: **“On-device road engine used — No DeepSeek key configured, so the on-device road engine was used.”** | [`05-offline-local-analysis.png`](05-offline-local-analysis.png) · [`05-offline-local-analysis.xml`](05-offline-local-analysis.xml) |
| 6 | Restore network | `airplane-mode disable`, `svc wifi enable`, `svc data enable`; later checks showed `airplane_mode_on = 0`, `wifi_on = 1`. | Settings outputs in session log |

## 2. Result

**Pass for the exercised offline branches.** With airplane mode enabled, Wi-Fi and mobile data disabled, the app relaunched and displayed an explicit **“Offline · fallback”** badge; the forecast list remained usable (10 segments); the Safe Route planner returned a complete two-segment route (19 min, 100% covered, worst P1); and the Report demo scene produced a local classification (P4, 86/100, `rain-rule-2.0.0`).

## 3. Scope and caveats

- The emulator map tiles had been loaded online earlier in this session; a **first-ever offline cold launch with no cached tiles** was **not** tested here.
- Weather was the offline fallback value (`31.5 °C`, `0.0 mm/h`, `10% rain`), not a live forecast.
- In this run Auto mode had **no DeepSeek key configured**. Therefore the local-engine note says “No DeepSeek key configured…” rather than reporting a network failure. The separate “cloud call attempted → network timeout → fallback” path was not exercised by this UI run; the earlier v2.0/v2.1 timeout evidence remains in [Non-Functional-Testing.md](../../../Non-Functional-Testing.md) and `docs/test-evidence/performance/`.
- The offline route used the existing local/static route data; this does not claim live traffic or live weather routing works offline.
- The test was performed on the v2.1-demo APK on one emulator; no physical-device offline test was run.
