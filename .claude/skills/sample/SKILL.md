---
name: sample
description: Save the current project state as the next full snapshot in ../samples (sample1, sample2, ... each one contains all previous stages). Use when the user types /sample or says a stage is finished and should go to samples.
argument-hint: short description of the stage
---

Stage description: $ARGUMENTS

1. Show `git status --short`. If there are uncommitted changes, say so: the snapshot will include them (that is allowed; commits are made by the user).
2. Run a dry run and show the file count and anything suspicious (large files, `.env`, datasets, weights):
   `python .claude/skills/sample/make_sample.py --dry-run "<description>"`
3. If the description is empty, propose one from `../../z/progress.md` (one line, English).
4. Run it for real:
   `python .claude/skills/sample/make_sample.py "<description>"`
5. Report in Russian: which `sampleN` was created, file count, the INDEX.md row.

Working notes live outside the repo (`../../z/`), so they never get into samples.

Never delete or change existing sample folders. Never touch `../safety-monitoring/`.
