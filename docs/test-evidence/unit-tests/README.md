# JVM unit-test evidence — final re-run (31 December 2026)

- **Command:** `gradlew.bat testDebugUnitTest --rerun-tasks --no-build-cache --no-watch-fs --console=plain` (run from the inner `UM-RainPath/` Android project, JDK 25 at `D:\Java`, Gradle 9.6.0, `GRADLE_USER_HOME` on D:).
- **Result:** `BUILD SUCCESSFUL in 54s` — 27 actionable tasks executed; **51 tests, 0 failures, 0 errors, 0 skipped** across 6 test classes.
- **Run timestamps (UTC from JUnit XML):** 2026-12-31T15:25:55Z to 15:26:05Z (23:25:55–23:26:05 Asia/Singapore).
- **Artifacts:** `xml/TEST-*.xml` are the six JUnit XML result files; `html/` is the Gradle HTML report; `gradle-test-rerun.log` is the full command log.
- **Note on the compile log:** the Kotlin compiler daemon could not write its marker under `C:\Users\50439\AppData\Local\kotlin` (host sandbox), so Gradle automatically compiled without the daemon. The build and the test task both succeeded; this is a host-environment note, not a test failure.

| Test class | Tests | Failures | Errors | Skipped | Time (s, XML) |
|---|---:|---:|---:|---:|---:|
| `com.umrainpath.app.BugFixesTest` | 14 | 0 | 0 | 0 | 0.078 |
| `com.umrainpath.app.CloudDeadlineTest` | 2 | 0 | 0 | 0 | 10.049 |
| `com.umrainpath.app.MarkerAndCampusTest` | 11 | 0 | 0 | 0 | 0.004 |
| `com.umrainpath.app.PassabilityEngineTest` | 7 | 0 | 0 | 0 | 0.019 |
| `com.umrainpath.app.PersistenceMappingTest` | 9 | 0 | 0 | 0 | 0.004 |
| `com.umrainpath.app.ReportingRulesTest` | 8 | 0 | 0 | 0 | 0.008 |
| **Total** | **51** | **0** | **0** | **0** | |

`CloudDeadlineTest.slowBody_abortsWithinOverallDeadline` takes about 10 s because it uses a slow local HTTP server to prove the single overall deadline aborts the stream; this is expected.

These are JVM unit tests. They do not replace the on-device/instrumented checks (`androidTest`: `AiPerfEvaluationTest`, `Nfr1DeadlineTest`, `Nfr2PrecisionTest`) or the emulator UI evidence in `docs/test-evidence/`.
