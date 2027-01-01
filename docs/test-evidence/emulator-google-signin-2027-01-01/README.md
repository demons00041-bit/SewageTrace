# Real Google sign-in on the emulator (UM RainPath, 1 January 2027)

This folder records the first **successful end-to-end "Sign in with Google"** in UM RainPath: the app's own button → Android Credential Manager (`GetSignInWithGoogleOption`) → Google Play services account chooser → Google consent → ID token returned to the app → app session and user row created from the Google profile.

It was done on the headless emulator `emulator-5554` (`UmRainPath_AVD`), not on the TD Tech M40. The phone was abandoned for this test by the user after its GMS attempts (see `../real-google-gms-install-2027-01-01/README.md` and the later GMS-Setup attempt described in `../Submission-Manifest.md` §3.5).

## 1. Environment

| Item | Value |
|---|---|
| Device | `emulator-5554`, `sdk_gphone16k_x86_64`, Android 17 / API 37, 1080×2424 |
| Fingerprint | `google/sdk_gphone16k_x86_64/emu64xa16k:17/CP41.260831.007/16416850:user/dev-keys` |
| Google packages | `com.google.android.gms` 26.49.34 (260800-1044288524), `com.android.vending` 55.1.15-34, `com.google.android.gsf` (image built-ins) |
| Network | emulator Wi-Fi `AndroidWifi`, `wlan0` 10.0.2.16; `ping accounts.google.com` OK; `Active default network: 100` |
| App | `com.umrainpath.app` `2.1-demo` (versionCode 5), local Google-enabled rebuild (see §3) |
| Google account added to the emulator | `25057798@siswa.um.edu.my` (display name `Jun Jiang`), account type `com.google` |

The Google account was added to the emulator through Play Store → **Sign in** → Google sign-in WebView (email + password + the user's 2FA approval on their Xiaomi 13 Ultra + "I agree" to the Google Terms). The user supplied the credentials and completed the 2FA prompt. The account list afterwards: `Accounts: 1 — Account {name=25057798@siswa.um.edu.my, type=com.google}`.

The address typed by the user in chat (`25057798@siswa365.um.edu.my`) was rejected by Google with **"Couldn't find this account"**; the real account is `25057798@siswa.um.edu.my`, which is also the test user configured in the OAuth consent screen and the account used in the Edge Google Cloud console.

## 2. Why the first attempt failed — signing keystore mismatch

The first Google sign-in attempt on the emulator (with the 66,326,508-byte rebuild from 00:53) showed the real Credential Manager chooser and then failed. GMS logs:

```text
W/Auth.Api.Credentials( 4030): [AccountReauth_flowRunner] Flow failed. [CONTEXT service_id=68 ]
W/Auth.Api.Credentials( 4030): dckc: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE].
W/Auth.Api.Credentials( 4030): [GoogleSignIn_flowRunner] Flow failed. [CONTEXT service_id=68 ]
W/Auth.Api.Credentials( 4030): dckc: [16] Account reauth failed.
```

Root cause: the APK was signed by a different debug keystore than the one registered in the Google Cloud Android OAuth client.

| Keystore | SHA-1 | Used by |
|---|---|---|
| `C:\Users\50439\.android\debug.keystore` (default user debug keystore) | `DA:5F:D1:B9:C0:0D:0F:68:7D:67:A0:45:A3:1D:E4:04:2F:0B:A3:CC` | the Android OAuth client `UM RainPath Android (debug)` created in project `MAD2007` |
| `_qa_tmp\android-home\debug.keystore` (auto-generated because the build sets `ANDROID_USER_HOME` to a D-drive folder) | `7A:14:87:FA:AA:BF:F4:BD:15:54:F9:4F:E9:7F:CC:44:04:8C:07:B0` | the 00:53 rebuild `4B5932…58C7` (66,326,508 bytes) → **not registered** |

The old build's signer SHA-1 was read with `apksigner verify --print-certs`. The mismatch is why GMS returned `UNREGISTERED_ON_API_CONSOLE`.

## 3. Fix and final rebuild

1. Copied the default debug keystore (`C:\Users\50439\.android\debug.keystore`, read-only from C:) over `_qa_tmp\android-home\debug.keystore` (D: workspace) so Gradle's debug signing uses the registered certificate.
2. Rebuilt with `gradlew.bat -p <inner project> --offline assembleDebug --console=plain` (JDK 25 `D:\Java`, `ANDROID_HOME=D:\Android\Sdk`, `ANDROID_USER_HOME=_qa_tmp\android-home`, `GRADLE_USER_HOME=...\UM RainPath\gradle-home`) → `BUILD SUCCESSFUL in 38s`.
3. New local rebuild (not committed, not uploaded to GitHub Release):

| Property | Value |
|---|---|
| Path | `UM-RainPath/UM-RainPath/app/build/outputs/apk/debug/app-debug.apk` |
| Size | 65,017,735 bytes |
| SHA-256 | `2125E80C21C1067FE6FCCA0B0CA0B7B1F6B9FD6E365C97C155CFD7379442A96C` |
| Signer SHA-1 | `da5fd1b9c00d0f687d67a045a31de4042f0ba3cc` (`CN=Android Debug`) — matches the registered Android OAuth client |
| Signer SHA-256 | `9571aa42f5d46f5f7b1cb007169f7c8cd42fa58471aee6b40a8563e0f036facf` |
| Web Client ID | `501987040098-qlgfuhgsqahs3snqe8ndk21rgte36ah2.apps.googleusercontent.com` present in `resources.arsc` |

4. `adb uninstall com.umrainpath.app` then `adb install app-debug.apk` on `emulator-5554` → `Success` (`firstInstallTime=2026-12-31 19:12:05` UTC).

## 4. Test steps and result (emulator, 1 Jan 2027 ~03:14–03:20 SGT / 19:14–19:20 UTC)

1. Launched `com.umrainpath.app/.ui.MainActivity`. Cold start on the software-rendered emulator was slow (splash ~40 s, one "isn't responding" dialog answered with **Wait**). Auth screen reached: `01_auth_screen.png`.
2. Ticked **"I have read and accept the notice and privacy policy"** (CheckBox `checked="true"` verified in the UI dump).
3. Tapped **Sign in with Google**. The app went through the real Credential Manager path (`realGoogleReady == true`, no demo dialog):
   - `CredentialManager: starting executeGetCredential with callingPackage: com.umrainpath.app`
   - `Option of type: com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL meets all filteringconditions`
   - GMS `GoogleSignInActivity` showed **"Choose an account to continue to UM RainPath"** with `Jun Jiang / 25057798@siswa.um.edu.my` → `02_google_account_chooser.png/.xml`.
4. Selected the account → Google consent **"Allow Google to sign you in to UM RainPath"** (`25057798@siswa.um.edu.my`; "Google will share your name, email address, and profile picture with UM RainPath") → `03_google_consent.png`.
5. Tapped **Agree and share**. GMS logs: `[AccountReauth_flowRunner] Flow completed.` (19:17:45), `[GoogleSignIn_flowRunner] Flow completed.` (19:19:06), `CredManProvService(20437): GetCredentialResponse returned from framework` (19:19:06.995). The app returned to the foreground and signed in:
   - Home screen `UM 24.5°C · Live · 1m sync · 0.1 mm/h · 30% rain · Synced 19:19:18`, 6 passable / 4 caution / 0 avoid, Road Forecast (10) → `04_home_after_google_signin.png`.
   - Me tab: **Jun Jiang** · `FSKTM · 25057798@siswa.um.edu.my` → `05_me_profile_jun_jiang.png/.xml`.
   - Session prefs `umrainpath_demo_v2.xml`: `<string name="session">u-myby6hx6</string>`.
   - Room `users` row: `('u-myby6hx6', 'Jun Jiang', 0, '25057798@siswa.um.edu.my', 'FSKTM', 'covered', 1798744747579)` — `isDemoUser=0`, `studentEmail=25057798@siswa.um.edu.my`.
6. The Me tab still shows the app's own badge text `UM verified (demo)` (the app labels this verification tier "demo"); the account itself came from the real Google sign-in. The fresh install also shows the optional "Set up online AI" banner (no gateway token configured after reinstall).

## 5. Files

| File | What it is |
|---|---|
| `01_auth_screen.png` | Auth screen on the rebuilt APK before signing in |
| `02_google_account_chooser.png` / `.xml` | GMS "Choose an account to continue to UM RainPath" sheet (Jun Jiang, 25057798@siswa.um.edu.my) |
| `03_google_consent.png` | Google consent "Allow Google to sign you in to UM RainPath" |
| `04_home_after_google_signin.png` | Home (Forecast) after the ID token was returned and the session created |
| `05_me_profile_jun_jiang.png` / `.xml` | Me tab showing Jun Jiang / 25057798@siswa.um.edu.my |
| `device-evidence.txt` | Emulator props, account list, installed app info, session prefs, users-table row, CredentialManager/Auth logcat extract |

## 6. Scope notes

- Verified: real Google sign-in (Credential Manager `GetSignInWithGoogleOption`, Web server client ID) on the emulator with the rebuilt debug APK; the app creates a non-demo user from the Google profile (`isDemoUser=0`).
- Not verified: the same on the TD Tech M40 (no GMS; the phone was abandoned for this test), and the published GitHub Release APK (still the demo-fallback build with no Web Client ID).
- The emulator run is slow (software rendering); timings here are not performance measurements.
- No passwords, API keys or client secrets are stored in this folder. The account password used during the test was supplied by the user in chat and is not recorded here.
