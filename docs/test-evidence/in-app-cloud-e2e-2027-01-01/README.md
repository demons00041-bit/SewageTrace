# In-app cloud end-to-end, FR4.3 positive branch and route-preference check (1 January 2027)

Emulator `emulator-5554` (`UmRainPath_AVD`, Android 17 / API 37, `sdk_gphone16k_x86_64`), app `com.umrainpath.app` `2.1-demo` (versionCode 5) — the **local Google-enabled rebuild** (66,326,508 bytes, SHA-256 `4B5932…58C7`; see [Submission-Manifest.md](../../Submission-Manifest.md) §1–§2). Test window 2027-01-01 01:44–02:04 +08.

## 1. In-app cloud call with a real key (gateway mode)

The real 书生·端砚 TokenPlan `sk-…` key stayed on the host only. The app was configured in its normal **Gateway mode**:

- Device token `st:…` (51 chars, issued by the local `gateway/server.js`; masked in every archived screenshot/XML);
- Gateway URL `http://192.168.100.177:8787` (host LAN IP; `10.0.2.2:8787` timed out from the app UID on this emulator image);
- Model `Sage-S2.1-Flash`; engine mode `Auto`.

Host chain used only for this test: App `CloudClassifier` (proxy mode) → `gateway/server.js` → local upstream shim (`_qa_tmp/gateway-run/shim_upstream.py`) → `https://discovery-api.intern-ai.org.cn/v1/chat/completions`. The shim log (no key/token values) is archived as `tokenplan-gateway-shim.log`.

| Step | Result |
|---|---|
| Connection test in app | **“Key accepted. Gateway OK · Sage-S2.1-Flash · quota 48”** (`01_connection_test_ok.png`) |
| Report → P4 demo scene → Capture | Request 37,235 B, content parts `[text, image_url]`, image data URL 34,875 chars, `max_tokens 2000`, `json_object` |
| Provider response | HTTP 200, `response_model Sage-S2.1-Flash`, 319 completion tokens, `finish_reason stop`, **8,828 ms** (inside the app's 12 s read timeout), prediction **index 62 / P3 / confidence low / is_road true** |
| App result screen | Obstruction index **62/100**, **P3 Flooded / difficult**, Confidence **Low**, “Unclear surface hazard” (`02_cloud_result_p3_index62.png`) — differs from the local engine's 86/P4/Medium on the same scene |
| Confirm P3 | Low-confidence gate: “Not filed — Confidence is low, so no maintenance ticket was opened … saved locally …” (`03_low_confidence_not_filed.png`) |
| Room DB | `r-mybv846k-778` and `r-mybv7wfz-92` (two Confirm taps): `engine=cloud`, `index=62`, `level=R3`, `confidence=LOW`, `status=DRAFT`, `ticketId=null`; reports 11, tickets 8 |

## 2. FR4.3 positive branch (`index < 30 && !isNonWater` → `advanceTreatment`)

Ticket `t-demo-6` “Lembah Pantai · storm drain overflow” (KL Flood & Civil Defence Response), 55% “Clearing & repair”, was opened in the Clearance feed and “Re-check with dry-path sample (demo)” was tapped. With the cloud path configured, the re-check went to `Sage-S2.1-Flash`:

- Shim log 01:57:58: 29,019 B request, `[text, image_url]`, HTTP 200, **3,262 ms**, prediction **index 8 / P0 / confidence low / is_road true**.
- App: **“Path looks clear / Index 8 · grade P0 · confidence 33% / Engine: cloud”** (`04_recheck_cloud_clear.png`).
- Room DB: `tickets.t-demo-6` progress **70** (was 55), stage `TREATING`; new `ticket_logs` row `l-t-demo-6-1798739881439-t` (`progressAfter 70`, `textKey log_treating_mid`, actor “Municipal road crew”).

This is the positive `<30` auto-clear branch that the 31 December local run could not reach (the local dry-path sample returned 34).

## 3. Route preference difference

Forecast → **Heavy Rain Test** scenario (32.0 mm/h, 95% rain, Now). Forecast list: 3 passable / 0 caution / 7 avoid (`08_heavy_rain_forecast_list.png`). Route planner opened via **Safe Route**.

**KK5 → TASIK** — the three preferences produce different recommendations:

| Preference | Summary | Recommended segments |
|---|---|---|
| Covered walkways (`06_route_kk5_tasik_covered.png`) | **26 min · 100% covered · worst P3** | KK5 – Faculty of Science Covered Arcade (18 min, P3) → DTC – Faculty of Science Paved Link (8 min, P3) |
| Avoid mud & floods (`05_route_kk5_tasik_avoid_mud.png`) | **21 min · 24% covered · worst P4** | KK12 – KK5 Sheltered Link (5 min, P1) → KK12 – Tasik Varsiti Lowland Road (16 min, P4) |
| Balanced (`07_route_kk5_tasik_balanced.png`) | **21 min · 24% covered · worst P4** | same two segments as Avoid mud & floods |

Other pairs checked under the same scenario showed **no** preference difference: FSKTM → LIBRARY was 19 min / 100% covered / P1 for all three; LIBRARY → ENGINEERING was 11 min / 0% covered / P4 for all three.

## 4. Observations / limitations

- **Cosmetic label mismatch:** the result screen and ticket detail show “Model: deepseek-flash” (and the Report tab shows “Online · deepseek-flash”) because `engineLabel()` / `cloudEngineName` return `Settings.MODEL`, not the gateway model. The request really used `Sage-S2.1-Flash` (shim log). No functional impact observed.
- This run used a **local gateway + shim on the host**; no public gateway is deployed. The APK never held the provider key.
- The emulator's mobile-data interface had to be disabled for the app UID to reach the host (with both `wlan0` and `eth0` up, app sockets to `10.0.2.2:8787` stayed in `SYN_SENT`).
- Only the emulator was used for these three checks; the phone remains offline.

## Files

- `01_connection_test_ok.png/.xml` — Cloud AI credential screen: token masked (dots), gateway URL, model, “Key accepted / Gateway OK · Sage-S2.1-Flash · quota 48”.
- `02_cloud_result_p3_index62.png/.xml` — cloud result for the P4 demo scene: 62 / P3 / Low.
- `03_low_confidence_not_filed.png/.xml` — low-confidence gate after Confirm.
- `04_recheck_cloud_clear.png/.xml` — FR4.3 re-check result: “Path looks clear / Index 8 · grade P0 · confidence 33% / Engine: cloud”.
- `05…07_route_kk5_tasik_*.png/.xml` — route planner for KK5 → TASIK under Avoid mud & floods / Covered walkways / Balanced.
- `08_heavy_rain_forecast_list.png` — forecast list under the Heavy Rain Test scenario.
- `09_confirm_form_after_submit.png` — confirm form with P3 selected after submitting.
- `tokenplan-gateway-shim.log` — redacted upstream shim log (2 text smoke tests + the 2 image requests).
- `db-and-log-evidence.txt` — exact numbers, IDs and DB rows quoted above.
