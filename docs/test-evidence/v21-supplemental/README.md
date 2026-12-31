# Supplemental test record — v2.1-demo (UI, offline, real UM photos, accessibility)

**Test session:** 31 December 2026, 21:57–22:13 (Asia/Singapore)  
**APK:** `UM RainPath-v2.1-demo.apk` (versionName `2.1-demo`, versionCode 5), package `com.umrainpath.app`, activity `.ui.MainActivity`  
**Device:** `emulator-5554`, Android 17 (API 37), 1080 × 2424 px, density 420 dpi, headless AVD, English (US), light system theme  
**Method:** ADB touch/key input, `uiautomator dump`, `screencap -p`, `dumpsys accessibility`, `logcat`; network toggled via airplane mode and Wi-Fi/data services; font scale changed from 1.0 to 1.5 and restored; TalkBack enabled for the screen-reader check and disabled afterwards.  
**Data:** synthetic QA account created on the emulator only (`qa.rainpath@siswa.um.edu.my`); built-in demo ticket/scenes modified in emulator storage only; no real user data was uploaded or submitted.

These records fill gaps identified in the earlier audit: password registration/login consent had only code review and no screenshots; there was no runnable UI test record; no offline screenshot run for v2.1-demo; no real UM-photo AI evaluation; and no accessibility record.

---

## 1. Result summary

| Area | Result | Record |
| --- | --- | --- |
| **UI — FR4.3 re-check and dispute** | **Pass for exercised branches.** Dry-path demo returned **index 34, P2, 66%, local** and did not clear the path. Dispute dialog accepted a note; after submit the ticket showed **12%**, returned to **Site inspection**, **3 log entries**, and a “Me (objection)” entry with the feedback text. Positive `<30 → clear` branch was not exercised (demo sample scored 34). | [ui/UI-Test-Record.md](ui/UI-Test-Record.md) |
| **UI — password signup / sign-in consent** | **Pass functionally.** With consent unchecked, both registration and password sign-in were blocked with **“Please accept the notice before continuing”**. With consent checked, registration created the QA account and password sign-in succeeded to Home. Closes the prior “code-review only” gap. | [ui/UI-Test-Record.md](ui/UI-Test-Record.md) |
| **Offline** | **Pass for exercised branches.** Airplane mode + Wi-Fi/data off; relaunch showed **“Offline · fallback”**, 31.5 °C, 0.0 mm/h, 10% rain, 6 passable / 4 caution / 0 avoid. Safe Route returned a **19 min, 100% covered, worst P1** two-segment route. Report demo scene classified locally: **P4, 86/100, `rain-rule-2.0.0`**. Network restored afterwards. | [offline/Offline-Test-Record.md](offline/Offline-Test-Record.md) |
| **Real UM photo AI evaluation (exploratory)** | **Fails accuracy on this sample.** 11 real UM photos (6 flood expected P4, 5 dry expected P0): **0/11 exact**, **4/11 within ±1 (36.4%)**, **MAE 2.09**. All 6 floods under-called (4× P3, 2× P2); all 5 dry over-called (2× P4, 1× P3, 2× P2). Mean index dry **57.8** > flood **51.5**. **High confidence on 10/11**, including both P4 false alarms on dry roads. All via local `rain-rule-2.0.0`; cloud engine not evaluated. | [ai-um/real-um-photo-evaluation.md](ai-um/real-um-photo-evaluation.md) |
| **Accessibility** | **Partially passing, not fully compliant.** TalkBack bound, touch exploration enabled, focus highlight moved (Home map → planner drag handle → FSKTM chip via Tab), TTS synthesis logged; font 1.5 mostly reflows with scrolling but Home weather sub-line silently clips; contrast audit found **AuthScreen input text 1.08:1**, amber status **2.15:1**, green status **2.28:1** in light theme (all fail AA); unlabeled icon-only actions and chips lack selected-state semantics. | [accessibility/Accessibility-Test-Record.md](accessibility/Accessibility-Test-Record.md) |

---

## 2. Most important findings to carry into the report / video

1. **Critical UI/accessibility defect — AuthScreen text on default light theme.** The always-dark AuthScreen card (`#11212A`) renders light-theme default input text (`#0B1A20`) and labels (`#4A6470`), giving **1.08:1** and **2.63:1** contrast. Typed email/password are nearly unreadable in [`ui/auth-04-password-consent-blocked.png`](ui/auth-04-password-consent-blocked.png). Fix by applying a dark colour scheme to AuthScreen or explicit dark `OutlinedTextFieldDefaults.colors`. Until fixed, report this as a known UI defect.
2. **Real-photo AI evaluation contradicts demo accuracy.** Demo scenes and the 36-image open set are not evidence of real UM accuracy. On 11 real UM press/Commons photos the on-device engine under-called every flood and over-called every dry scene, with the wrong direction on confidence: dry mean index exceeded flood mean index, and 10/11 results said High. Present as an exploratory limitation; do not claim real-world accuracy. Add abstention/“not a walkway” behaviour, a consented labelled UM dataset and calibrated confidence.
3. **Light-theme status colours fail AA.** Hard-coded amber `#F59E0B` on white is **2.15:1** (1.99:1 on the 10% amber card); green `#22C55E` on white is **2.28:1** (2.09:1 on the 10% green card). Dark-theme pairs pass. Replace with accessible tokens and add non-colour cues (icons/text), not colour alone.
4. **Accessibility semantics gaps.** `ApiKeyScreen.kt:141–146` password-visibility `IconButton` has `contentDescription = null`; map selection-card close icons (`MapScreen.kt:1139–1143`, `1179–1183`) are unlabeled 20 dp clickables; `FilterChipMini` / `SheetTabPill` (`MapScreen.kt:1713–1728`, `660–678`) expose no selected state. TalkBack traversal works, but these controls need labels, robust touch targets and `selectable`/state semantics.
5. **Large-font layout needs polish.** At `font_scale 1.5`, Home's weather sub-line is silently clipped because `MapScreen.kt:835–840` uses `maxLines = 1` without ellipsis. Other tested screens reflow/scroll; test at 200% on a physical device after fixing.

No app source code was changed in this session. The only code-adjacent change is documentation and test evidence.

---

## 3. Evidence map

| Folder | Contents |
| --- | --- |
| [`ui/`](ui/UI-Test-Record.md) | UI test record; 9 screenshots + XML dumps for FR4.3 and auth/consent flow |
| [`offline/`](offline/Offline-Test-Record.md) | Offline test record; online baseline, offline Home, offline Safe Route, offline Report, offline local analysis screenshots/XML |
| [`ai-um/`](ai-um/real-um-photo-evaluation.md) | Real UM photo evaluation report; 11 result screenshots + XMLs; CSV/JSON summary; `SOURCES.md`; `sources/` with 11 source JPGs |
| [`accessibility/`](accessibility/Accessibility-Test-Record.md) | TalkBack, font-scale and contrast record; screenshots, accessibility state, TTS log excerpt, contrast JSON |
| [`../../Non-Functional-Testing.md`](../../Non-Functional-Testing.md) | Main NFR record; updated to point password consent to this run and list the new accessibility findings |
| [`../../AI-Performance.md`](../../AI-Performance.md) | Main AI report; appended with the real-UM exploratory evaluation and its limitations |
| [`../../Implementation-and-Testing-Evidence.md`](../../Implementation-and-Testing-Evidence.md) | Main implementation/testing evidence; index updated with this supplemental bundle |

## 4. Hygiene and final device state

- The QA account and the disputed demo ticket exist only in emulator app storage; no real credentials or personal photos were used.
- TalkBack service was disabled after testing (`enabled_accessibility_services = []`, `accessibility_enabled = 0`), `font_scale = 1.0`, `airplane_mode_on = 0`, `wifi_on = 1`.
- The emulator app data was cleared after evidence collection to return the demo to its fresh seeded state; the screenshots and XML dumps in this folder are the retained evidence.
- Source-image rights: press photos remain copyright their publishers and are used only for non-commercial coursework evaluation with attribution; Wikimedia Commons photos are used under their recorded CC licences — see [`ai-um/SOURCES.md`](ai-um/SOURCES.md). Replace press photos with own consented images before any public redistribution.
