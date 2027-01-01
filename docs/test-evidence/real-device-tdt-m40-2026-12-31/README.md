# TD Tech M40 real-device verification (31 December 2026)

**Device:** TD Tech M40, adb serial `EVER521B05000991`, model `TDT-MA01` (product `TDT-MA01`, device `TDTMA-M`), Android 10 / API 29, `arm64-v8a`, 1080×2376 at 480 dpi, battery 93%.

**APK:** the GitHub Release `v2.1` asset downloaded for the emulator run — `UM-RainPath-v2.1-demo.apk`, 65,017,663 bytes, SHA-256 `669560B81A29DADBC1E2D24F753CD512AFA991E44118176CC695BAD61D22E7CB` (`versionName 2.1-demo`, `versionCode 5`). Fresh install on the phone (`adb -s EVER521B05000991 install <apk>` → `Success`; no previous package). App package `com.umrainpath.app`.

**Phone network state:** the phone was already in **airplane/offline state** when handed over (airplane icon visible; the app reported `Offline · fallback`). This test did **not** toggle the phone's radios or change any phone settings other than installing/running the app (USB debugging was enabled by the user; `svc power stayon usb` was set for the test session).

## Results

| # | Check | Observed result | Evidence |
|---|---|---|---|
| 1 | Install + first cold launch | `am start -W` → `Status: ok`, `LaunchState: COLD`, **TotalTime 1952 ms**; auth screen rendered fully at 1080×2376. | `01_auth.png/.xml` |
| 2 | Consent gate — tap “Sign in with Google” without ticking the notice | Blocked with **“Please accept the notice before continuing”**. | `02_google_no_consent.png/.xml` |
| 3 | Scroll → tick consent → “Continue with demo account ‘Green Commuter · FSKTM’” | Signs in as demo user; no real Google account was used. (The installed APK has empty `GOOGLE_WEB_CLIENT_ID`, so real Google OAuth cannot start in this build.) | `03_auth_scrolled.xml` |
| 4 | Home, fresh install, **offline with no cached map tiles** | Weather: **`UM 31.5°C`, `Offline · fallback`, `0.0 mm/h · 10% rain`**; chips: **6 passable / 4 caution / 0 avoid**. **The MapLibre base map area is blank beige** (no cached tiles on a fresh install while offline). The draggable sheet still lists the 10 forecast routes locally: Tasik Varsiti Lakeside Trail **37 P2 “Pass with caution · 9 min · 2 recent report(s)”**. This confirms the previously untested “first-ever offline cold launch without cached tiles” limitation: route/forecast data works, base map does not render. | `04_home_after_demo.png/.xml` |
| 5 | Report tab → demo P4 scene “Tasik Varsiti low path” → local classifier | Index **86/100**, **P4 Impassable**, confidence **Medium**, hazard “Deep flash flood / submerged path”, model **rain-rule-2.0.0**; banner “On-device road engine used / No DeepSeek key configured, so the on-device road engine was used.” No crash. | `05_report_tab.png/.xml`, `06_demo_capture_result.png/.xml`, `07_result_form.xml` |
| 6 | Manual P4 (required), 50 m default, auto-file on → “Confirm & report hazard” | DB after press: report **`r-mybqsxz0-209`** (userId `u-demo`, “Tasik Varsiti low path”, level `R4`, index `86`, confidence `MEDIUM`, status `IN_TICKET`, ticketId `t-mybqsxz0`, engine `local`, precision `50`, lat `3.119610132950054`, lng `101.65688832578456`); ticket **`t-mybqsxz0`** (agency **UM Security & Flood Response**, stage `SUBMITTED`, progress `0`, reportCount `1`, escalated `0`, **referredAgencyName `KL Flood & Civil Defence Response`**); 2 ticket logs; counts 8 reports / 8 tickets. Confirms local classifier → manual confirmation → report → ticket → campus-P4 external referral works on Android 10. | `08_grade_selected.xml`, `09_after_submit.png/.xml`; DB read via `adb exec-out run-as com.umrainpath.app cat databases/umrainpath.db` + WAL |
| 7 | Crash check | No `FATAL EXCEPTION` seen in logcat during the tested flows. | — |

## Notes / limits

- **Real Google login not tested** on this build: `google_web_client_id` is empty, so tapping Google shows the demo fallback. A real OAuth test still requires a `GOOGLE_WEB_CLIENT_ID` Web client ID registered for package `com.umrainpath.app` + the signing SHA-1, a rebuilt APK, and the user entering their account at the Google prompt. The user's authorization to use their account is noted, but the OAuth client configuration is not present in the repo/build.
- **Cloud AI not tested** (offline device; no valid `sk-…` Token Plan API Key available yet).
- **FR4.3 positive `<30` branch** was verified only on the emulator in this round and still does not trigger (dry-path demo scores 34, P2); see sibling folder `gh-release-emulator-2026-12-31/`.
- **First-ever offline map limitation confirmed on real phone:** after a fresh install with no cached tiles and no network, the base map is blank; the forecast list/route summary still works offline. This is a product limitation to state in the report, not a crash.
- **Minor UI observation:** after “Confirm & report hazard”, the form stays scrolled at the same position; the “Reported” result card appears below the fold (visible top edge in `09_after_submit.png`), while the DB write completed correctly. Worth noting as a UX polish item.
- Because the phone was offline, live weather/map tile loading and cloud calls could not be exercised on it; the emulator run covers the online cached-map and live-weather path.

## Files in this folder

`01_auth.png/.xml`, `02_google_no_consent.png/.xml`, `03_auth_scrolled.xml`, `04_home_after_demo.png/.xml`, `05_report_tab.png/.xml`, `06_demo_capture_result.png/.xml`, `07_result_form.xml`, `08_grade_selected.xml`, `09_after_submit.png/.xml`.
