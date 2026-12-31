# Supplemental UI test record — v2.1-demo

**Date:** 31 December 2026 (Asia/Singapore)  
**Device:** `emulator-5554`, Android 17 (API 37), 1080 × 2424 px, density 420 dpi, font scale 1.0 (unless stated)  
**App:** `UM RainPath-v2.1-demo.apk`, versionName `2.1-demo`, versionCode `5`, package `com.umrainpath.app`, activity `.ui.MainActivity`  
**Method:** Fresh app data (`adb shell pm clear com.umrainpath.app`) for the authentication run; ADB touch input; screenshots (`adb exec-out screencap -p`) and UI hierarchy dumps (`uiautomator dump`) saved in this folder.

---

## 1. FR4.3 — Follow-up photo re-check and dispute path

**Related requirement:** FR4.3 (re-check/report status: follow-up photo result, path only marked clear when the road image scores below 30, dispute must record the objection and return the ticket to an earlier review/treatment stage).

### Steps and observed output

1. Signed in with the synthetic QA account, opened **Community → Clearance feed** and selected the ticket **“Tasik Varsiti low path”** (ticket id shown in detail: `t-my8fnxnu`).
   - Before the test the ticket was at **0% / Reported**, with 2 maintenance log entries.
   - Evidence: [`fr4-3-01-ticket-actions.png`](fr4-3-01-ticket-actions.png), [`fr4-3-01-ticket-actions.xml`](fr4-3-01-ticket-actions.xml) (scrolled to the “My verification / Re-check path with a fresh photo” section).
2. Tapped **“Re-check with dry-path sample (demo)”** (the built-in dry-path sample; no real camera photo was used).
   - Observed result card: **“Still muddy / wet”**, **Index 34 · grade P2 · confidence 66%**, **Engine: local**.
   - The path was **not** marked clear; the ticket progress stayed at **0%** (it was still in the Reported phase before the dispute test).
   - Evidence: [`fr4-3-02-recheck-result.png`](fr4-3-02-recheck-result.png), [`fr4-3-02-recheck-result.xml`](fr4-3-02-recheck-result.xml).
3. Tapped **“Still muddy / dispute”**.
   - Dialog title: **“Report path still obstructed”**; optional note field labelled “Your on-site update (optional)”; buttons **Cancel / Submit**.
   - Entered note: `Puddle still present after rain`; submitted.
   - Evidence: [`fr4-3-03-dispute-dialog.png`](fr4-3-03-dispute-dialog.png), [`fr4-3-03-dispute-dialog.xml`](fr4-3-03-dispute-dialog.xml) (dialog before note entry).
4. After Submit, the ticket detail refreshed automatically:
   - Progress changed to **12%**; the stage list showed **Site inspection** as the current stage.
   - Maintenance log count increased from 2 to **3 entries**.
   - New log entry: author **“Me (objection)” / Commuter**, text **“Student feedback: Puddle till present after rain. Ticket returned to “Site inspection” for re-inspection.”**, timestamp shown as `2026-12-31 13:58 · Site inspection`.
   - Evidence: [`fr4-3-04-dispute-result.png`](fr4-3-04-dispute-result.png), [`fr4-3-04-dispute-result.xml`](fr4-3-04-dispute-result.xml).

### Result

**Pass for the exercised branches.** The follow-up demo photo produced a visible local result, did **not** mark the path clear at index 34 (P2, not below the <30 clear threshold), and the dispute recorded the objection with the named log entry and returned the ticket to an earlier stage (**Site inspection**), with progress decreasing to 12%.

**Scope note:** The positive branch “photo scores below 30 → automatically advance/clear” was not exercised in this session because the built-in dry-path demo returned index 34. The result is therefore evidence for “does not clear when not below 30” and for the dispute return, not a full positive-path verification.

---

## 2. Password registration / login and consent gate

**Related requirement:** NFR-2 consent before account entry; FR5 identity flow. This closes the earlier gap where only Google/demo paths had UI screenshots and password paths were code-review only.

### Steps and observed output

1. Reset app data (`pm clear com.umrainpath.app`) and launched the app; fresh **Sign in** screen appeared with the consent CheckBox `check=false`.
   - Evidence: [`auth-01-fresh-login.png`](auth-01-fresh-login.png), [`auth-01-fresh-login.xml`](auth-01-fresh-login.xml).
2. Switched to **Sign up**, filled:
   - UM email: `qa.rainpath@siswa.um.edu.my`
   - Password: `RainTest2026` (shown masked)
   - Nickname: `QATester`
   - City / Campus area: default `Kuala Lumpur`
   and left the consent box unchecked. Tapped **Register and continue**.
   - Observed inline error: **“Please accept the notice before continuing”**; account was not created.
   - Evidence: [`auth-02-signup-consent-blocked.png`](auth-02-signup-consent-blocked.png), [`auth-02-signup-consent-blocked.xml`](auth-02-signup-consent-blocked.xml).
3. Checked the consent box (`check=true`) and tapped **Register and continue** again.
   - Onboarding to the Home map succeeded; profile showed nickname **QATester** and email `qa.rainpath@siswa.um.edu.my`.
   - Evidence: [`auth-03-signup-success-home.png`](auth-03-signup-success-home.png).
4. On **Me**, scrolled to the bottom and tapped **Sign out**; the Sign in screen returned with fields empty and consent unchecked.
5. Entered the registered email and password, left consent unchecked, tapped **Sign in**.
   - Observed inline error: **“Please accept the notice before continuing”**; stayed on Auth screen.
   - Evidence: [`auth-04-password-consent-blocked.png`](auth-04-password-consent-blocked.png), [`auth-04-password-consent-blocked.xml`](auth-04-password-consent-blocked.xml).
6. Checked the consent box and tapped **Sign in**.
   - Sign-in succeeded: Home map loaded with the signed-in account; weather and road list were present.
   - Evidence: [`auth-05-password-signin-success.png`](auth-05-password-signin-success.png), [`auth-05-password-signin-success.xml`](auth-05-password-signin-success.xml).

### Result

**Pass functionally.** Both password registration and password sign-in are blocked with a clear inline consent message while the notice is unchecked, and both complete after consent is checked. This replaces the earlier “partially verified / code review only” status for these two paths.

### Observation found during this test (reported in the accessibility record)

On the default light system theme, the always-dark AuthScreen card renders the default `OutlinedTextField` text in the light theme's dark `onSurface` colour (`#0B1A20`) on the dark card (`#11212A`). The typed email and password dots are visibly almost unreadable in `auth-04-password-consent-blocked.png`; computed contrast is **1.08:1**. This is a UI/accessibility defect, not an authentication logic failure; see [Accessibility-Test-Record.md](../accessibility/Accessibility-Test-Record.md).

---

## Evidence files in this folder

| File | Description |
| --- | --- |
| `fr4-3-01-ticket-actions.png/.xml` | Ticket detail scrolled to verification actions |
| `fr4-3-02-recheck-result.png/.xml` | Dry-path demo result: index 34, P2, 66%, local |
| `fr4-3-03-dispute-dialog.png/.xml` | “Report path still obstructed” dialog |
| `fr4-3-04-dispute-result.png/.xml` | Ticket after dispute: 12%, Site inspection, 3 log entries, objection text |
| `auth-01-fresh-login.png/.xml` | Fresh Sign in screen, consent unchecked |
| `auth-02-signup-consent-blocked.png/.xml` | Sign-up blocked without consent |
| `auth-03-signup-success-home.png` | Home after successful registration |
| `auth-04-password-consent-blocked.png/.xml` | Password sign-in blocked without consent (also shows low-contrast input text) |
| `auth-05-password-signin-success.png/.xml` | Home after successful password sign-in |
