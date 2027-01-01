# Android instrumentation test run — 1 January 2027

These are the previously unexecuted `androidTest` classes from the project, run against the local
Google-enabled debug APK (`2.1-demo`, versionCode 5; 66,326,508 bytes, SHA-256
`4B5932578B27310D78C00CE8B9B18CBBD61389C6708B271A334F5482FACA58C7`) and its fresh
`app-debug-androidTest.apk` (6,535,690 bytes).

## Environment

- Headless emulator `emulator-5554`, AVD `UmRainPath_AVD`, build
  `google/sdk_gphone16k_x86_64/emu64xa16k:17/CP41.260831.007/16416850:user/dev-keys`,
  Android 17 / API 37, model `sdk_gphone16k_x86_64` (see `emulator-device.txt`).
- Both APKs installed with `adb -s emulator-5554 install -r` → `Success` each.
- Runner: `com.umrainpath.app.test/androidx.test.runner.AndroidJUnitRunner`.
- Logs are the raw `am instrument -w -r` stdout captured by `Tee-Object`.

## Results

| Class | Tests | Result | Evidence |
| --- | ---: | --- | --- |
| `AiPerfEvaluationTest` | 1 | OK (1 test), 0.571 s | `ai_perf_instrumentation.log` |
| `Nfr2PrecisionTest` | 2 | OK (2 tests), 0.059 s | `nfr2_precision_instrumentation.log` |
| `Nfr1DeadlineTest` | 2 | OK (2 tests), 238.548 s (10 slow trials) | `nfr1_deadline_instrumentation.log` |
| **Total** | **5** | **5 passed, 0 failed** | |

### AI performance (`AiPerfEvaluationTest`)

The test bundled all 36 evaluation photos and ran the real on-device rule engine
(`rain-rule-2.0.0`) twice per image (warm-up then measured). Pulled outputs:

- `ai_perf_log.csv` — 36 data rows + header (5,746 bytes).
- `ai_perf_summary.json` — `samples=36`, `passed_strict=5` (5/36 = 13.9% under the pre-registered
  strict outcome rule), with the confusion matrix reproduced in the JSON.
- This matches the earlier local-engine result reported in `docs/AI-Performance.md`; the test has
  no accuracy threshold, only that 36 rows are produced.

### Location precision (`Nfr2PrecisionTest`)

Both tests passed (`storedCoordinates_snappedBySelectedPrecision`,
`reportSubmit_usesCoarseCoordinates_and_dedupeStillWorks`). Pulled `precision_test.csv`:

| Precision | Input (lat, lon) | Stored (lat, lon) | Shift |
| ---: | --- | --- | ---: |
| 50 m | 3.1209, 101.6538 | 3.1209575997125403, 101.65386989327436 | 10.1 m |
| 500 m | 3.1209, 101.6538 | 3.119385555156306, 101.65304312246083 | 188.4 m |
| 1000 m | 3.1209, 101.6538 | 3.1216313330937835, 101.65550945650037 | 206.7 m |

All shifts are within the `precision × √2 × 1.05` tolerance; the 1 km report-submit test also
confirmed the stored coordinates differ from the raw input and precision is normalised to 1000.

### Cloud deadline (`Nfr1DeadlineTest`)

Both tests passed (`slowResponse_tenTrials_allFallbackWithin20s`,
`defaults_matchNfr1Budget`). The slow-response server sends HTTP 200 headers immediately, then
first byte after 10 s and the last byte 14 s later. The ten trials of the clean second run
(`pid 6660` in logcat; `nfr1_logcat_extract.txt`) all returned `reason=timeout`:

| Run | Elapsed (ms) | Reason |
| ---: | ---: | --- |
| 1 | 19,604 | timeout |
| 2 | 19,519 | timeout |
| 3 | 19,554 | timeout |
| 4 | 19,593 | timeout |
| 5 | 19,550 | timeout |
| 6 | 19,551 | timeout |
| 7 | 19,520 | timeout |
| 8 | 19,630 | timeout |
| 9 | 19,524 | timeout |
| 10 | 19,541 | timeout |

Summary: min 19,519 ms, median 19,550 ms, p95 19,630 ms, max 19,630 ms — all ≤ 20,000 ms.

Note: an earlier attempt at this class was interrupted when the ADB server was restarted mid-run;
the device-side instrumentation nevertheless finished all 10 trials (`pid 3930`, elapsed
19,502–19,532 ms, all timeout). The clean rerun above (`pid 6660`) is the one that returned
`OK (2 tests)` to the host and is the result reported in the manifest.
