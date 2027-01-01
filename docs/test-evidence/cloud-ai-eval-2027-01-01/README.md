# Cloud AI evaluation — 1 January 2027

This folder records the **direct cloud-API evaluation** of the app's OpenAI-compatible cloud
classifier contract on the same 36 curated evaluation photos used for the on-device evaluation
(see [AI-Performance.md](../../AI-Performance.md) for the dataset and provenance).

It is a **host-side API harness**, not an in-app end-to-end run. The app was not pointed at this
key, and no cloud result was produced on the emulator or the phone.

## Provider and model

- Provider: 书生·端砚 (Shanghai AI Laboratory Intern InkStone) **Token Plan**, OpenAI-compatible API
  `https://discovery-api.intern-ai.org.cn/v1/chat/completions`.
- API key: real `sk-…` Token Plan key supplied by the team; kept outside the repository
  (`_qa_tmp/cloud/tokenplan_key.json`, deliberately excluded from these evidence files).
- Main model evaluated on all 36 images: **`Sage-S2.1-Flash`**.

## Harness (why the numbers are comparable to the app)

- The text prompt is extracted from `CloudClassifier.kt` (`PROMPT`) and the request appends the
  same `Observation language requirement: English.` suffix the app sends for an English result.
- Request payload mirrors `CloudClassifier.analyze`: `temperature 0.1`, `max_tokens 2000`,
  `stream false`, `response_format {"type":"json_object"}`, one `user` message whose `content`
  is a text part plus an `image_url` part (`detail: high`, base64 JPEG data URL).
- Image preprocessing mirrors the app: RGB, dimensions divided by the smallest power-of-two
  factor that brings the long side to ≤ 1280 px, re-encoded as JPEG quality 82 before base64.
- All 36 files from `UM-RainPath/app/src/androidTest/assets/eval/` were sent once each, in
  manifest order, with a 1 s pause between requests and **no retries**.
- Parse/fallback rules mirror the app's classifier: `level` outside P0–P4 is derived from
  `index` using the app thresholds; missing/invalid `confidence` defaults to `medium`;
  `is_road` missing defaults to `true`; strict `pass` matches the pre-registered local rules
  (`P0/P2/P4` → exact level; `low_confidence` → `confidence low`; `blocked` → `is_road false` or
  `confidence low`).
- **Latency caveat:** the harness used a 120 s HTTP timeout to record the model's true response
  latency. The app's `CloudClassifier` currently uses a **12 s read timeout** inside a 20 s total
  wall-clock budget, so requests slower than 12 s would time out and fall back to the on-device
  engine in the shipped app. Latency below is therefore host-side wall time, not proof that every
  cloud answer would survive the app's deadline.

## Results — `Sage-S2.1-Flash`, n = 36

| Metric | Result |
| --- | ---: |
| HTTP 200 and parsed into a prediction (`engine_ok`) | 36 / 36 |
| Strict pre-registered pass | **21 / 36 = 58.3%** |
| Exact grade, graded subset (expected P0/P2/P4, n = 29) | **16 / 29 = 55.2%** |
| Within ±1 grade, graded subset | 25 / 29 = 86.2% |
| Mean absolute grade error | **0.586 levels** |

By expected class (strict pass):

| Expected class | n | Pass | Predicted levels (count) |
| --- | ---: | ---: | --- |
| P0 (dry) | 10 | 9 | P0 ×9, P1 ×1 |
| P2 (heavy rain / wet road) | 13 | 3 | P0 ×2, P1 ×4, P2 ×3, P3 ×3, P4 ×1 |
| P4 (flood) | 6 | 4 | P2 ×1, P3 ×1, P4 ×4 |
| blocked (non-road) | 4 | 4 | P0 ×3, P1 ×1 |
| low_confidence (night) | 3 | 1 | P1 ×1, P2 ×2 |

By photo class:

| Photo class | n | Pass |
| --- | ---: | ---: |
| dry | 10 | 9 |
| flood | 6 | 4 |
| heavy_rain | 5 | 1 |
| wet_road | 8 | 2 |
| night | 3 | 1 |
| non_road | 4 | 4 |

Latency (`elapsed_ms`, host API request to full response body):

| Metric | Result |
| --- | ---: |
| Min | 5,046 ms |
| Median | 10,423 ms |
| Mean | 10,195 ms |
| p90 | 13,215 ms |
| Max | 19,565 ms |
| ≤ 12 s (inside current app read timeout) | 28 / 36, of which 17 pass |
| > 12 s (would time out in current app) | 8 / 36, of which 4 pass |
| > 15 s | 3 / 36 |
| > 20 s | 0 / 36 |

The 8 requests slower than 12 s were samples 4, 13, 14, 18, 23, 29, 31 and 33. In particular,
the two slow dry-scene passes (samples 23 and 29) and one blocked pass (33) could not be relied on
by the current app without changing the timeout policy; on timeout the app falls back to the
on-device rule engine instead.

## Repeat run (1 January 2027, 01:00–01:06 SGT)

`Sage-S2.1-Flash` was run a second time on all 36 images with the same harness and settings.
The predicted `level` and strict `pass` were **identical for all 36 samples** (0 changed rows):
strict pass again **21/36 = 58.3%**, exact grade 16/29 = 55.2%, within ±1 grade 25/29 = 86.2%,
MAE 0.586 levels. Latency varied: min 4,916 ms, median 9,071 ms, mean 10,304 ms, p90 12,828 ms,
max **25,189 ms**; **7/36** requests exceeded 12 s, 4 exceeded 15 s and **2 exceeded 20 s**
(sample 2 = 24,714 ms, sample 35 = 25,189 ms). This confirms prediction repeatability on this small
set but shows that latency is not stable enough to guarantee the app's 12 s read timeout or even
the 20 s total budget on every request. Files are in `sage-s2.1-flash-rerun/`.

## `deepseek-v4.1-flash-1214` pilot (not a full evaluation)

Before choosing the evaluation model, `deepseek-v4.1-flash-1214` was tried on sample 1 with the
same payload and app-equivalent `max_tokens 2000`. The fixed harness received HTTP 200 but
`message.content` was `null` and `finish_reason` was `length`: all 2,000 completion tokens were
reasoning (`reasoning_tokens 2000`, `reasoning_content` length 5,913 characters). The app's parser
therefore rejects it with `empty_content`. A first attempt also hit an early harness parser bug
(`'dict' object has no attribute 'message'`); that row is a harness error, not a model success.
With the app's current 2000-token contract this model is **not usable for classification**, so no
36-image run was made. Raw pilot evidence is in `deepseek-v4.1-flash-1214-pilot/`.

## Files

- `sage-s2.1-flash/cloud_eval_log.csv` — 36 successful rows (one per sample), including
  expected class, parsed prediction, outcome, pass, token usage and latency.
- `sage-s2.1-flash/summary.json` — machine-readable counts/confusion/latency summary.
- `sage-s2.1-flash/raw/eval_001_response.json` … `eval_036_response.json` — verbatim API
  response bodies for every sample (no request headers, no API key).
- `sage-s2.1-flash/run.log` — harness stdout.
- `sage-s2.1-flash-rerun/` — second full 36-image run of the same model (same predictions,
  latency 4,916–25,189 ms), with CSV, summary, raw responses and harness log.
- `deepseek-v4.1-flash-1214-pilot/` — pilot CSV + raw response for sample 1.

## Limitations

- One run per image, single model snapshot; no repeats, confidence intervals or human re-labelling.
- The set is a small, curated set of CC-licensed rainy-city photos, not UM campus photos; these
  percentages describe this set only and must not be quoted as general UM accuracy.
- Host-side latency depends on network conditions and excludes phone CPU image preparation,
  network setup and the app's JSON parsing.
- `engine_ok 36/36` only means a valid structured prediction was parsed; it is not an accuracy
  claim. The app's own timeout/fallback path was not exercised end-to-end here.
