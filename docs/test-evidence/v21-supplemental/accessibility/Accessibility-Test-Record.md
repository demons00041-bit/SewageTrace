# Supplemental accessibility test record — v2.1-demo

**Date:** 31 December 2026 (22:07–22:13, Asia/Singapore)  
**Device:** `emulator-5554`, Android 17 (API 37), 1080 × 2424 px, density 420 dpi, English (US) locale, light system theme except where noted  
**App:** `UM RainPath-v2.1-demo.apk`, versionName `2.1-demo`, versionCode `5`, package `com.umrainpath.app`  
**Test approach:** TalkBack on-device with ADB-driven focus/traversal and UI dumps; font scale changed to 1.5 and restored; WCAG 2.1 contrast calculation from the app's exact colour tokens; static + UI-tree audit of content descriptions and selection semantics. This was an evaluation on one emulator, not a formal WCAG audit or a physical-device screen-reader sign-off.

---

## 1. TalkBack (screen-reader) test

### Configuration and method

- Enabled the installed service `com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService` with `settings put secure accessibility_enabled 1`, `enabled_accessibility_services <service>`, `touch_exploration_enabled 1`.
- Android displayed its system notification-permission prompt for **Android Accessibility Suite** on the first double-tap attempt. We chose **Allow** (TalkBack green focus rectangle visible on the Allow button in `02`/`03`); this prompt is an OS onboarding step, not an app screen.
- `talkback-state.txt` (captured while enabled) shows `touchExplorationEnabled=true`, **Bound services: TalkBack** (`FEEDBACK_SPOKEN, FEEDBACK_HAPTIC, FEEDBACK_AUDIBLE`), **Enabled services: TalkBack**, and a focused window/application.
- Focus placement was observed from TalkBack's green focus rectangle in screenshots; traversal was driven with `input keyevent 61` (Tab). `talkback-tts-logcat.txt` records Google TTS synthesis requests (`GoogleTTSServiceImpl: Synthesis request for locale eng-USA`, `TTS dispatch: en-us-…`) and TalkBack `SpeechControllerImpl` audio-focus requests during the test. The emulator is headless, so we could not listen to or record the audio; “spoken text” was not directly transcribed. The evidence proves the service was active, focus moved, and TTS synthesis was requested; it does not certify that every label is worded well.

### What worked

- The Forecast screen's map exposed a descriptive map node: `"Showing a Map created with MapLibre. Scroll by dragging two fingers. Zoom by pinching two fingers."`, and the compass exposed `"Map compass. Activate to reset the map rotation to North."`.
- After enabling TalkBack, the green focus outline appeared around the map content (`01-talkback-enabled.png`, `05-talkback-map-focus.png`).
- Double-tap opened the **Rainy-Day Safe Route** sheet; `04-talkback-sheet-drag-handle-focus.png` / `06-talkback-sheet-open-focus.png` show the sheet open with the focus rectangle on the drag handle.
- Two Tab presses moved TalkBack focus from the drag handle to the **From → FSKTM** chip (`07-talkback-tab-focus-chip.png`), showing that focus traversal works in the sheet.
- Other labels found in the UI tree and source include the captured road-frame description, avatar description, back-button descriptions, and the edit-nickname description.

### Gaps found during the TalkBack / semantics audit

| Gap | Source location | Impact |
| --- | --- | --- |
| Password/API-key visibility toggle is an icon-only `IconButton` with `contentDescription = null` | [`ApiKeyScreen.kt`](../../../../UM-RainPath/app/src/main/java/com/umrainpath/app/ui/screens/ApiKeyScreen.kt) lines 141–146 | Screen reader cannot tell the user what the button does (show/hide key). |
| Map selection-card close icons are clickable 20 dp icons with `contentDescription = null` | [`MapScreen.kt`](../../../../UM-RainPath/app/src/main/java/com/umrainpath/app/ui/screens/MapScreen.kt) lines 1139–1143 and 1179–1183 | Unlabeled close action and a very small touch target (below the usual 48 dp recommendation). |
| `FilterChipMini` and `SheetTabPill` use a plain `Box.clickable` with colour/border/font-weight selection styling only; no `selectable`/`selected`/`stateDescription` semantics | [`MapScreen.kt`](../../../../UM-RainPath/app/src/main/java/com/umrainpath/app/ui/screens/MapScreen.kt) lines 660–678 and 1713–1728 | TalkBack focus reaches the chip (as seen for FSKTM), but the selected state of From / To / route preference / sheet tabs is not exposed semantically. Users cannot reliably tell which option is active. |
| UI dump shows clickable chip containers with empty `text`/`desc` and a separate child `TextView` | `10-font150-safe-route.xml`, `07-talkback-tab-focus-chip.png` context | Without merged semantics/state, the focus target and spoken label/role can be inconsistent across Compose/TalkBack versions. |

**Verdict (TalkBack):** basic activation and focus traversal work, but the accessibility tree has unlabeled icon actions and no semantic selected state on the planner/filter chips. It should not be claimed as fully screen-reader accessible until these are fixed.

---

## 2. Large-font (font scale 1.5) test

Changed `settings put system font_scale 1.5` (system font scale 150%), waited for the app to reflow, and captured key screens. Restored to `1.0` afterwards. Tests were at 150%, not Android 14+ 200% nonlinear scaling.

| Screen | Observation | Evidence |
| --- | --- | --- |
| Forecast / Home | App reflowed without a crash; buttons enlarged and horizontal chip rows remained horizontally scrollable. **Defect:** the weather sub-line is clipped after `Synced` — the source uses `maxLines = 1` with no ellipsis/overflow handling (`MapScreen.kt` lines 835–840). The full string is still in the UI tree (`… Synced 14:09:18 · auto 1m`), but only `0.3 mm/h · 80% rain · Synced` is visible on screen. The road-list card is partly below the fold and requires scrolling. | [`08-font150-home.png`](08-font150-home.png) · [`08-font150-home.xml`](08-font150-home.xml) |
| Report result | Title and subtitle wrap; the “Road condition result” image, index, confidence and hazard cards grow vertically and wrap text; the bottom note requires scrolling next to the fixed bottom navigation. No crash or overlapping text seen in the captured viewport. | [`09-font150-report.png`](09-font150-report.png) · [`09-font150-report.xml`](09-font150-report.xml) |
| Rainy-Day Safe Route sheet | The sheet expands to nearly full height and is vertically scrollable. Chips scroll horizontally; route names and descriptions wrap; the “Highlight on map” button remains reachable. Content below “Muddy / flooded segments avoided” requires scrolling. | [`10-font150-safe-route.png`](10-font150-safe-route.png) · [`10-font150-safe-route.xml`](10-font150-safe-route.xml) |

**Verdict (font scale):** mostly usable with scrolling, but the trimmed weather sub-line is a real readability defect at 1.5×. Recommended fix: allow wrapping or use flexible layout/`TextOverflow.Ellipsis` with an accessible full-text alternative; retest at 200% on a physical device.

---

## 3. Colour-contrast audit (WCAG 2.1 relative luminance)

Method: computed contrast ratios from the exact hex colour tokens in [`Theme.kt`](../../../../UM-RainPath/app/src/main/java/com/umrainpath/app/ui/theme/Theme.kt) and hard-coded status/foreground colours in the UI source. Full machine-readable table: [`contrast-audit.json`](contrast-audit.json). WCAG AA needs **≥ 4.5:1** for normal text and **≥ 3.0:1** for large text.

| Pair (foreground on background) | Ratio | Normal ≥4.5 | Large ≥3.0 | Where |
| --- | ---: | --- | --- | --- |
| Light body `#0B1A20` on `#F4F8F9` | 16.61 | Pass | Pass | Theme body text |
| Light secondary `#4A6470` on `#FFFFFF` | 6.27 | Pass | Pass | Theme secondary text |
| White on primary `#0E7490` | 5.36 | Pass | Pass | Primary buttons |
| Light error `#DC2626` on `#FFFFFF` | 4.83 | Pass | Pass | Error text |
| **Amber `#F59E0B` on `#FFFFFF`** | **2.15** | **Fail** | **Fail** | Grade/status text (e.g. P2/P3 warning labels) |
| **Amber `#F59E0B` on 10% amber card `#FEF5E7`** | **1.99** | **Fail** | **Fail** | Warning cards |
| **Green `#22C55E` on `#FFFFFF`** | **2.28** | **Fail** | **Fail** | “Cleared”/P1 green status text |
| **Green `#22C55E` on 10% green card `#E9F9EF`** | **2.09** | **Fail** | **Fail** | Green status cards |
| **Light-scheme input text `#0B1A20` on AuthScreen dark card `#11212A`** | **1.08** | **Fail** | **Fail** | Email/password fields on AuthScreen under light system theme |
| **Light-scheme input label `#4A6470` on AuthScreen dark card `#11212A`** | **2.63** | **Fail** | **Fail** | Field labels/placeholder on AuthScreen |
| Dark body `#E6F1F4` on `#11212A` | 14.32 | Pass | Pass | Dark theme |
| Dark secondary `#9FB8C2` on `#11212A` | 7.93 | Pass | Pass | Dark theme |
| Dark cyan `#67E8F9` on `#0B1418` | 12.85 | Pass | Pass | Dark theme |
| Dark amber `#F59E0B` on `#11212A` | 7.67 | Pass | Pass | Dark theme |
| Dark green `#22C55E` on `#11212A` | 7.23 | Pass | Pass | Dark theme |

**Critical finding — login/registration fields are unreadable in the default light system theme.** `AuthScreen` paints a fixed dark gradient/card (`#11212A`) but its default `OutlinedTextField`s inherit the app's light `MaterialTheme` (system is in light mode), so the typed email and password are rendered nearly black on a dark card. The screenshot [`auth-04-password-consent-blocked.png`](../ui/auth-04-password-consent-blocked.png) shows the typed email and password dots barely visible. Computed contrast 1.08:1, confirming a real usability/accessibility defect. Fix by wrapping AuthScreen in a dark colour scheme or explicitly setting `OutlinedTextFieldDefaults.colors` (text, container, cursor, labels) for the dark card.

**Status colour finding.** Amber and green status labels/cards in the light theme fail WCAG AA for both normal and large text. The dark theme pairs pass the checked combinations. Replace hard-coded `#F59E0B`/`#22C55E` text colours on light surfaces with darker accessible tokens (e.g. the existing `#B45309` passes at 4.65:1 on the 10% amber card), or use icons plus higher-contrast text; do not rely on colour alone to convey P0–P4.

---

## 4. Content descriptions / semantics — summary

| Area | Finding | Status |
| --- | --- | --- |
| Map content, compass, captured frame | Descriptive text present in UI tree/source | Good |
| Avatar, edit nickname, back buttons, API key back button | `contentDescription` present (nickname, edit, captured frame, back) | Good |
| Password visibility toggle | Icon-only, `contentDescription = null` (`ApiKeyScreen.kt:141–146`) | Fix needed |
| Map selection-card close buttons | Clickable 20 dp icons with `contentDescription = null` (`MapScreen.kt:1139–1143`, `1179–1183`) | Fix needed (label + touch target) |
| Planner/filter chips and sheet-tab pills | Selection conveyed only visually; plain `clickable` with no selected/state semantics (`MapScreen.kt:660–678`, `1713–1728`) | Fix needed |
| Large-text layout | Scrolls/reflows; weather sub-line clips silently at 1.5× (`MapScreen.kt:835–840`) | Defect |

## 5. Overall accessibility verdict

**Partially passing, not fully compliant.** TalkBack activates, follows focus across the Home map and planner sheet, and requests TTS synthesis; large-font layouts mostly reflow and scroll. However, this run found a **critical low-contrast login/registration input defect**, **WCAG-AA-failing amber/green status colours in the light theme**, **unlabeled icon-only controls**, and **missing selected-state semantics** on route/filter chips. These should be fixed and re-tested before describing the app as accessible; the report should present this as a limitation and improvement list, not an accessibility pass.

## 6. Evidence files

| File | Description |
| --- | --- |
| `01-talkback-enabled.png/.xml` | TalkBack active on Home; green focus outline around map region; map/compass descriptions in UI tree |
| `02-talkback-permission-dialog-focus.png`, `03-talkback-permission-dialog.png/.xml` | System accessibility-suite notification permission prompt with TalkBack focus highlight on Allow |
| `04-talkback-sheet-drag-handle-focus.png`, `06-talkback-sheet-open-focus.png` | Safe Route sheet open; TalkBack green outline on drag handle |
| `05-talkback-map-focus.png` | Return to Home; TalkBack map-region focus outline |
| `07-talkback-tab-focus-chip.png` | After Tab navigation, focus outline on the From `FSKTM` chip |
| `talkback-state.txt` | `dumpsys accessibility` excerpt while TalkBack bound and enabled |
| `talkback-tts-logcat.txt` | Logcat excerpt showing Google TTS synthesis requests and TalkBack SpeechController audio focus |
| `08-font150-home.png/.xml` | Home at font_scale 1.5; weather sub-line clipped |
| `09-font150-report.png/.xml` | Report result at font_scale 1.5; wrapping/scroll |
| `10-font150-safe-route.png/.xml` | Safe Route sheet at font_scale 1.5; wrapping/scroll and chip overflow |
| `contrast-audit.json` | Full colour-pair contrast calculations |

Configuration after testing: `font_scale = 1.0`, `accessibility_enabled = 0`, `enabled_accessibility_services = []` (TalkBack disabled), `airplane_mode_on = 0`, `wifi_on = 1`.
