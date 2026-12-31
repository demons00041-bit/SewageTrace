# UM RainPath AI performance evaluation

**28 December 2026 · Android 17 (API 37) · Medium Phone emulator · `2.1-demo` (5)**

This is the v2.1 evaluation requested by the course rubric (`AI evaluation: accuracy on sample UM data`).
It measures the **built-in local engine** (`rain-rule-2.0.0`) on 36 CC-licensed rainy-city photos fetched
from the Openverse API, not on UM campus photos we do not have.

Verdict: **the local rule engine is not accurate on city rain photos.** It places 23 of 36 images at P3/P4,
so the rain/road distinction it was ported to make is not calibrated. The report records the numbers as
measured; it does not tune thresholds to this set.

## Dataset

| Group | Count | Photos | Expected verdict | Why |
| --- | ---: | --- | --- | --- |
| flood | 6 | street floodwater, cars/roads submerged | P4 | standing water blocks the path |
| heavy_rain | 5 | visible rain over a street / skyline | P2 | caution, not impassable |
| wet_road | 8 | wet asphalt, puddles, reflected sky | P2 | slick surface |
| dry | 10 | dry roads, desert roads, asphalt texture | P0 | clear passage |
| night | 3 | night street scenes | LOW confidence → blocked upload | too dark to judge |
| non_road | 4 | portraits, aerial skyline, blurry city lights | blocked (not a road) | wrong subject |

- 36 files in `UM-RainPath/app/src/androidTest/assets/eval/`, renamed `eval_001`–`eval_036`,
  thumbnail-resized to ≤1024 px (JPEG q=82) by `scripts/normalize_ai_eval_images.py`.
- Provenance per image (title, author, licence, source page URL) is in
  [CREDITS.md](../UM-RainPath/app/src/androidTest/assets/eval/CREDITS.md) and `manifest.json`.
- Selection is **curated**: 46 fetched, 10 dropped after a visual review (pump-room pipes, a car portrait,
  a pigeon, a trail marathon, lightning, a fire show, two rainy-street riders caught in the "non-road" query).
- Licence filter: CC0, CC BY, CC BY-SA, PDM only.  Note the curated set is small and hand-picked; treat
  every percentage below as descriptive of this set, not a generalisation estimate.

## Method

`AiPerfEvaluationTest` (`app/src/androidTest/.../AiPerfEvaluationTest.kt`) is an instrumented test that runs
on the emulator. For each sample it calls the real `OnDeviceClassifier` twice (first call discarded for
warm-up, second measured), then writes one CSV row:

```
sample_id, source_file, source_url, license, photo_class, engine, model, index, level, confidence, type,
is_non_road, elapsed_ms, expected_class, outcome
```

Outcome rule (pre-registered in the test):
- `P0` / `P2` / `P4` → `outcome = pass` when `level.code == expectedClass`
- `low_confidence` → `pass` when `confidence == LOW`
- `blocked` → `pass` when `isNonWater || confidence == LOW`

The test asserts only that 36 rows are produced — it does not assert an accuracy floor.

```
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class com.umrainpath.app.AiPerfEvaluationTest \
    com.umrainpath.app.test/androidx.test.runner.AndroidJUnitRunner
adb pull /sdcard/Android/data/com.umrainpath.app/files/eval/ai_perf_log.csv docs/test-evidence/ai-eval/
```

Raw results: [ai_perf_log.csv](test-evidence/ai-eval/ai_perf_log.csv) ·
[ai_perf_summary.json](test-evidence/ai-eval/ai_perf_summary.json).

## Results

**Strict pass rate: 5 / 36 = 13.9%.** On the 29 P-graded samples alone: **5 / 29 = 17.2%** exact grade,
**19 / 29 = 65.5%** within one grade, mean absolute grade error **1.24** levels.

| Group | Expected | Predicted distribution | Exact | Within ±1 |
| --- | --- | --- | ---: | ---: |
| flood | P4 | P3 ×5, P4 ×1 | 1/6 | 6/6 |
| heavy_rain | P2 | P3 ×5 | 0/5 | 5/5 |
| wet_road | P2 | P1 ×1, P2 ×4, P3 ×1, P4 ×2 | 4/8 | 6/8 |
| dry | P0 | P1 ×2, P2 ×6, P3 ×2 | 0/10 | 2/10 |
| night | LOW | P4 ×3 | 0/3 | — |
| non_road | blocked | P3 ×2, P4 ×2 | 0/4 | — |

Overall the engine is heavily biased high: **23 / 36 (63.9%) at P3 or P4**, only 3 / 36 (8.3%) at P0–P1.
Zero samples were returned with LOW confidence and zero with `isNonWater = true`, so the safety gate
(low-confidence block, non-road block) never engaged on this set — including on the three night photos
and four portraits.

Confusion matrix, expected → predicted:

```
P0 -> P1   2        P0 -> P2   6        P0 -> P3   2
P2 -> P1   1        P2 -> P2   4        P2 -> P3   6        P2 -> P4   2
P4 -> P3   5        P4 -> P4   1
low_confidence -> P4   3        blocked -> P3   2        blocked -> P4   2
```

## Why

`OnDeviceClassifier` inherited the legacy v1 rule-engine feature weights rather than being retrained
for roads: six weighted features (`colorTurbidity`, `floatables`, `foamOil`, `state`, `eutrophication`,
`qualityGood`) tuned on water-surface scenes, plus `ScenePrior` from the demo scene. Rain scenes score
high on darkness/low luminance and low saturation, which the inherited weights read as "severely obstructed",
so dry roads land at P2 and floodwater at P3.
The quality gate requires both low contrast and low detail density, which night city photos (bright lights,
high contrast) do not trigger. This is an architecture mismatch, not a threshold that one number can fix —
a model trained on labelled road-passability photos would be the right next step.

Accuracy numbers are descriptive of the 36-sample curated set. They are **not** a campus-photo accuracy
claim, and the app's in-app engine remains `rain-rule-2.0.0` with an explicit note that it is not a
trained model.

## What was changed for v2.1

- Evaluation images now come from the Openverse API (`scripts/fetch_ai_eval_images.py`) with per-file
  credits instead of an unreviewed Wikimedia grab; the set is curated by visual review.
- The test now also emits `ai_perf_summary.json` (counts + confusion) and writes the CSV/summary path for
  host-side collection; the strict outcome column is computed in the test, not by hand afterwards.

## Limitations

- The primary 36-image set contains **no labelled UM campus photos** (privacy and consent for shooting students / staff were not in place); it is a curated "rainy city streets" set, not UM paths.
- The sample set is small (36) and hand-curated; no confidence interval is claimed.
- Only the local engine was evaluated. The cloud engine (`deepseek-flash`) is wired but was not evaluated
  here — it needs a real API key and network, and the app falls back to local on timeout.
- Timing here is recognition time only (median 3 ms, max 7 ms on the emulator); UI-level timings are in
  [Non-Functional-Testing.md](Non-Functional-Testing.md).

## Supplemental real UM campus-photo check (31 December 2026)

An exploratory session added 11 **real UM photos** evaluated through the installed `v2.1-demo` app
(`Report → Choose from gallery`, Auto mode without a DeepSeek key, so all results came from the
on-device `rain-rule-2.0.0` engine). The set was 6 flood photos from the 26 September 2026 UM entrance
flash flood (expected P4) and 5 dry UM gate/road/courtyard photos (expected P0; four Wikimedia Commons
photos under recorded CC licences and one dry press photo). Expected grades are the evaluator's
reading of the image/news context, not independent expert labels.

| Metric | Result |
| --- | ---: |
| Exact grade | 0 / 11 |
| Within ±1 grade | 4 / 11 = 36.4% |
| Mean absolute grade error | 2.09 levels |
| Flood photos predicted P4 | 0 / 6 (4× P3, 2× P2) |
| Dry photos predicted P0 | 0 / 5 (2× P4, 1× P3, 2× P2) |
| Mean obstruction index: flood vs dry | 51.5 vs 57.8 |
| High-confidence results | 10 / 11 (both P4 dry-run false alarms were High) |

The local engine under-called every flooded road and over-called every dry scene on this small
sample; confidence labels did not reflect correctness. This reinforces the limitation above: the
local rule engine is not validated for real UM conditions. The cloud `deepseek-flash` engine was
not evaluated. Do not quote the 36-image or demo-scene numbers as real UM accuracy.

Full report, per-photo app output, screenshot/XML evidence, source credits and restrictions:
[real-um-photo-evaluation.md](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md)
· [CSV](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.csv)
· [SOURCES.md](test-evidence/v21-supplemental/ai-um/SOURCES.md).
