# UM RainPath — AI Usage Log (DRAFT v0.1)
*WIA2007 Mobile Application Development · Group Project · OCC3 · deep sleep · Semester 1, 2026/2027*
**DRAFT v0.1 — prepared 31 December 2026 — NOT FOR SUBMISSION UNTIL EACH MEMBER VERIFIES IT.**
> **Draft notice.** This draft was reconstructed from the team's source code (current UM RainPath app and the local former SewageTrace prototype `UM-RainPath-legacy`), tests, documentation, git history, the final 16-slide PPT and the final video script. **Every prompt field is a reconstructed summary, not a verbatim original prompt.** Tool names/versions, dates, prompt text and modification levels marked `[confirm]` must be checked and replaced by the member who did the work. No AI conversation links are included. The app's integrated DeepSeek classifier is a product feature, not an AI development assistant.
## Part 1 — Appendix 2(b): AI Use Declaration Form (Students)
I hereby declare that part of this submitted assessment contains contributions generated through the use of AI software, and that such use is consistent with the permissible usage stated in the AI Use in T&L Activities Declaration Form, the assignment briefing, or the assessment guidelines, and is in line with good academic practice.
The content submitted may still be regarded as my own work. I understand that as long as my use falls within the category of “permissible use” as defined in the summary/guidelines for the assessment, this declaration will not have any direct impact on the grade awarded.
I acknowledge the use of software for the following purposes:
| NO. | ITEM (AI software) | USAGE | LEVEL |
|---|---|---|---|
| 1 | Gemini (Google) | Brainstorming and reviewing requirements/design; consistency checks; technical explanations; summarising technical material (draft tool assignment — confirm) | Level 2 – Limited usage (specific tasks only) |
| 2 | Claude | Code review and refinement of Kotlin source; debugging suggestions; documentation drafting; test-case suggestions (draft tool assignment — confirm) | Level 2 – Limited usage (specific tasks only) |
| 3 | ChatGPT / GPT | Requirements review, test planning, QA wording and language editing (draft tool assignment — confirm) | Level 2 – Limited usage (specific tasks only) |
| 4 | DeepSeek | Reviewing architecture/technical logic; explaining source code; summarising AI output; AI-evaluation design (draft tool assignment — confirm) | Level 2 – Limited usage (specific tasks only) |
Sign-off: each member confirms and signs. Matric numbers and signatures are to be filled by the team.
## Part 2 — Team roles, modules and evidence (final PPT / video script)
| Member | Role (PPT / script) | Modules / tasks | Slides | Git / PR evidence (checked) |
|---|---|---|---|---|
| JIANGJUN | Project Manager & Lead Architect | Architecture, Node reverse-proxy, PR #11 NFR fixes, AI evaluation, closing | Slides 1–2, 12–16 | Lead commits; PR #11 (a7098df / merge 64ee992); PR merges #4–#13 |
| SUN CHENGYANG | Auth, QA & Documentation Lead | Module 5 FR5.1–5.3; functional requirements, emulator QA, AI usage log workbook, leaderboard/duplicate-report fixes | Slides 3–4 | PR #9 (137dae1 / cc3c981), PR #10 (e1c06f7 / bf7adb1), PR #12 (d5c91a6 / 010e801); GitHub identity Chengysng |
| XU ZIMAO | Core Feature & UX Developer | UI/UX redesign; Module 1 FR1.1–1.3 (live weather, passability, OSM routes, Heavy Rain Test); custom avatars; Google OAuth integration | Slides 5–7 | PR #4–#8 (Ailov993; commits 1fd5d74, d4e1ffb, f0a51f0, d3fa396, ce94ab2, 1f4feb0, 320a366, 105e2ea, a08bef2 …) |
| CHEN XUANZHU | AI & Reporting Developer (temporarily added to the role table per team instruction) | Module 2 FR2.1–2.3: photo assessment, manual grade confirmation, anti-abuse/duplicate reporting (acceptance) | Slide 8 | Role per final PPT/script. No commits under this name in current git history — contribution evidence and real AI-use records must be added by the member. |
| CAO LONGYANG | Mapping & Dispatch Developer | Module 3 FR3.1–3.3: MapLibre/OpenFreeMap campus map, long-press markers and ownership lock, two-tier dispatch, Room persistence | Slide 9 | PR #1–#3 (CaoLongyang; commits dbf491a, 6f5b924, 01f8acf, 8a745ce, 1d121ec) |
| ZHANGHANBO | Community, Localization & Validation Lead | Module 4 FR4.1–4.3: contribution board, eight-stage clearance, re-check/dispute; stakeholder validation; bilingual label cleanup | Slides 10–11 | PR #13 (Kimi-zhang649; commits a98ca09, 367c505, 1ff01b4 and others) |

CHEN XUANZHU was added temporarily to the role table per the team's instruction; no commits appear under that name in the current git history, so contribution evidence must be supplied by the member. GitHub identities: demons00041-bit / 上杉 / 上衫 (JIANGJUN), Chengysng (SUN CHENGYANG), Ailov993 / XU ZIMAO, CAO LONGYANG, Kimi-zhang649 (ZHANGHANBO).
## Part 3 — AI tools used by each member (draft register — to confirm)
| Member | Role area | Tool(s) in this draft | Main purposes | Status |
|---|---|---|---|---|
| JIANGJUN | Lead Architect | DeepSeek, Gemini (also Claude in the working workbook) | Architecture/NFR review, cloud-timeout design, AI evaluation design | To confirm for WIA2007 |
| SUN CHENGYANG | Auth, QA & Docs | ChatGPT/GPT | Auth/consent review, requirements and test-planning, documentation | To confirm |
| XU ZIMAO | Core Feature & UX | Claude | Weather/routes/UI code review, coordinate parsing, offline fallback | To confirm |
| CHEN XUANZHU | AI Reporting | Gemini | Photo-reporting flow and rule review | To confirm |
| CAO LONGYANG | Maps & Dispatch | Claude | Map/dispatch/persistence logic review and test design | To confirm |
| ZHANGHANBO | Community & Localization | Gemini | Leaderboard rules, anonymity, legacy-label cleanup | To confirm |

Starting suggestions come from the old working workbook's role→tool examples and the member's reference usage report; the workbook marks its Sample sheet as “Simulation only”. Confirm or replace with the actual tools/model/version.
## Part 4 — Prompt log (draft)
Background: the earlier local prototype SewageTrace / `UM-RainPath-legacy` (SDG 6 sewage reporting) was the starting codebase for UM RainPath; entries X-01, C-02, CAO-02, Z-01 and Z-03 concern code or logic that originated there or was adapted from it.

### Entry J-01 — Single 20-second wall-clock budget for the cloud classifier
- **Team member & role:** JIANGJUN — Project Manager & Lead Architect — NFR-1, AI integration
- **AI tool & version:** DeepSeek / Gemini [confirm for WIA2007]
- **Date:** 2026-12-28 (suggested from commit a7098df; confirm)
- **Assigned task & code/test evidence:** PR #11 (commit a7098df; merge 64ee992); app/src/main/java/com/umrainpath/app/ai/CloudClassifier.kt; app/src/test/java/com/umrainpath/app/CloudDeadlineTest.kt; docs/Non-Functional-Testing.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Our cloud photo classifier uses separate connect (8 s) and read (12 s) timeouts. A slow streaming response still took about 22 s in our emulator test, which fails the 20 s NFR-1 target. Review CloudClassifier's request path and propose a single overall deadline that includes image preparation, clamps the connect/read timeouts to the remaining budget, cancels the call at the deadline, and keeps a small safety margin. Keep Auto-mode fallback behaviour unchanged and make the budget testable without a real API.
- **Summary of AI output (no conversation links):** Measure one budget from the start of analyze(); compute deadlineMs = start + totalBudgetMs; derive each timeout as min(default, remainingMs); disconnect at the deadline through a watchdog; use 20,000 − 500 ms as the default budget; allow injecting a smaller budget in tests. It also noted that separate connect/read timeouts cannot bound total wall-clock time.
- **How the output was used or modified:** Implemented the single budget in CloudClassifier.kt (TOTAL_BUDGET_MS = 20,000 − 500 ms; dynamic connect/read clamping to remainingMs). Kept the 8 s / 12 s defaults as upper bounds when time remains. Added the slow-body deadline test. AI text was treated as a design suggestion and checked against the NFR wording.
- **How it was tested or verified:** CloudDeadlineTest (slowBody_abortsWithinOverallDeadline; defaultBudgetConstants_matchNfr1) passed in the archived JVM test run. Emulator slow-response evidence after the fix: 10/10 runs ≤ 20 s, median 19.506 s, maximum 19.517 s (docs/test-evidence/timing/slow-response-v21.csv; docs/Non-Functional-Testing.md).
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Heavily edited (confirm)

### Entry J-02 — NFR-1 timing protocol for cold start and first Forecast frame
- **Team member & role:** JIANGJUN — Project Manager & Lead Architect — NFR verification
- **AI tool & version:** DeepSeek / Gemini [confirm]
- **Date:** 2026-12-28/29 (suggested; confirm)
- **Assigned task & code/test evidence:** docs/Non-Functional-Testing.md; docs/test-evidence/timing/startup.csv; docs/test-evidence/performance/*
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** We need to verify NFR-1: cold start ≤ 3 s and first Forecast frame ≤ 3 s over ten runs on the emulator. Which timestamps should we record, how should we report median and P95, and what should we state about cache and network state? Give a test protocol and a checklist of claims we may and may not make.
- **Summary of AI output (no conversation links):** Record two events per cold launch: Android's am start -W TotalTime, and a monotonic time from launch to the first frame that shows the Forecast screen with its controls; keep cache state identical across the ten runs; sort a copy of each column and compute the median (average of 5th and 6th) and nearest-rank P95; count runs exceeding 3,000 ms. Report process start and visible content separately; do not generalise from cached launches to a fresh install or first offline launch.
- **How the output was used or modified:** Used as the measurement protocol in docs/Non-Functional-Testing.md and the evidence README. The team reported two separate timings and kept cache/network conditions explicit. Used as reference only; the measurement outputs came from the team's own runs.
- **How it was tested or verified:** Team re-ran the ten-launch protocol: recorded medians cold start 0.850 s / first Forecast frame 2.387 s, all 10/10 under 3 s; raw rows in docs/test-evidence/timing/startup.csv and performance evidence. First-run offline cache still listed as a limitation.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry J-03 — Privacy grid snapping for 50 m / 500 m / 1 km location accuracy
- **Team member & role:** JIANGJUN — Project Manager & Lead Architect — NFR-2
- **AI tool & version:** DeepSeek / Gemini [confirm]
- **Date:** 2026-12-28 (suggested; PR #11)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/CoarseLocation.kt; ReportFlow.kt (coarse rounding before save); MarkerService.kt; MarkerAndCampusTest.coarseLocation_snapsToSelectedGrid_regardlessOfRounding; androidTest/.../Nfr2PrecisionTest.kt; docs/test-evidence/privacy/precision_test.csv; docs/Non-Functional-Testing.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** The 1 km position-accuracy setting currently changes the label but still saves the exact coordinates. Review our privacy requirement NFR-2 and suggest a deterministic pre-storage rounding to a 50 m / 500 m / 1 km grid. It must be idempotent, scale longitude for latitude, and fall back safely for invalid or legacy values. Give a test that measures the actual displacement.
- **Summary of AI output (no conversation links):** Snap to cell centres with floor(coordinate / step) + 0.5; latitude step = precision / 111,320 m; longitude step uses cos(rounded latitude) so repeated rounding is idempotent; allowed set {50, 500, 1000}; normalize other values to the nearest allowed step; apply before persistence so reports, tickets and map pins use only the coarse point. Test displacement against the original coordinates for each setting.
- **How the output was used or modified:** Adopted in CoarseLocation.kt (round / normalizePrecision); wired into ReportFlow and MarkerService before saving. Tests cover grid snapping; the instrumented precision test reports measured displacement. No change to the user-facing setting labels.
- **How it was tested or verified:** JVM test coarseLocation_snapsToSelectedGrid_regardlessOfRounding (MarkerAndCampusTest) and Nfr2PrecisionTest passed. Measured displacement: 50 m → 10.1 m; 500 m → 188.4 m; 1 km → 206.7 m (docs/test-evidence/privacy/precision_test.csv; docs/Non-Functional-Testing.md).
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

### Entry J-04 — Evaluation design and honest reporting for the on-device road classifier
- **Team member & role:** JIANGJUN — Project Manager & Lead Architect — AI evaluation
- **AI tool & version:** DeepSeek / Gemini [confirm]
- **Date:** 2026-12-28 (suggested; commit a7098df)
- **Assigned task & code/test evidence:** app/src/androidTest/java/com/umrainpath/app/AiPerfEvaluationTest.kt; docs/AI-Performance.md; docs/test-evidence/ai-eval/ai_perf_log.csv; ai_perf_summary.json
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** We will run our on-device rain-road rule engine on 36 open-licence rain images. Help design a small evaluation that goes beyond a single accuracy number: exact grade match, within ±1 grade, mean absolute error, over-estimation as P3/P4, and whether the low-confidence/non-road gates fire. We also need to explain why rain-rule-2.0.0 — which reuses weights from an earlier water-quality prototype — might over-estimate dark wet scenes. Do not suggest tuning thresholds on these 36 images.
- **Summary of AI output (no conversation links):** Suggested the metric set and a per-scene-type breakdown (flood 6, heavy_rain 5, wet_road 8, dry 10, night 3, non_road 4); recommended keeping raw per-image rows and a JSON summary; warned that accuracy alone is misleading for an ordinal 5-level scale and that gate-trigger counts should be reported separately. Offered the hypothesis that reused turbidity/darkness weights treat dark wet roads as severe; recommended not tuning on the test set and stating the lack of a labelled UM photo set.
- **How the output was used or modified:** Used to shape AiPerfEvaluationTest and docs/AI-Performance.md. The team ran the evaluation and reported the results, including negative outcomes. AI analysis was treated as a hypothesis, not a finding.
- **How it was tested or verified:** Evaluation recorded: strict match 5/36 = 13.9%; within ±1 19/29 = 65.5%; mean error 1.24 levels; 23/36 graded P3/P4; 0/7 gate triggers (night & non-road). Raw CSV/JSON archived under docs/test-evidence/ai-eval/. Cloud model explicitly not evaluated in that round.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

### Entry S-01 — Google sign-in configuration check vs demo-account fallback
- **Team member & role:** SUN CHENGYANG — Auth, QA & Docs Lead — Module 5 (FR5.1–5.3)
- **AI tool & version:** ChatGPT/GPT [confirm]
- **Date:** 2026-12-28 (suggested; PR #12) / confirm
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/GoogleAuthHelper.kt (isConfigured, signIn); AuthScreen.kt (realGoogleReady lines 80, Google dialog); BugFixesTest.googleAuthHelper_validatesClientIdAndUmDomain
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Both builds show 'Sign in with Google'. One opens a list of demo users, while the other asks for a Google account. Which setting controls this, and what can we claim in the demo? Review GoogleAuthHelper.isConfigured and the Google button in AuthScreen, and tell me how to present the demo fallback honestly.
- **Summary of AI output (no conversation links):** Explained that AuthScreen passes R.string.google_web_client_id through GoogleAuthHelper.isConfigured: the trimmed ID must be non-empty and end with '.apps.googleusercontent.com'. Missing or invalid ID sends the user to the labelled demo picker after consent; a matching suffix only proves the build is configured, not that OAuth works or that a real UM login occurred. Real sign-in uses Credential Manager with GetSignInWithGoogleOption, then validates the returned email against allowed UM domains.
- **How the output was used or modified:** Kept the local selector clearly labelled as demo accounts; described the real Google flow separately in the walkthrough; kept the client ID out of shared notes. The helper treats a missing/invalid ID as unconfigured. The team also recorded which build produced each screenshot.
- **How it was tested or verified:** Unit test googleAuthHelper_validatesClientIdAndUmDomain (blank false, invalid suffix false, sample valid ID true). Emulator consent/demo screenshots exist. Real Google sign-in on a configured build is tracked separately and evidence is added only after an actual successful test.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry S-02 — UM email domain validation
- **Team member & role:** SUN CHENGYANG — Auth, QA & Docs Lead — Module 5 (FR5.1)
- **AI tool & version:** ChatGPT/GPT [confirm]
- **Date:** 2026-12-28 (suggested; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/DemoRepo.kt (ALLOWED_DOMAINS line 28, isAllowedUmDomain lines 36–39); BugFixesTest.umAuth_acceptsStudentAndStaff_andVerifiesPasswordHash; AuthScreen.kt domain checks (lines 290–291, 388–389)
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Would email.contains('um.edu.my') be a reliable check for both staff and student accounts? How should the app handle uppercase letters, surrounding spaces and look-alike domains such as @um.edu.my.example? Give a simple pure function we can unit-test.
- **Summary of AI output (no conversation links):** A substring test accepts look-alike domains. Keep the '@' in each allowed suffix so only '@siswa.um.edu.my' and '@um.edu.my' match; trim outer spaces, lowercase with a fixed locale, check basic email format first, and use the same rule for Google, password sign-in and registration. Authentication must still establish ownership of the account.
- **How the output was used or modified:** The team kept the two-suffix allowlist and shared the check between Google and email/password paths. Demo accounts and look-alike domains are rejected by the same rule.
- **How it was tested or verified:** Unit test umAuth_acceptsStudentAndStaff_andVerifiesPasswordHash accepts 24216617@siswa.um.edu.my and lecturer@um.edu.my; rejects someone@gmail.com, fake@notum.edu.my and '@um.edu.my'. Emulator flows show domain rejection messages; consent-gate UI evidence in docs/test-evidence/v21-supplemental/ui/.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

### Entry S-03 — Consent-gate behaviour across Google, demo, password and registration
- **Team member & role:** SUN CHENGYANG — Auth, QA & Docs Lead — Module 5 (FR5.1) + QA
- **AI tool & version:** ChatGPT/GPT [confirm]
- **Date:** 2026-12-31 (suggested from supplemental UI test; confirm)
- **Assigned task & code/test evidence:** AuthScreen.kt (Google handler lines 183–207; password sign-in 286–295; registration 385–399; demo 427–433); docs/test-evidence/v21-supplemental/ui/UI-Test-Record.md; auth-01..05 screenshots
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Does the privacy notice apply to Google, demo, password sign-in and registration? When I tried an empty registration form I saw an email warning before the consent warning. Is that expected? Map each handler to where the consent check occurs and suggest how to test each entry point so the checkbox is the only thing left unchecked.
- **Summary of AI output (no conversation links):** Google and demo entry check consent first. Email sign-in and registration validate email, password and nickname before checking the checkbox, so an empty form shows a field error first; this is input-validation order, not an exemption. Fill in valid fields and leave only consent unchecked to isolate the gate. Demo login is called only in the else branch. Reading source shows intent but not device behaviour; keep source review and UI observation separate.
- **How the output was used or modified:** Used to build a per-entry-point QA checklist and to phrase what the team may claim. The earlier password/registration 'code review only' notes were updated after emulator runs once screenshots were captured. The notice text continues to appear for all entry points.
- **How it was tested or verified:** Emulator evidence: un-ticked consent blocks Google/demo/password sign-in and registration; ticking consent lets registration/sign-in succeed (docs/test-evidence/v21-supplemental/ui/auth-01..05). Code locations listed above; manual UI test record archived.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry X-01 — Passability score and the covered-walkway weather factor
- **Team member & role:** XU ZIMAO — Core Feature & UX Developer — Module 1 (FR1.1–1.3)
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-12-26 (suggested from PR #4–#8; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/PassabilityEngine.kt (lines 158–176); app/src/test/java/com/umrainpath/app/PassabilityEngineTest.kt (heavyRain_degradesExposedMudPath..., recentNearbyReports_elevate..., heavyRainDemoScenario_flags...); docs/Design-Document.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** During Heavy Rain Test the Tasik Varsiti trail gets a stronger warning than the covered link to the library. Walk through the calculation with no nearby reports and confirm how a covered walkway changes the weather term. Explain the 40/35/25 weights and what the result means for a student choosing a path.
- **Summary of AI output (no conversation links):** Heavy Rain Test produces weather score 100; with no nearby reports the report term is zero. A covered walkway multiplies the raw weather value by 0.30 before weighting: score = round(0.40 × effectiveWeather + 0.35 × reportScore + 0.25 × intrinsic), clamped to 0–100. Using the stored segment risks, the exposed Tasik trail scores about 61 (P3) and the covered library link about 16 (P1). Fixed weights cannot capture every local obstruction; a covered path can still flood if drainage fails.
- **How the output was used or modified:** Kept the 40/35/25 formula and the covered factor in PassabilityEngine; used the explanation to describe the score transparently and to design test cases (exposed trail vs covered walkway, with/without nearby reports). No model weights were changed.
- **How it was tested or verified:** Unit tests in PassabilityEngineTest verify exposed paths degrade under heavy rain while covered walkways stay convenient, nearby reports raise scores, and the Heavy Rain Test scenario flags exposed paths as avoid. UI screenshots show the differences; docs describe the formula.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry X-02 — GeoJSON coordinate order in OSM route parsing
- **Team member & role:** XU ZIMAO — Core Feature & UX Developer — Module 1 (FR1.2–1.3)
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-12-26 (suggested; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/OsmRoadService.kt (parseRouteCoordinates lines 54–72); PassabilityEngineTest.osmRoadService_parsesCurvedGeoJson_andAllSegmentsFollowRealOsmPaths; MapScreen.segmentsToGeoJson (lines 1626–1641)
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** The walking service returns four coordinate pairs, but my line appears far from UM when I pass the first number of each pair as latitude. Where should the conversion happen? Review our GeoJSON parsing and drawing code and explain the coordinate order at each boundary.
- **Summary of AI output (no conversation links):** GeoJSON/OSRM positions are [longitude, latitude]. In parseRouteCoordinates, index 0 is longitude and index 1 is latitude; skip pairs with fewer than two values or NaN; only return a geometry when at least two points survive. Keep the order explicit when converting to GeoPoint. MapLibre's Point.fromLngLat expects longitude first again. A swapped pair can contain two plausible numbers, so test a known UM location and point count as well as numeric validity.
- **How the output was used or modified:** Kept the parser's explicit lng/lat unpacking and the MapLibre lng-first call; added/retained unit tests that parse a curved test response and verify all segments follow real OSM paths. Used to explain why lines must be checked against a known campus location.
- **How it was tested or verified:** PassabilityEngineTest.osmRoadService_parsesCurvedGeoJson_andAllSegmentsFollowRealOsmPaths passed. Emulator Safe Route / map polyline matches UM roads (screenshots in docs/test-evidence and app).
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry X-03 — Offline route geometry fallback and what can be claimed about offline use
- **Team member & role:** XU ZIMAO — Core Feature & UX Developer — Module 1 / NFR-1 context
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-12-31 (suggested from supplemental offline test; confirm)
- **Assigned task & code/test evidence:** PassabilityEngine.kt (stored polylines/anchors); MapScreen.kt (liveGeometries fallback lines 1626–1656); docs/test-evidence/v21-supplemental/offline/Offline-Test-Record.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** If the walking service returns no coordinates in airplane mode, how can the map still draw a curved route? What would we need to check before saying the whole map works offline? Review our route geometry fallback.
- **Summary of AI output (no conversation links):** Each segment has stored points. The app uses live OSM geometry only when it has at least two points; otherwise it draws the stored polylines/anchors (segmentsToGeoJson and routeToGeoJson both apply this). So a failed walking-service call can still leave route shapes. Background map tiles use a separate cache: drawing a route after an online visit does not establish what a fresh install shows offline. Separate three claims: route can be calculated, route shape can be drawn, and base map can be displayed.
- **How the output was used or modified:** Used to keep the offline claim precise in the Offline-Test-Record and NFR documentation. The team tested airplane-mode fallback after the map had been cached and explicitly left 'first-ever offline cold launch without cached tiles' unverified.
- **How it was tested or verified:** Offline emulator run (airplane mode verified; app restarted) showed Offline · fallback weather, 10 routes, heavy-rain scenario and local recognition with cached map; docs/test-evidence/v21-supplemental/offline/Offline-Test-Record.md and screenshots. First-run offline tiles remain a limitation.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry C-01 — Classifier routing modes and explicit fallback reasons
- **Team member & role:** CHEN XUANZHU — AI & Reporting Developer — Module 2 (FR2.1–2.3)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12 (to confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/ai/AutoClassifier.kt (lines 39–84); ReportFlow.kt; docs/Design-Document.md; docs/test-evidence/v21-supplemental/offline/Offline-Test-Record.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** When I switch off the network, Auto still gives me a photo score. Should Cloud Only do the same? How do I distinguish a missing key from a lost connection? Review AutoClassifier's AUTO / LOCAL / CLOUD routing and explain what the UI should show.
- **Summary of AI output (no conversation links):** AUTO uses the cloud only when a credential is configured (and for gateway mode, a gateway URL is present); otherwise it returns the local result with a reason (forced_local, no_key, no_gateway). If offline, AUTO falls back to local with no_network; CLOUD throws CloudException instead of silently falling back. Cloud failures in AUTO fall back with the exception reason; in CLOUD they surface an error. The engine name and reason should always be shown together.
- **How the output was used or modified:** Kept the routing branches and the engine/fallback banner; used the reason list to check UI messages and the design document. The team documented that local and cloud scores can differ and that cloud-only must fail loudly.
- **How it was tested or verified:** Source review against the branches above; emulator no-key Auto run shows 'On-device road engine used — No DeepSeek key configured…' and local model rain-rule-2.0.0 (docs/test-evidence/v21-supplemental/offline/Offline-Test-Record.md). Cloud end-to-end evaluation is tracked separately in this project.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry C-02 — Low-confidence and non-road gates for photo reports
- **Team member & role:** CHEN XUANZHU — AI & Reporting Developer — Module 2 (FR2.2–2.3)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12 (to confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/ai/OnDeviceClassifier.kt (lines 154–191); ReportFlow.kt (lines 70–82); BugFixesTest.onDeviceClassifier_blocksRealBlurryDarkAndOverexposedPhotos_andCloudTimeoutUnder20s; docs/AI-Performance.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** A nearly black image can still get a high obstruction score. Which values should stop it from creating a ticket, and how can we explain that decision to the reporter? Review the dark, blur and overexposure quality flags used to derive confidence.
- **Summary of AI output (no conversation links):** Extreme underexposure is flagged when luminance < 0.14 and darkRatio > 0.78; severe defocus when contrast < 5.5 and detailDensity < 0.04; extreme overexposure when luminance > 0.90 and whiteRatio > 0.72. Each adds two flags and sets severeQualityDefect. Confidence is LOW when severeQualityDefect or qualityIssue ≥ 0.6 or flagCount ≥ 2; ReportFlow blocks LOW and non-road results, saving only a local draft and asking for a retake. Real night hazards can be missed, so the limitation must stay visible.
- **How the output was used or modified:** Kept the gate thresholds and the ReportFlow blocking branches; kept the original obstruction score visible for review but not presented as an accepted ticket. The 36-image evaluation deliberately did not tune these thresholds.
- **How it was tested or verified:** Unit test onDeviceClassifier_blocksRealBlurryDarkAndOverexposedPhotos_andCloudTimeoutUnder20s passed. In the 36-image evaluation, night/non-road gate triggers were 0/7 — reported honestly as a limitation (docs/AI-Performance.md). Emulator check on the GitHub-downloaded APK (31 Dec 2026): the 'Low confidence · photo of a screen' demo scene returned index 25, P1, low confidence; choosing manual P3 and confirming left report r-mybqngo4-275 as DRAFT with no ticket and showed 'Not filed — Confidence is low, so no maintenance ticket was opened ... saved locally' (docs/test-evidence/gh-release-emulator-2026-12-31/README.md). This gives the UI blocking branch its independent live demonstration.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry C-03 — Manual grade override and the P2 ticket threshold
- **Team member & role:** CHEN XUANZHU — AI & Reporting Developer — Module 2 (FR2.2)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12 (to confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/model/Models.kt (lines 30–35); ReportFlow.kt (lines 84–93); docs/Functional-Requirements.md FR2.2; ReportingRulesTest; BugFixesTest.rankAndStats_respectManualUpgrade_andExcludeDrafts
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** The photo analysis says P1, but a student at the scene chooses P3. Which grade drives ticket creation? Would reversing the two grades change the result? Explain the rule and how a manual choice can still leave a report as a draft.
- **Summary of AI output (no conversation links):** SeverityLevel.moreSevere keeps the higher grade: if b is null or a.rank ≥ b.rank, a is returned, otherwise b. ReportFlow uses effective = moreSevere(analysis.level, manualLevel); a report can create a ticket only when effective.rank ≥ R2 (P2) and autoReport is on and the duplicate/daily limits pass. P1 + P3 gives P3 in either order; P1 + P1 gives P1; a manual P3 with automatic reporting switched off remains a draft. Keep both grades visible so a reviewer can see why the final grade changed.
- **How the output was used or modified:** Kept moreSevere and the effective-level routing; used the explanation in the form/result wording and to verify the 'AI suggests P4' vs manual grade UI. Tests cover manual upgrade and draft handling.
- **How it was tested or verified:** BugFixesTest.rankAndStats_respectManualUpgrade_andExcludeDrafts and ReportingRulesTest.p3AndP4AllowTwoTicketsButOnlyOnePointAtDefaultPrecision passed. Emulator confirmation form requires a manual level and shows the AI suggestion; FR2.2 evidence in docs/test-evidence/.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry CAO-01 — Two-tier dispatch, three-witness escalation and the campus P4 referral
- **Team member & role:** CAO LONGYANG — Mapping & Dispatch Developer — Module 3 (FR3.1–3.3)
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-11-21 (suggested from PR #1–#3; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/TicketService.kt (createTicket lines 59–91; escalateIfNeeded lines 284–317); Campus.kt; MarkerAndCampusTest; ReportingRulesTest; docs/test-evidence/v21-supplemental/ui/UI-Test-Record.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Can three reports by one person escalate a campus incident? How should we design a test that distinguishes multiple witnesses from the automatic referral of a severe incident? Review our two-tier dispatch logic for the UM boundary.
- **Summary of AI output (no conversation links):** Escalation radius is 300 m on campus and 1 km off campus, within 72 hours; drafts, rejected reports and the reporter's own other reports are excluded; distinctUsers counts distinct other reporters plus one, so three reports by one person count as one witness. At ticket creation a campus P4 goes straight to external referral, which can be confused with witness escalation; use a P2 case to isolate the witness rule. Controls should move one prior report to 301 m or 73 h old.
- **How the output was used or modified:** Kept the 300 m / 72 h / 3 distinct users rule and campus-P4 referral; used the test design to separate witness escalation from automatic referral in unit tests and the UI walkthrough. Dispatch remains a local simulation; no real orders are sent.
- **How it was tested or verified:** Unit tests campusReport_goesToNearestCampusUnit, offCampusReport_goesToExternalAuthority, referral_isAlwaysAnExternalAuthority, p4UsesTasikWatchpointAndKeepsCampusPrimaryWithExternalReferral, campusThresholdCountsPeopleWithPointsByReportLocationAndWindow passed. Emulator ticket t-my8fnxnu showed UM Security & Flood Response and referral to KL Flood & Civil Defence Response (UI-Test-Record).
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

### Entry CAO-02 — Room persistence mapping and resource-ID fallbacks after the SewageTrace → UM RainPath transition
- **Team member & role:** CAO LONGYANG — Mapping & Dispatch Developer — Module 3 (Room persistence)
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-11-21 (suggested; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/db/AppDatabase.kt; Mappers.kt; PersistentList.kt; PersistenceMappingTest.kt (9 tests)
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** We have migrated the old SewageTrace app into UM RainPath and now keep five Room tables. Review our entity-model mappers: reports, tickets, ticket_logs, bookings and users must round-trip without losing fields; enum and string-resource IDs must survive resource renames or fall back safely instead of crashing. What tests do we need?
- **Summary of AI output (no conversation links):** Round-trip every entity through its mapper and assert all fields (including nullable manual/AI levels, AI index/level, ticket referral fields, log textResourceId, booking lab report, user profile). Use enumOr defaults for unknown persisted codes; for log text resources, check that after resource IDs change, a missing ID falls back to stored plain text rather than throwing Resources.NotFoundException. Keep a test for PersistentList notification on writes vs silent load.
- **How the output was used or modified:** Kept the mapper structure and enumOr/fallback handling; ensured the listed round-trip tests exist. No schema change was made for this log entry; legacy identifiers were retained where compatibility required.
- **How it was tested or verified:** PersistenceMappingTest: 9 tests passed in the archived JVM run (report_roundTrip_keepsEverything, report_evidenceResourceId_survivesRebuild, report_nullManualLevel_staysNull, ticket_roundTrip_includingReferral, ticketLog_textResource_survivesRebuild, ticketLog_deletedResource_fallsBackInsteadOfCrashing, booking_roundTrip_withAndWithoutLabReport, user_roundTrip, persistentList_notifiesOnWrites_butNotOnSilentLoad).
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry CAO-03 — Ownership and locking of long-press markers
- **Team member & role:** CAO LONGYANG — Mapping & Dispatch Developer — Module 3 (FR3.2)
- **AI tool & version:** Claude [confirm]
- **Date:** 2026-11-21 (suggested; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/MarkerService.kt (isMine, canEdit, canMoveOrDelete lines 31–37); MarkerAndCampusTest (create_makesManualDraftWithManualLevel, othersMarkers_cannot_beTouched, move_and_delete_ownDraft, reportInTicket_canBeEdited_butNotMovedOrDeleted); FR3.2 UI record
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** Long-pressing the map creates a photo-free draft. Who should be able to edit, move and delete it, and what should change once it is linked to a ticket? Review MarkerService.canEdit and canMoveOrDelete and suggest the unit-test cases.
- **Summary of AI output (no conversation links):** A marker is a Report with engine manual and status DRAFT; isMine compares userId with the owner. canEdit is true for the owner; canMoveOrDelete(r, userId) = isMine(r, userId) && r.ticketId == null. Once linked to a ticket, the location becomes evidence and must not be moved or deleted (editing text/grade may remain allowed). Create should apply CoarseLocation.round before saving; representativeIndex maps P4→80, P3→60, P2→40, P1→22, P0→7. Test non-owner rejection, owner move/delete before linking, and lock after linking.
- **How the output was used or modified:** Kept canEdit/canMoveOrDelete and the manual-draft creation; used the test cases and the UI wording for FR3.2. Coarse rounding is applied in create (lines 50–51).
- **How it was tested or verified:** MarkerAndCampusTest tests passed: create_makesManualDraftWithManualLevel, othersMarkers_cannot_beTouched, move_and_delete_ownDraft, reportInTicket_canBeEdited_butNotMovedOrDeleted. Emulator long-press flow and ownership/lock record in docs/test-evidence/v21-supplemental/ui/UI-Test-Record.md.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry Z-01 — Leaderboard eligibility and the difference between duplicate-report rules and ranking dedupe
- **Team member & role:** ZHANGHANBO — Community, Localization & Validation Lead — Module 4 (FR4.1–4.3)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12-29 (suggested from PR #13; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/TicketService.kt (RankService.eligible lines 343–345; countsForRank lines 347–356; buildBoard lines 358–385); ReportFlow.kt (checkTicketLimits lines 30–46); ReportingRulesTest; BugFixesTest.rankAndStats_respectManualUpgrade_andExcludeDrafts
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** For the leaderboard, should a saved draft count? If the photo score is P1 and a reporter raises it to P2, does it qualify? Two reports 600 m apart within an hour create two tickets but only one leaderboard point — which rule explains that? Explain the eligibility and dedupe rules so the rule card is accurate.
- **Summary of AI output (no conversation links):** A report is eligible only if its status is not DRAFT/REJECTED and its effective (manual-adjusted) level is at least P2. Ranking then counts only the first eligible report per user within 1 km and 24 h; ticket creation separately blocks duplicates within 200 m and 24 h, allows up to 5 reports in a rolling day, and does not create a record for a duplicate attempt. So at 600 m two tickets can exist but the leaderboard gives one point because 600 m < 1 km. The campus board hides when fewer than 5 campus contributors have points.
- **How the output was used or modified:** Kept the eligibility/dedupe logic and used this explanation for the visible rule card and the nine-user walkthrough. Tests were used to confirm boundary cases. No scoring weights were invented.
- **How it was tested or verified:** ReportingRulesTest (p3AndP4AllowTwoTicketsButOnlyOnePointAtDefaultPrecision, duplicateUsesLatestMatchAndIncludesThe24HourBoundary, ticketLimitUses200MetresAndIgnoresOtherPeopleDraftsAndRejections, onlyEligibleReportsFromTheSameUserCanSuppressAPoint, fiveReportsStillLimitNewLocationsForARollingDay, campusThresholdCountsPeopleWithPointsByReportLocationAndWindow, changingWindowDoesNotTurnARepeatIntoANewPoint) and BugFixesTest.rankAndStats_respectManualUpgrade_andExcludeDrafts passed. UI leaderboard screenshots archived.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

### Entry Z-02 — Anonymous leaderboard rows — masking name and avatar consistently
- **Team member & role:** ZHANGHANBO — Community, Localization & Validation Lead — Module 4 (FR4.1)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12-29 (suggested; confirm)
- **Assigned task & code/test evidence:** app/src/main/java/com/umrainpath/app/data/TicketService.kt (lines 387–402); BugFixesTest.rankService_masksNicknameAndAvatarForAnonymousUsers; ReportingRulesTest (lines 124–134); docs/test-evidence/privacy/board-before.png, board-after.png
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** After a user enables anonymity, hiding their nickname still leaves a recognisable umbrella icon. Which parts of the leaderboard row should change, and which should stay the same? Review how the leaderboard builds a row.
- **Summary of AI output (no conversation links):** Mask the nickname, uploaded avatar path and avatar preset together; otherwise a distinctive icon re-identifies the person. Keep rank, valid findings, accepted/resolved counts and city unchanged; expose isAnonymous so the UI can show 'Anonymous commuter (You)'. The underlying profile stays intact so the user can turn anonymity off later. Note the residual risk that a unique rank or score can still hint at identity in a very small group.
- **How the output was used or modified:** Used to check/keep the hideIdentity masking in buildBoard (displayName 'Anonymous', avatarPath/avatarPreset blank, isAnonymous true). The rule card explains what changes. Privacy limitation remains disclosed.
- **How it was tested or verified:** BugFixesTest.rankService_masksNicknameAndAvatarForAnonymousUsers passed (anon row isAnonymous true, displayName 'Anonymous', visible Aisyah row unchanged). ReportingRulesTest also asserts anonymous display. Emulator before/after anonymity screenshots are in docs/test-evidence/privacy/.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Used as reference only (confirm)

### Entry Z-03 — Bilingual resource parity and removal of legacy sewage labels
- **Team member & role:** ZHANGHANBO — Community, Localization & Validation Lead — Module 4 / localization (PR #13)
- **AI tool & version:** Gemini [confirm]
- **Date:** 2026-12-29 (suggested from PR #13 commits a98ca09..1ff01b4; confirm)
- **Assigned task & code/test evidence:** app/src/main/res/values/strings.xml; values-zh/strings.xml; PR #13 (Kimi-zhang649 commits: Clean up legacy sewage labels; Rename legacy sewage resource use; Sync Chinese footer version); docs/SewageTrace-History.md
- **Prompt submitted (reconstructed summary — replace with exact original prompt):** We have rebranded the old sewage-reporting prototype as UM RainPath (rainy-day campus passability). Review the English and Simplified Chinese string resources for: keys present in one language but missing in the other, placeholder-count mismatches, and user-facing strings that still use legacy sewage/water-quality terminology. Suggest replacements only; do not change app behaviour or internal identifiers.
- **Summary of AI output (no conversation links):** Compare the key sets and placeholder counts of values/strings.xml and values-zh/strings.xml; replace user-facing 'sewage/pollution/water quality' wording with rainy-day path wording in both languages; keep legacy identifiers (R0–R4, Booking, AgencyType, pollution_index key) where compatibility requires it; do not touch keys referenced in code without checking. Report mismatches as a list for manual review.
- **How the output was used or modified:** Used during the PR #13 localization cleanup. Both locale files ended with 730 string entries and identical key sets; UI strings were reviewed in English and Chinese. Internal legacy identifiers were retained intentionally for compatibility and documented in SewageTrace-History.md.
- **How it was tested or verified:** Build passes; automated comparison of the two strings.xml files gives 730 string elements each, 0 keys only in one language; emulator language switching and screenshots exist. Repo tests passed in the archived run.
- **Modification level (tick after confirming):** [ ] Used directly  [ ] Lightly edited  [ ] Heavily edited  [ ] Used as reference only — draft suggestion: Lightly edited (confirm)

## Part 5 — Team reflection (draft responses; member to confirm)
**5.1 For which assigned task did AI help most, and why?** AI was most useful as a review and test-planning assistant for the architecture/NFR work and for checking consistency between requirements, code and test evidence (e.g. breaking the 20 s NFR into a single wall-clock budget, designing the cold-start/first-frame timing protocol, and turning “respect location precision” into a pre-storage grid-snapping test). The team still verified every point against source code, the course brief and unit/emulator results.
**5.2 Describe one AI error or incorrect output. How did you detect and correct it?** Draft example A (JIANGJUN to confirm): separate 8 s connect and 12 s read timeouts were assumed to bound a cloud call at 20 s, but the team's slow-body emulator test showed about 22.1 s (0/10 met the target). The team measured wall-clock time, replaced the two independent waits with a single 20 s budget (20,000 − 500 ms safety margin), and re-ran the test: 10/10 passed, median 19.51 s. Draft example B (SUN CHENGYANG to confirm): a naive substring check for “um.edu.my” would accept look-alikes such as @um.edu.my.example; the team replaced it with anchored suffixes, normalised case/whitespace and added rejection tests. These examples were reconstructed from project evidence and must be confirmed or replaced by the named member.
**5.3 How confident are you in your submitted work considering you used AI? Explain.** Confident for claims backed by source lines, unit tests, emulator evidence and archived raw data, because AI suggestions were treated as drafts and verified by the team. Known limits remain: the on-device rule model is uncalibrated (13.9% exact match on 36 open-licence images), the cloud model was not evaluated in the original round (any later cloud test is reported separately), real Google sign-in depends on a configured build (this APK falls back to demo), first-ever offline cold launch without cached tiles shows a blank base map while the forecast list still works (checked on the real TD Tech M40), and the FR4.3 positive '<30' clearance branch is still unverified because the dry-path sample returns index 34. Low-confidence photo gating was demonstrated live on the emulator (DRAFT, no ticket). These are stated in the report.

## Part 6 — Declaration (adapted; each member to confirm)
I declare that:
1. The tasks, modules and contributions listed for me in Part 2 are my own assigned contribution to the group project.
2. All AI tools I used and all prompts I submitted are accurately recorded in this log after I verify them; I will add any omitted use before submission.
3. All AI-generated content I used has been personally reviewed, verified against project code, tests, course materials and the assignment brief, and corrected where necessary.
4. The final code, documentation, tests and evidence submitted represent my own understanding and effort — not a direct copy-paste of AI output.
5. I understand that misrepresenting AI use, or submitting AI content as my own without disclosure, may constitute academic dishonesty under Universiti Malaya regulations.

### Before submission — member verification checklist
- Confirm the AI tool(s), model name/version and date for every entry; delete or replace any suggested tool you did not use.
- Replace each reconstructed prompt with your exact original prompt (or state honestly that the original prompt is unavailable); add any missing AI use. Omitting AI use is an academic-integrity matter.
- Tick the true modification level for each entry.
- Check every source path and test name you cite; add screenshots/commit links where available (no AI conversation links).
- The nine-user report and raw material are archived under `docs/test-evidence/user-testing/`; the new user questionnaire (four open pre-use / post-use questions) has no archived responses yet and must not be claimed.
- Each member signs the declaration (or produces an individual Appendix 2(b) if required); attach the final log to the report and link it from README.
