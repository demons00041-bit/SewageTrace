# UM RainPath — Requirements Specification

**WIA2007 Mobile Application Development · Group Project · SDG 13 Target 13.3**
Baseline: `v2.1-demo` (versionCode 5) · package `com.umrainpath.app` · `master`

> This document consolidates the requirement baseline used in the final report. The detailed, per-requirement English specification with file references is in [Functional-Requirements.md](Functional-Requirements.md); the measured results are in [Non-Functional-Testing.md](Non-Functional-Testing.md) and [AI-Performance.md](AI-Performance.md).

---

## 1. Product summary and scope

UM RainPath (马大雨行) is an Android application for the Universiti Malaya (UM) community. It helps students and staff choose safer walking routes during heavy rain, report road obstructions (ponding, mud, blocked drains, fallen branches), and follow up on clearance. The app is a **climatic-adaptation and early-warning aid**, not an official weather warning, traffic control or safety-certification service.

The system scope covers five functional modules, **15 functional requirements (3 per module)** and **2 non-functional requirements**:

| Module | Area | FR IDs | AI involvement |
| --- | --- | --- | --- |
| 1 | Weather, passability and routing | FR1.1–FR1.3 | Rule-based multi-source fusion (not machine learning) |
| 2 | Photo assessment and reporting | FR2.1–FR2.3 | **AI module**: on-device rule engine + optional cloud multimodal model |
| 3 | Campus map and incident assignment | FR3.1–FR3.3 | None |
| 4 | Community and clearance tracking | FR4.1–FR4.3 | None |
| 5 | Identity and personal preferences | FR5.1–FR5.3 | None |

---

## 2. Problem context and SDG alignment

### 2.1 The UM problem

UM sits in a tropical climate with frequent intense afternoon thunderstorms and monsoon-season heavy rainfall. Short, intense downpours make campus walking paths muddy and slippery, create localised ponding in low-lying spots, block drains with debris, and bring down branches. These conditions affect daily movement between residential colleges, faculties and shuttle stops, and create safety concerns for students, staff and visitors.

The problem is documented and recurring, not hypothetical. On 26 September 2026, New Straits Times reported that flash floods briefly hit the UM campus amid new-student registration after heavy rain in Kuala Lumpur, with water seen in front of the campus around 5.15 pm and the UM spokesperson confirming that the floodwaters receded. A follow-up report on 27 September described knee-deep water near the campus in social-media videos and stated that normal registration continued. The same wet-weather pattern causes fallen trees and localised flooding elsewhere in Kuala Lumpur (see the news items listed in [References.md](References.md)).

The design review also noted that covered walkways and exposed slopes or lakeside trails can receive very different conditions in the same rain event — one reason a single city-wide weather reading is not enough for a campus route decision.

### 2.2 SDG target

- **SDG 13 — Climate Action**
- **Target 13.3**: "Improve education, awareness-raising and human and institutional capacity on climate change mitigation, adaptation, impact reduction and early warning." (United Nations, n.d.)

UM RainPath contributes to 13.3 through three routes:

1. **Early warning**: weather-aware passability forecasts for ten campus paths (FR1.1–FR1.2), with P0–P4 grading and explicit "avoid / caution / passable" guidance.
2. **Education and awareness**: in-app rain-safety and emergency guide, plain-language explanation of the obstruction index, evidence and confidence, and explanation of any AI fallback.
3. **Community and institutional capacity**: crowd-sourced photo reports (FR2.1–FR2.3), campus escalation and referral logic (FR3.3), transparent eight-stage clearance tracking and community recognition (FR4.1–FR4.3).

The previous SDG 6 prototype theme is retained only as a historical record in [SewageTrace-History.md](SewageTrace-History.md); the current product targets only SDG 13 Target 13.3.

### 2.3 Stakeholders

| Stakeholder | Interest in the app |
| --- | --- |
| UM students (UG/PG, local and international) | Plan a drier/safer route; report hazards; see whether a reported path has been cleared |
| UM academic and support staff | Same route and reporting needs; commute during peak hours |
| Residential college (Kolej Kediaman) residents and management | Exposed routes between colleges and faculties; shared responsibility for nearby hazards |
| Department of Development & Estate Maintenance (JPPHB) | Receives routed campus maintenance tickets; maintains campus infrastructure and drainage |
| UM Security Division (Auxiliary Police) | Emergency/urgent hazard escalation; 24-hour hotline 03-7967 7070 is shown in the app's safety guide |
| UM Sustainability Centre / wider UM community | Sustainability education and climate-adaptation awareness (SDG 13 target 13.3) |

**Evidence note for the report.** Requirement statements below were derived from team observation and the prototype review recorded in the repository. User testing with nine non-team UM students is summarised in the archived report [UM-RainPath-9-User-Testing-Report.docx](test-evidence/user-testing/UM-RainPath-9-User-Testing-Report.docx) (see [Implementation-and-Testing-Evidence.md](Implementation-and-Testing-Evidence.md)); the team confirmed the testing is real and participant consent has been obtained. Stakeholder interviews are being recorded on video by the team and will be uploaded later; the report should cite them only once available and must not claim stakeholder findings before the recordings are uploaded.

---

## 3. Functional requirements

Each module contains exactly three detailed functional requirements. In every table, "Contribution" explains how the requirement serves Target 13.3 and the UM problem.

### Module 1 — Weather, passability and routing

| ID | Functional requirement | Contribution to 13.3 / UM problem |
| --- | --- | --- |
| **FR1.1 Select a forecast** | The system shall show current, +1 h and +3 h conditions. While the Forecast screen is live, it shall request updates every minute. Selecting a simulated weather scenario shall pause live updates until the user returns to Live. | Gives early warning based on current and imminent rain so a student can compare leaving now with waiting; the simulation lets the app be demonstrated and explored when it is not actually raining. |
| **FR1.2 Grade campus paths** | For each of the ten UM segments, the system shall combine weather (40%), nearby reports (35%) and segment risk (25%) into a 0–100 score and a P0–P4 grade. Drafts, rejected reports and reports older than 72 hours shall be excluded. Covered walkways shall reduce the weather contribution. | Turns rainfall data and recent sightings into route-specific, understandable warnings for exposed versus covered campus paths. |
| **FR1.3 Compare walking routes** | Given two different campus zones, the system shall let the user choose covered walkways, avoidance of mud and floods, or a balanced route. It shall list the recommended segments, walk time, covered percentage and worst grade, and let the user highlight the route. | Helps commuters see what extra walking time buys in shelter or reduced exposure, supporting safer decisions during rain. |

### Module 2 — Photo assessment and reporting (AI module)

| ID | Functional requirement | Contribution to 13.3 / UM problem |
| --- | --- | --- |
| **FR2.1 Assess a road photo** | The app shall accept a camera photo or gallery image, identify demonstration scenes separately, and return an obstruction score, grade, confidence and supporting observations. In Auto mode it shall explain any fallback to the local engine. | Lowers the effort of reporting road hazards; an explainable AI assessment gives the reporter grounds to act on a wet-weather warning. |
| **FR2.2 Confirm the severity** | The app shall accept a note of up to 500 characters, require a manual grade before submission, and use the more severe of the manual and AI grades. Low-confidence or non-road results shall be blocked from creating tickets. | A person on site can flag a submerged kerb the image missed without accidentally downgrading a severe alert; blocking unreliable results protects data quality. |
| **FR2.3 Decide whether to open a ticket** | P0 and P1 reports shall be kept as drafts. Higher grades shall stay local when automatic reporting is off. Eligible P2–P4 reports shall be rejected as repeats when the same user reports within 200 m and 24 hours; a five-report rolling-day limit shall be enforced. Accepted reports shall link to their ticket. | Prevents duplicate work for maintenance staff, discourages spam, and turns valid citizen observations into actionable campus tickets. |

**Why AI is used here (justification).** During heavy rain a reporter has limited time and may find a long form burdensome. Image classification provides an immediate, consistent first triage and structured observations; the human still confirms the final grade, and the rules are deterministic and offline-capable. The cloud model is optional and only adds value when configured; the local rule engine is the private fallback. This is the clearly identified AI module required by the course brief.

### Module 3 — Campus map and incident assignment

| ID | Functional requirement | Contribution to 13.3 / UM problem |
| --- | --- | --- |
| **FR3.1 Find hazards and facilities** | The app shall let users filter reported points by grade and facilities by category; selecting a point shall open its details. Opening a report on the map shall bring its marker into view even if a previous grade filter excluded it. | Lets a student locate a reported blockage and find a nearby shelter, shuttle stop or campus unit along the route. |
| **FR3.2 Manage a map marker** | A long press shall let the user save a photo-free draft with a name, grade and note. Only the owner may edit it. Once a ticket links to the marker, moving or deleting it shall be prevented. | Lets people mark a flooded path without taking a photo while preserving the location evidence attached to a ticket. |
| **FR3.3 Assign and escalate incidents** | Within the 1.4 km campus boundary, the app shall assign the nearest available campus unit. A campus P4 ticket shall also be referred externally. A campus incident shall be escalated when three distinct reporters corroborate it within 300 m and 72 hours. Off-campus cases shall go to an external agency. | Routes multiple witnesses or a blocked path to additional help while the campus unit stays responsible, supporting institutional response capacity. (The demo simulates assignment locally; it does not dispatch real staff.) |

### Module 4 — Community and clearance tracking

| ID | Functional requirement | Contribution to 13.3 / UM problem |
| --- | --- | --- |
| **FR4.1 Rank contributions** | The app shall offer UM Campus and All Zones views for 7 days, 30 days or all time. It shall count eligible P2+ reports, excluding drafts, rejected reports and repeat sightings by the same person within 1 km and 24 hours. Anonymous names and avatars shall be masked. | Rewards distinct, useful observations without requiring public identity, encouraging sustained community participation in hazard monitoring. |
| **FR4.2 Follow a ticket** | The reporter shall be able to open a ticket and inspect the assigned unit, current stage, progress and dated history across the eight stages from submission to closure. | Makes the response transparent: a commuter can distinguish a report merely filed from one crews have checked, building trust in reporting. |
| **FR4.3 Recheck or dispute clearance** | The app shall show the result of a follow-up photo and mark a path clear only for a road image scoring below 30. A dispute shall record the objection and return the ticket to an earlier review or treatment step as applicable. | Lets users challenge a clearance claim when standing water remains after another downpour, closing the accountability loop. |

### Module 5 — Identity and personal preferences

| ID | Functional requirement | Contribution to 13.3 / UM problem |
| --- | --- | --- |
| **FR5.1 Control account access** | The app shall require acceptance of the notice and privacy policy before entry. School accounts shall be restricted to `@siswa.um.edu.my` and `@um.edu.my`. Password sign-in, Google sign-in and a demo account shall be offered. If Google OAuth is unconfigured, the demo selector shall be shown for Google sign-in. | Restricts the community to UM students and staff and makes the privacy basis clear before any report is created. |
| **FR5.2 Personalise the commute** | The app shall let users change their nickname, avatar, campus zone and preferred route type. The profile shall be retained locally and the saved route preference used unless overridden in the planner. | A student walking the same daily route can reuse a preference for covered paths, reducing repeated setup during rain. |
| **FR5.3 Choose reporting settings** | The app shall let users select English or Chinese, Auto / local / cloud analysis, real GPS or demo positioning, 50 m / 500 m / 1 km precision, and leaderboard anonymity. Selections shall persist across an app restart. | Gives commuters control over how observations are shared, how much location detail is stored and whether connectivity is needed. |

---

## 4. Non-functional requirements

The brief allows **up to two** NFRs; the project defines exactly two, both justified by the UM context.

### NFR-1 — Performance and offline operation

**Requirement.** Local recognition shall complete end-to-end within 5 s; cold start and first usable map frame within 3 s; a cloud call shall be governed by a single end-to-end deadline of ≤20 s and then fall back to the local engine with a visible reason; in airplane mode the app shall still predict campus paths and recognise photos locally.

**Why it matters at UM.** A student checking an exposed walkway needs an answer before leaving, often at the worst time for campus Wi-Fi or cellular connectivity. A slow or hanging cloud call during heavy rain is therefore a failure of the core use case. Offline fallback and a hard deadline keep the app dependable in poor connectivity.

**How it is verified.** Ten consecutive observations per timing series on one isolated emulator (median and nearest-rank P95); ten staged slow-response trials; airplane-mode checks of prediction, routing and local classification. Details and raw CSVs: [Non-Functional-Testing.md](Non-Functional-Testing.md).

**Current result (v2.1).** Cold start median 0.850 s / P95 0.865 s; first Forecast frame 2.387 s / 2.682 s; local recognition 0.758 s / 0.866 s; connection failure fallback 8.034 s / 8.069 s; silent receiver 12.030 s / 12.070 s; staged late response **10/10 within 20 s** (median 19.506 s, max 19.517 s, all `timeout` → local fallback). After an earlier online map load, airplane mode still produced ten segments, routes and local classification; first-ever uncached offline tile availability is not verified. **Status: passed on the measured checks.**

### NFR-2 — Privacy and explicit consent

**Requirement.** With cloud AI disabled there shall be zero image uploads; when enabled, uploaded images shall be compressed to a long edge of ≤1280 px and contain no personal identifiers; selecting 50 m / 500 m / 1 km precision shall apply that grid to coordinates before storage; map/weather requests shall use only fixed UM campus coordinates; every login path shall require explicit acceptance of the notice and privacy policy.

**Why it matters at UM.** Reporters photograph routes near residences and teaching buildings. Photos and precise locations can reveal where a person lives or studies. A campus safety app must collect the minimum needed, be explicit about consent, and protect the community's trust; Malaysian personal-data protection principles also favour limitation of purpose and minimisation (Personal Data Protection Act 2010, Act 709).

**How it is verified.** Local-mode traffic capture (UID counters + emulator PCAP) over ten classifications; decoding ten uploaded fixtures to inspect dimensions, EXIF and identifiers; coordinate-snap integration test; runtime-permission and consent-gate checks; anonymous leaderboard checks. Details: [Non-Functional-Testing.md](Non-Functional-Testing.md).

**Current result (v2.1).** Local mode: ten classifications, **0 image POSTs** and zero additional bytes from the app UID; Auto mode: ten decoded 540 × 720 JPEGs (<1280 px), no EXIF and no identifier matches; location snap measured shifts 50 m → 10.1 m, 500 m → 188.4 m, 1 km → 206.7 m; camera/location permission behaviours passed; Google and demo consent gates verified in UI (password login and registration consent guards are code-reviewed only); anonymous leaderboard passed. **Status: passed for the tested paths; the report should state the scope limits above.**

---

## 5. Requirement traceability summary

| Module | FR IDs | Main implementation (under `UM-RainPath/app/src/main/java/com/umrainpath/app/`) | Verification evidence |
| --- | --- | --- | --- |
| 1. Weather & routing | FR1.1–FR1.3 | `ui/screens/MapScreen.kt`, `data/WeatherService.kt`, `data/PassabilityEngine.kt`, `data/OsmRoadService.kt`, `data/UmOsmWaypoints.kt` | `PassabilityEngineTest.kt`; NFR-1 timing and airplane-mode checks; 9-user UI review §3.2 |
| 2. Photo & reporting (AI) | FR2.1–FR2.3 | `ui/screens/DetectScreen.kt`, `ui/AppViewModel.kt`, `ai/AutoClassifier.kt`, `ai/OnDeviceClassifier.kt`, `ai/CloudClassifier.kt`, `data/ReportFlow.kt` | `ReportingRulesTest.kt`, `CloudDeadlineTest.kt`, `AiPerfEvaluationTest`; [AI-Performance.md](AI-Performance.md); NFR-1 fallback; NFR-2 upload checks |
| 3. Map & assignment | FR3.1–FR3.3 | `ui/screens/MapScreen.kt`, `data/MarkerService.kt`, `data/Campus.kt`, `data/TicketService.kt` | `MarkerAndCampusTest.kt`, `ReportingRulesTest.kt`; 9-user UI review §3.2 |
| 4. Community & clearance | FR4.1–FR4.3 | `ui/screens/RankScreen.kt`, `ui/screens/DetailScreens.kt`, `data/TicketService.kt`, `ui/AppViewModel.kt` | `BugFixesTest.kt`, `TicketService`/`ReportFlow` unit tests; 9-user UI review §3.2 (FR4.3 via code/doc review) |
| 5. Identity & preferences | FR5.1–FR5.3 | `ui/screens/AuthScreen.kt`, `data/GoogleAuthHelper.kt`, `ui/screens/ProfileScreen.kt`, `data/Settings.kt` | `BugFixesTest.kt`; `PersistenceMappingTest.kt`; NFR-2 permission/consent/anonymity checks |

---

## 6. Compliance checklist against the course brief

| Brief requirement | Status |
| --- | --- |
| At least five modules | 5 modules |
| Three detailed functional requirements per module | 3 per module, 15 total |
| AI feature covered by at least one module or a clearly identified set of requirements | Module 2 (FR2.1–FR2.3) is the identified AI module |
| Up to two NFRs with justification | NFR-1 and NFR-2 only, each justified for the UM context |
| Each FR/ NFR contributes to the selected SDG target | Contribution column in §3; SDG alignment in §2 |
| Requirements traceable to implementation and tests | §5 traceability table; details in [Design-Document.md](Design-Document.md) and [Implementation-and-Testing-Evidence.md](Implementation-and-Testing-Evidence.md) |
