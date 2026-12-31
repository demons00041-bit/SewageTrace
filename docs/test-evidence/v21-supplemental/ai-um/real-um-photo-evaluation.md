# Real UM campus photo evaluation — exploratory local-engine check

**Date:** 31 December 2026 (22:03–22:07, Asia/Singapore)  
**Device:** `emulator-5554`, Android 17 (API 37), 1080 × 2424 px  
**App:** UM RainPath `v2.1-demo` (versionCode 5), package `com.umrainpath.app`, signed in with a synthetic QA account created on the emulator  
**Engine route:** Auto mode with **no DeepSeek key configured** → on-device road engine `rain-rule-2.0.0`  
**Scope:** 11 real UM campus photos selected through the app's Android photo picker (`Report → Choose from gallery`). Each result screen was captured with a PNG screenshot and a UI-automation XML dump. No report was confirmed, edited or submitted.

---

## 1. Why this check was added

The main AI evaluation in [AI-Performance.md](../../../AI-Performance.md) uses 36 curated rainy-city photos from Openverse and explicitly says that **no UM campus photos were labelled**. This supplemental check adds a small exploratory set of **real UM photos** to see how the shipped default local engine behaves on the actual campus context, and to record its limitations honestly.

This is not a benchmark or a statistically representative sample. It is an error-analysis exercise.

## 2. Dataset and method

- **11 real photos** of Universiti Malaya locations:
  - **6 flood photos** (UM entrance / gate area during the 26 September 2026 flash flood) — expected **P4 (Impassable)** because the road is covered by fast-flowing brown floodwater and reports describe knee-deep water / a road that looked like a river.
  - **5 dry photos** (UM gate, campus road, road entrance to the Museum of Asian Arts, Science Faculty courtyard / hut) — expected **P0 (Passable)** because the surfaces are dry and no standing water, mud or obstruction is visible.
- **Ground truth** is our own visual reading plus the context in the source news report (`expected_basis` in the CSV). It is **not** an independent expert annotation and there is no inter-rater agreement.
- Each photo was pushed to the emulator's gallery, picked through the app's own picker, and read from the result screen. The result text was parsed from the UI hierarchy (`Obstruction index`, grade, confidence, hazard type, model and engine note).
- The default **local engine** was used for every image; the cloud `deepseek-flash` engine was **not** evaluated.

## 3. Results (verbatim app output)

| ID | Real UM photo | Context / expected | App grade | Index | Confidence | App hazard type |
| --- | --- | --- | --- | ---: | --- | --- |
| UM01 | NST — flooded UM gate | Flood, expected **P4** | P3 Flooded / difficult | 52 | High | Unclear surface hazard |
| UM02 | China Press — flooded UM gate | Flood, expected **P4** | P3 Flooded / difficult | 53 | High | Blocked storm drain / fallen branch |
| UM03 | China Press — guard standing in flood | Flood, expected **P4** | P2 Muddy / caution | 37 | High | Unclear surface hazard |
| UM04 | China Press — wide flood view | Flood, expected **P4** | P3 Flooded / difficult | 57 | Medium | Slippery road film / oil sheen |
| UM05 | Oriental Daily — flooded UM gate | Flood, expected **P4** | P2 Muddy / caution | 49 | High | Blocked storm drain / fallen branch |
| UM06 | Oriental Daily — guard standing in flood | Flood, expected **P4** | P3 Flooded / difficult | 61 | High | Slippery road film / oil sheen |
| UM07 | Feminine — dry sunny UM gate | Dry, expected **P0** | **P4 Impassable** | **73** | High | Slippery road film / oil sheen |
| UM08 | Wikimedia Commons — Museum of Asian Arts road entrance | Dry sunny road, expected **P0** | **P4 Impassable** | **73** | High | Slippery road film / oil sheen |
| UM09 | Wikimedia Commons — UM KL gate road | Dry road, expected **P0** | P2 Muddy / caution | 49 | High | Blocked storm drain / fallen branch |
| UM10 | Wikimedia Commons — UM gate road with covered walkway | Dry road, expected **P0** | P2 Muddy / caution | 37 | High | Unclear surface hazard |
| UM11 | Wikimedia Commons — Science Faculty hut / courtyard | Dry paved area, expected **P0** | P3 Flooded / difficult | 57 | High | Blocked storm drain / fallen branch |

All 11 results displayed: **“On-device road engine used — No DeepSeek key configured, so the on-device road engine was used.”** and **`Model: rain-rule-2.0.0`**.

![Dry, sunny UM gate (UM07) classified as P4 Impassable, index 73, with High confidence](UM07_feminine_gate_dry.png)

*Screenshot `UM07_feminine_gate_dry.png`: real dry UM gate, clear blue sky, no floodwater; the local engine returns P4 / 73 / High confidence.*

## 4. Metrics

| Metric | Result |
| --- | ---: |
| Total photos | 11 |
| Exact grade matches | **0 / 11 = 0%** |
| Within ±1 grade | **4 / 11 = 36.4%** |
| Mean absolute grade error | **2.09 levels** |
| Flood photos predicted P4 | **0 / 6** |
| Flood MAE / within ±1 | 1.33 / 4 of 6 |
| Dry photos predicted P0 | **0 / 5** |
| Dry MAE / within ±1 | 3.00 / 0 of 5 |
| Mean obstruction index — flood photos | **51.5** (range 37–61) |
| Mean obstruction index — dry photos | **57.8** (range 37–73) |
| Mean index — all photos | 54.4 |
| High-confidence results | 10 / 11 (only UM04 was Medium) |
| Confidence on the two P4 false alarms (UM07, UM08) | **High** |

Machine-readable results: [real-um-photo-evaluation.csv](real-um-photo-evaluation.csv) · [real-um-photo-evaluation-summary.json](real-um-photo-evaluation-summary.json) · [real-um-ai-results.json](real-um-ai-results.json).

## 5. What went wrong, and why it matters

1. **Flood photos were systematically under-called.** All six flooded UM entrance photos (expected P4) were graded P3 (4 photos) or P2 (2 photos). None reached P4, even though the news reports describe knee-deep, fast-flowing water and a road that became a river. A false “P3 / difficult” or “P2 / caution” on a genuinely impassable road could encourage a student to walk into floodwater.
2. **Dry photos were systematically over-called.** All five dry UM photos (expected P0) were graded P2, P3 or P4. Two dry scenes received **P4 Impassable with High confidence**. This would block safe routes and erode trust in the warning system.
3. **The index does not separate the two groups.** Mean index on dry photos (**57.8**) was actually higher than on flooded photos (**51.5**). The local rule engine responds to dark/low-saturation textures and visual clutter as “slippery film / blocked drain”, not to real water depth or semantics. These are the inherited water-scene feature weights already described in [AI-Performance.md](../../../AI-Performance.md); the engine has no learned representation of real UM roads or flood depth.
4. **“Confidence” is not calibrated accuracy.** Ten of eleven results said **High**, including both P4 false alarms on dry roads and every under-called flood photo. The label reflects image-visibility heuristics (“clear road surface, good lighting…”), not the probability that the grade is correct.
5. **The demo-scene accuracy does not transfer.** Demo scenes are synthetic renderings and the local engine can match their expected grades; real press photos have different viewpoints, water colour, glare, compression, weather, and scene composition. The model must not be presented as validated for real UM photos.
6. **Safety mitigation exists but is not a substitute for accuracy.** The result screen asks the user to review and confirm the grade before submitting a report, and we did not submit any of these real-photo results. That human-in-the-loop step reduces harm but cannot be the only defence when the system confidently returns the wrong grade.

## 6. Limitations of this evaluation

- **Small, non-independent sample:** 11 photos; the 6 flood images are from the same 26 September 2026 event and mostly the same UM entrance area, with several near-duplicate vantage points and different crops/resolutions. The 5 dry photos include gates, a road entrance and a courtyard rather than a uniform set of walkways.
- **Proxy ground truth:** expected grades are our interpretation of the photo and the news report; they were not labelled by trained annotators or validated with an inter-rater study.
- **Source images are public press / Commons photos**, not photos taken for a controlled experiment. Press images have watermarks or overlays; compression and resizing differ.
- **Only the local engine was exercised.** The cloud engine (`deepseek-flash`) was not evaluated because no real API key was configured. The on-device engine is the default offline path, so this result directly limits the shipped demo.
- **No claim about all UM roads, night, heavy rain in motion, or other devices.** Ordinal grades here are not directly comparable to the 36-image Openverse set because the sampling frame is different.
- **Expected P0 is a reference label.** Even if one argues a gate/courtyard is not a walkway, the app is expected to refuse or abstain on non-walkway scenes rather than confidently label them P4; the misclassification still exposes missing scene-awareness.

## 7. Recommended next steps

1. Collect a **consented, labelled UM photo dataset** (multiple gates, faculty walkways, lakeside paths, slopes, day/night, wet/dry, different phones), with a clear annotation rubric and at least two raters; do not scrape student photos.
2. Add an explicit **“not a walkway / cannot assess” abstention** and scene check (road/path segmentation); make “High confidence” mean calibrated correctness.
3. Replace or retrain the inherited water-feature rules with a model trained on labelled passability photos; calibrate the obstruction index and grade thresholds per environment.
4. Re-run this protocol on the held-out real UM set and report per-class recall (especially P4 flood recall and P0 dry false-alarm rate), confidence calibration and abstention rate.
5. Keep the P4 result on dry scenes and the P3/P2 results on floods in the report and video as a **disclosed limitation**, not hidden.
6. For public release, replace the news photos in this evidence bundle with your own consented photos or keep only the source links/metadata; press images are copyrighted by their publishers.

## 8. Source and attribution summary

Full per-image source URLs, authors, licences and expected-grade basis are in [SOURCES.md](SOURCES.md) and in the CSV (`source`, `image_url`, `credit`, `license`, `expected_basis`, `scene_context` columns). The 7 news photos are used for non-commercial coursework evaluation with attribution to The New Straits Times, China Press, Oriental Daily and Feminine; copyright remains with the respective publishers/photographers. The 4 Wikimedia Commons photos are reused under their recorded licences (CC BY-SA 3.0, CC BY-SA 4.0, CC BY-SA 4.0, CC BY 4.0) with attribution.

## 9. Evidence files

- Screenshots and raw UI XML: `UM01_*.png/.xml` … `UM11_*.png/.xml` in this folder.
- Source copies: `sources/` (11 JPGs; hashes and dimensions in the CSV).
- Parsed results: `real-um-ai-results.json`, `real-um-photo-evaluation.csv`, `real-um-photo-evaluation-summary.json`.
- Source details: `SOURCES.md`.
