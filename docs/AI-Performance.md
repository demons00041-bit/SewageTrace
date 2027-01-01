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
- The main 36-image in-app evaluation covers only the local engine. A separate host-side cloud API
  evaluation (`Sage-S2.1-Flash`, same 36 images) was run on 1 January 2027; see
  [Cloud API evaluation (1 January 2027)](#cloud-api-evaluation-1-january-2027). That harness is not
  an in-app end-to-end run and allowed 120 s per request, whereas the app's read timeout is 12 s
  inside a 20 s total budget.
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
not evaluated in this in-app session; the separate host-side `Sage-S2.1-Flash` API evaluation is
reported below. Do not quote the 36-image or demo-scene numbers as real UM accuracy.

Full report, per-photo app output, screenshot/XML evidence, source credits and restrictions:
[real-um-photo-evaluation.md](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.md)
· [CSV](test-evidence/v21-supplemental/ai-um/real-um-photo-evaluation.csv)
· [SOURCES.md](test-evidence/v21-supplemental/ai-um/SOURCES.md).

## Cloud API evaluation (1 January 2027)

A host-side harness called the 书生·端砚 OpenAI-compatible Token Plan endpoint directly with
**`Sage-S2.1-Flash`** on the same 36 curated photos (one request per image, no retries). The
prompt, image re-encoding (long side ≤ 1280 px, JPEG q82), response parsing and strict pass rules
were mirrored from `CloudClassifier.kt`, with `max_tokens 2000`. This is **not** an in-app
end-to-end run, and the harness allowed 120 s per request to record true model latency.

| Metric | Result |
| --- | ---: |
| HTTP 200 and parsed prediction | 36 / 36 |
| Strict pass | **21 / 36 = 58.3%** |
| Exact grade (expected P0/P2/P4, n = 29) | 16 / 29 = 55.2% |
| Within ±1 grade (graded subset) | 25 / 29 = 86.2% |
| Mean absolute grade error | 0.586 levels |
| Latency min / median / p90 / max | 5.0 / 10.4 / 13.2 / 19.6 s |
| Requests > 12 s (current app read timeout) | 8 / 36 (4 of them passed) |

Strict pass by expected class: P0 **9/10**, P2 **3/13**, P4 **4/6**, blocked **4/4**,
low_confidence **1/3**. By photo class: dry 9/10, flood 4/6, heavy_rain 1/5, wet_road 2/8,
night 1/3, non_road 4/4.

Because `CloudClassifier` defaults to a 12 s read timeout inside its 20 s total budget, the 8
requests slower than 12 s would time out and fall back to the on-device engine in the current
app. `deepseek-v4.1-flash-1214` was also tried on one sample; with `max_tokens 2000` it returned
HTTP 200 but empty `content`, `finish_reason=length` and 2,000 reasoning tokens (5,913 reasoning
characters), which the app rejects as `empty_content`; it was not run on all 36 images.

A second full `Sage-S2.1-Flash` run on the same day produced **identical predicted levels and
strict pass for all 36 samples** (21/36 strict pass; 16/29 exact; 25/29 within ±1; MAE 0.586),
but latency varied: min 4.9 s, median 9.1 s, p90 12.8 s, max 25.2 s, with 7/36 over 12 s,
4/36 over 15 s and 2/36 over 20 s. Prediction repeatability on this set is therefore good, while
latency is not stable enough to guarantee the app's 12 s read timeout or 20 s budget on every
request.

Full record, raw responses and caveats:
[cloud-ai-eval-2027-01-01/README.md](test-evidence/cloud-ai-eval-2027-01-01/README.md)
· [CSV](test-evidence/cloud-ai-eval-2027-01-01/sage-s2.1-flash/cloud_eval_log.csv)
· [summary.json](test-evidence/cloud-ai-eval-2027-01-01/sage-s2.1-flash/summary.json)
· [repeat-run CSV](test-evidence/cloud-ai-eval-2027-01-01/sage-s2.1-flash-rerun/cloud_eval_log.csv).
