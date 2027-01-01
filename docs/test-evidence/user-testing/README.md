# 9-User Feedback — Archive and Provenance

This folder archives the existing **nine-user feedback** material for the UM RainPath course project. It does not contain any new responses, and it does not include the new 10-question questionnaire results (collection is arranged separately).

## Files

| File | What it is | Provenance |
| --- | --- | --- |
| `UM-RainPath-9人测试反馈.docx` | Nine-participant feedback report (P01–P09) with scores, test path, positive points, issues and suggestions, plus the team's functional/NFR verification tables. | Original working copy at the workspace root `UM-RainPath-9人测试反馈.docx`; both files are byte-identical. SHA-256 `E4970681052D4C294B4C83BAFAA1BE21B90C45D2A82E4D5438DAB77716A51D20` (49,282 bytes), archived in commit `45a9dcc`. |
| `raw/build-nine-user-feedback-docx.py` | Verbatim copy of the generator script `_make_feedback_docx.py` from the workspace root, which embeds the nine participants' structured feedback records and the verification tables used in the report. | Copied 31 December 2026; SHA-256 `7874CF6D66E814140807DDA07BFF63F11ED2A120AEBFBE219C83439A9204185A` (24,120 bytes). |
| `raw/nine-user-feedback-data.json` | Structured extraction of the `participants` list embedded in the generator script: id, name label, role, five scores, scenario, positive, issue, suggestion, severity. | Extracted programmatically from the generator script; 9 records, P01–P09. |
| `raw/nine-user-feedback-data.csv` | Flat CSV of the same 9 records for quick tabulation. | Same source as the JSON. |

## What this archive can and cannot prove

- **Can:** the archived report and every structured record behind it (9 participants, P01–P09), the scores and verbatim comments used in the report, and the exact document that was presented as the nine-user testing summary.
- **Cannot:** replace original signed consent forms or raw response sheets. No separate consent forms, audio recordings, or original survey response sheets were found in the workspace or Desktop when this archive was created. The team previously confirmed in chat that the nine-user testing is real and that participant consent was obtained; that confirmation is recorded in project documentation but is not a signed form.
- The P01–P09 names (e.g. "Aina N.") are the labels used in the report; the archive keeps them as-is for traceability. Do not add direct identifiers.
- **Not included here:** the bilingual user questionnaire (`docs/research/UM-RainPath-User-Questionnaire-Bilingual.docx`) was rewritten on 1 January 2027 as a short pre-use / post-use interview questionnaire with four open questions (flooding perception, perceived usefulness, ease of use, improvement suggestions). No responses from this questionnaire have been archived here yet; its distribution and analysis are pending and will be recorded separately.

## Reproduce the extraction

From the repository root, with Python 3 and `python-docx` installed:

```powershell
python docs/test-evidence/user-testing/raw/build-nine-user-feedback-docx.py
```

Note: the archived generator still writes to its original output path (`D:\Project for Everything\Mobile phone Application\UM-RainPath-9人测试反馈.docx`); the copy here is kept verbatim for provenance. Running it is optional.

## Recommended citations

- In the final report: cite the archived report as an appendix and describe the method honestly (9 non-team UM students, structured feedback, 5-point satisfaction, overall average 4.6/5).
- State clearly that the structured feedback was consolidated into the report; do not claim signed consent forms exist unless the team adds them.
