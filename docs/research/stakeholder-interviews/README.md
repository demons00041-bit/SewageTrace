# Stakeholder Interviews — Working Folder

This directory holds the **stakeholder interview** protocol and the slots for interview records. As of 2 January 2027 **two short recordings** (1:24 and 1:22) have been received from the team; the raw files are stored privately outside git (faces/voices are identifiable) and their metadata is logged in [RECORDINGS-LOG.md](RECORDINGS-LOG.md). Transcripts, participant codes/roles and consent confirmations are still **pending**, so nothing in this folder should be read as a completed interview or as a finding.

## Status

- [x] Interview guide finalised
- [ ] Consent information given and recorded (pending confirmation for the two clips received)
- [x] Interview recordings received — 2 clips, 2 January 2027, private storage (see [RECORDINGS-LOG.md](RECORDINGS-LOG.md))
- [ ] Transcribed (transcripts pending)
- [ ] Transcripts and representative quotes added under `records/`
- [ ] Findings written up and linked to FR/NFR decisions
- [ ] Cited in the report as personal communication (see `docs/References.md` §4)

When an interview is available, copy `TEMPLATE-INTERVIEW-RECORD.md` into `records/` as `P##-<role>-<YYYY-MM-DD>.md`, fill it in, and remove any real names or contact details unless the participant explicitly consents to be named.

## Folder layout (once materials arrive)

```
stakeholder-interviews/
├── README.md                       ← this file
├── CONSENT-INFORMATION.md          ← participant information sheet & consent wording
├── INTERVIEW-GUIDE.md              ← semi-structured interview questions (EN/ZH)
├── TEMPLATE-INTERVIEW-RECORD.md    ← per-interview record template
├── RECORDINGS-LOG.md               ← metadata + private storage note for received clips
└── records/                        ← created when the first interview is archived
    └── P01-<role>-<YYYY-MM-DD>.md
```

## Rules for handling interview material

1. **Consent first.** Use `CONSENT-INFORMATION.md` before recording. Record only what the participant agreed to (audio, video, notes, quotation).
2. **Pseudonyms only.** Use a code such as `P01` plus role (e.g. "hostel resident") in the repo. Do not commit faces, voices, phone numbers, student IDs or email addresses without explicit consent.
3. **Keep raw media out of git if large or identifiable.** Store the original recording in the team's private drive and commit only the transcript/quotes that the consent covers, plus a link or storage note.
4. **Do not invent findings.** A slot without a transcript or consent confirmation stays "pending". The final report must only claim findings that are actually supported.
5. **Cite as personal communication.** Per `docs/References.md` §4.1, unpublished interviews are cited in text only and the transcript is placed in an appendix.
6. **Ten-language consistency.** Keep the interview guide bilingual (English/Chinese) so it can be used with local and international participants.

## What to send when the recording is ready

Provide the team with: recording file (or transcript), participant code and role, date, language, consent confirmation (what was agreed), and 2–4 candidate quotes. Then fill a copy of the record template.
