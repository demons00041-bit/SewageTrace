# UM RainPath functional requirements

**WIA2007 · Android 2.0-demo · Source revision `60a8d83`**

UM students and staff use RainPath to choose a route in wet weather, report obstructions and follow up on clearance. These 15 requirements describe observable behaviour in the five modules of the [project overview](../README.md). The [emulator checks](Non-Functional-Testing.md) cover performance, offline use, privacy and consent.

## 1. Weather, passability and routing

| ID | Functional requirement | What the app must do | Why it matters at UM |
| --- | --- | --- | --- |
| FR1.1 | Select a forecast | Show current, +1 h and +3 h conditions. While the Forecast screen is live, request updates every minute. Selecting a simulated weather scenario must pause live updates until the user returns to Live. | A student can compare leaving now with waiting until the next lecture and can still explore a storm scenario without a live feed. |
| FR1.2 | Grade campus paths | For each of the ten segments, combine weather (40%), nearby reports (35%) and segment risk (25%). Show the 0–100 score and P0–P4 grade. Exclude drafts, rejected reports and reports older than 72 hours. | An exposed low point near KK12 and a covered link can receive different grades in the same rain. |
| FR1.3 | Compare walking routes | Given two different campus zones, let the user choose covered walkways, avoidance of mud and floods, or a balanced route. List the recommended segments, walk time, covered percentage and worst grade, and let the user highlight the route. | A commuter can see what extra walking time buys in shelter or reduced exposure. |

See [MapScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/MapScreen.kt), [WeatherService.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/WeatherService.kt), [PassabilityEngine.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/PassabilityEngine.kt).

## 2. Photo assessment and reporting

| ID | Functional requirement | What the app must do | Why it matters at UM |
| --- | --- | --- | --- |
| FR2.1 | Assess a road photo | Accept a camera photo or gallery image. Identify demonstration scenes separately. Return an obstruction score, grade, confidence and supporting observations. In Auto mode, explain any fallback to the local engine. | A reporter can check what the app inferred before acting on a wet-weather alert. |
| FR2.2 | Confirm the severity | Accept a note of up to 500 characters. Require a manual grade before submission and use the more severe of the manual and AI grades. Block low-confidence or non-road results from creating tickets. | A person on site can flag a submerged kerb the image missed without accidentally downgrading a severe alert. |
| FR2.3 | Decide whether to open a ticket | Keep P0 and P1 reports as drafts. Keep higher grades local when automatic reporting is off. For eligible P2–P4 reports, reject a repeat by the same user within 200 m and 24 hours and enforce the five-report limit over a rolling day. Link an accepted report to its ticket. | A class change can generate many sightings of the same puddle. The checks limit repeat work for maintenance staff. |

See [DetectScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/DetectScreen.kt), [AppViewModel.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/AppViewModel.kt), [AutoClassifier.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ai/AutoClassifier.kt), [ReportFlow.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/ReportFlow.kt).

## 3. Campus map and incident assignment

| ID | Functional requirement | What the app must do | Why it matters at UM |
| --- | --- | --- | --- |
| FR3.1 | Find hazards and facilities | Filter reported points by grade and facilities by category. Selecting a point must open its details. Opening a report on the map must bring its marker into view even if a previous grade filter excluded it. | A student can locate a reported blockage and find a nearby shelter or shuttle stop. |
| FR3.2 | Manage a map marker | A long press must let the user save a photo-free draft with a name, grade and note. Only the owner may edit it. Once a ticket links to the marker, prevent moving or deleting it. | A user can mark a flooded path without taking a photo, while maintenance staff retain the location attached to a ticket. |
| FR3.3 | Assign and escalate incidents | Within the 1.4 km campus boundary, assign the nearest available campus unit. Refer a campus P4 ticket externally as well. Escalate a campus incident when three distinct reporters corroborate it within 300 m and 72 hours. Route off-campus cases to an external agency. | Multiple witnesses or a blocked path can warrant additional help while the campus unit remains responsible. |

See [MapScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/MapScreen.kt), [MarkerService.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/MarkerService.kt), [Campus.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/Campus.kt), [TicketService.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/TicketService.kt). The demo simulates agency assignments locally. It does not dispatch real staff.

## 4. Community and clearance tracking

| ID | Functional requirement | What the app must do | Why it matters at UM |
| --- | --- | --- | --- |
| FR4.1 | Rank contributions | Offer UM Campus and All Zones views for 7 days, 30 days or all time. Count eligible P2+ reports, excluding drafts, rejected reports and repeat sightings by the same person within 1 km and 24 hours. Mask anonymous names and avatars. | The board rewards distinct observations without requiring a public identity. Its scoring radius differs from the ticket rule in FR2.3. |
| FR4.2 | Follow a ticket | Let the reporter open a ticket and inspect the assigned unit, current stage, progress and dated history across the eight stages from submission to closure. | A commuter can distinguish a report that has merely been filed from one that crews have checked. |
| FR4.3 | Recheck or dispute clearance | Show the result of a follow-up photo. Mark the path clear only for a road image scoring below 30. A dispute must record the objection and return the ticket to an earlier review or treatment step as applicable. | A user can challenge a clearance claim when standing water remains after another downpour. |

See [RankScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/RankScreen.kt), [DetailScreens.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/DetailScreens.kt), [TicketService.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/TicketService.kt), [AppViewModel.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/AppViewModel.kt).

## 5. Identity and personal preferences

| ID | Functional requirement | What the app must do | Why it matters at UM |
| --- | --- | --- | --- |
| FR5.1 | Control account access | Require acceptance of the notice and privacy policy before entry. Restrict school accounts to `@siswa.um.edu.my` and `@um.edu.my`. Offer password and Google sign-in plus a demo account. If Google OAuth is unconfigured, show the demo selector for Google sign-in. | Students and staff can identify the sign-in path available on a classroom device and review the notice before entry. |
| FR5.2 | Personalise the commute | Let users change their nickname, avatar, campus zone and preferred route type. Retain the profile locally and use the saved route preference unless the user overrides it in the planner. | A student who routinely walks from a residence to class can reuse a preference for covered paths. |
| FR5.3 | Choose reporting settings | Let users select English or Chinese, Auto, local or cloud analysis, real GPS or demo positioning, 50 m, 500 m or 1 km precision, and leaderboard anonymity. Retain selections across an app restart. | Commuters can choose how to share observations and whether to rely on connectivity. The precision selector alone does not establish coordinate rounding. |

See [AuthScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/AuthScreen.kt), [GoogleAuthHelper.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/GoogleAuthHelper.kt), [ProfileScreen.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/screens/ProfileScreen.kt), [Settings.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/data/Settings.kt), [AppViewModel.kt](../SewageTrace/app/src/main/java/com/sewagetrace/app/ui/AppViewModel.kt).
