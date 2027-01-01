# Real Google sign-in check on TD Tech M40 (1 January 2027)

## Build under test

- Local Google-enabled debug APK: **66,326,508 bytes**, SHA-256
  `4B5932578B27310D78C00CE8B9B18CBBD61389C6708B271A334F5482FACA58C7`.
- Embedded `GOOGLE_WEB_CLIENT_ID` (Google Cloud project `MAD2007`, Web client
  `UM RainPath Web Client`; Android client `UM RainPath Android (debug)` with package
  `com.umrainpath.app` and debug SHA-1 registered; test user added).
- Device: **TD Tech M40** (`EVER521B05000991`), model `TDT-MA01`, Android 10 (API 29).
  Installed with `adb install -r` over the previous debug build (app data preserved).

## What was exercised

1. Phone was connected with USB debugging enabled/authorized; `adb devices -l` reported
   `EVER521B05000991 device product:TDT-MA01 model:TDT_MA01 device:TDTMA-M`.
2. The previous developer "wait for debugger" selection was cleared (`adb shell am clear-debug-app`)
   because the first launch hung on "Waiting For Debugger"; after that the app cold-launched normally
   (`am start -W`: COLD, `TotalTime: 1906 ms`).
3. Signed out from the existing demo session (Me → scroll → Sign out); the Auth screen showed the
   white **Sign in with Google** button (screenshot `01-auth-screen-google-button.png`).
4. Ticked the notice/privacy consent checkbox, then tapped **Sign in with Google**.
5. The app did **not** show the old demo-fallback account picker. It displayed a real-path error:

   > Google sign-in failed — check network and OAuth SHA-1 setup (getCredentialAsync no provider
   > dependencies found - please ensure the desired provider dependencies are added)

   Screenshot: `02-google-signin-no-gms-error.png`.

## Root cause observed on this handset

- `pm list packages | grep -i -E 'gms|vending|gsf|google' | wc -l` returned **0** — the TD Tech M40
  has no Google Play Services, Google Services Framework, Play Store or other Google packages
  installed. `dumpsys credential` also reported `Can't find service: credential` (expected on
  Android 10).
- Logcat at the moment of tapping the button repeatedly logged:

  ```
  01-01 01:05:21.414 22711 22711 W GooglePlayServicesUtil: com.umrainpath.app requires the Google Play Store, but it is missing.
  01-01 01:05:39.197 22711 22711 W GooglePlayServicesUtil: com.umrainpath.app requires the Google Play Store, but it is missing.
  ```

  See `device-evidence.txt`.

This is **not** an OAuth Client ID / SHA-1 mismatch and not the old "demo fallback" path: the app
now invokes Credential Manager with the real Web Client ID, but this handset lacks the Google Play
Services credential provider that `androidx.credentials:credentials-play-services-auth` requires,
so `getCredentialAsync` fails with `no provider dependencies found`. The phone was also in
airplane/offline state during the check; however the missing Google packages are determinative — the
provider cannot work on this device without installing GMS (not attempted).

## What this means for the submission

- **Real Google sign-in remains unverified end-to-end.** The OAuth brand, Web client, Android client
  (package + debug SHA-1) and test user are configured correctly on Google Cloud, and the local APK
  embeds the Web Client ID, but a successful Google ID token / `@siswa.um.edu.my` login was not
  obtained.
- To complete it, test on a **GMS-enabled device** (or the emulator image with Google Play) that has
  a Google account signed in, install this local APK and tap Sign in with Google; the user must
  enter their own Google credentials at the Google prompt. A handset without Google Play Services
  cannot complete this flow.
- Do not claim a successful real Google login from this run. The published GitHub Release `v2.1`
  APK is still the older demo-fallback build (it has no embedded Web Client ID).
