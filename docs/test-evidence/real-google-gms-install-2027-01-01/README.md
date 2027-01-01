# Google sign-in after installing GMS on the TD Tech M40 (1 January 2027, ~01:35–01:42 +08)

Device `EVER521B05000991` — TD Tech M40 `TDT-MA01`, Android 10 (API 29), arm64-v8a, EMUI 12.0.0 (`TDT-MA01 12.0.0.183(C00E175R2P10)`), no Google packages pre-installed. App: local Google-enabled rebuild `com.umrainpath.app` 2.1-demo (66,326,508 bytes, SHA-256 `4B5932…58C7`, Web Client ID embedded).

## What was tried

1. **microG Huawei edition** (`v0.3.19.252432-hw`, `com.google.android.gms-252432038-hw.apk`, SHA-256 `f5f49b94…8155f4`; `com.android.vending-85222538-hw.apk`) was installed and the app's Google button tapped. Result: unchanged failure `getCredentialAsync no provider dependencies found`; logcat `W GooglePlayServicesUtil: com.umrainpath.app requires Google Play services, but their signature is invalid.` (`00-microg-signature-invalid.png`). Both microG packages were then uninstalled.
2. **Official Google packages** (from Aptoide store `appupdaterx`, signed by Google Inc.) were downloaded and installed with `adb install -r` → `Success`:
   - `com.google.android.gms` **26.43.30 (100400-1006944126)**, versionCode 264330013, minSdk 28, targetSdk 37 — 278,405,437 bytes, MD5 `4619e2777f56de796d9ae2cc43af7bf5`, SHA-256 `398066ca0fc5d1049bbf68b22c0e16354e1870db41d459e846d1ae91756e2826`, firstInstallTime 2027-01-01 01:38:28.
   - `com.android.vending` **52.9.21-24 [0] [PR] 968642861**, versionCode 85292100 — 106,020,565 bytes, MD5 `37934eedbb35fa4737fcfb1f70c4fc93`, SHA-256 `444e41ee8ef6ec8c55815087c51c28e516ea32f93d856f8bdd0025bb6fc36bc2`, firstInstallTime 2027-01-01 01:38:58.
   - No GSF package was installed (`com.google.android.gsf` not available from the same source).
3. App relaunched (`am start -W` COLD TotalTime 1865 ms), consent ticked, **Sign in with Google** tapped. The screen now shows the Auth screen with red text:

   > **No Google account available on this device (ensure Google Play Services is signed in)**

   (`01-google-signin-no-account.png`). The previous `no provider dependencies found` / `signature is invalid` errors are gone — Credential Manager now reaches GMS, but there is no Google account signed in on the device.

## Why it did not go further

- **The phone has no internet.** `dumpsys connectivity` → `Active default network: none`; Wi-Fi is enabled but disconnected from every saved network; mobile data is off; the phone was originally in airplane mode (it was switched off for the test). An `adb reverse` + host HTTP proxy at `127.0.0.1:8888` was set up on the phone but apps without an active network did not use it. The phone's network state was not otherwise changed.
- **Play Store crashes on launch:** `FATAL EXCEPTION: main … Process: com.android.vending … java.lang.RuntimeException: Failed to load configurations for FinskyApp` (`rra.j(PG:1362)`), and `com.google.android.gms/.auth.uiflows.addaccount.AccountIntroActivity` did not come to the foreground. Both are consistent with a partial GMS stack (no GSF) and no network; no further attempt was made to install GSF.

## Status

**Real Google sign-in is still not verified end-to-end.** The app now correctly reaches the Google credential provider with the configured Web Client ID, but completing sign-in requires (a) the phone connected to the internet and (b) a Google account added to GMS on the device, with the user entering their own credentials in the Google prompt. Evidence: screenshots in this folder; package state was checked with `pm list packages`, `dumpsys package`, and logcat.
