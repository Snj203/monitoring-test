---
name: experiment
description: Prepare, run or record an experiment E1-E5 or the economic model M1 - fixed config, reproducible script, results table. Use when the user types /experiment E1 (E2, E3, E4, E5, M1) or asks to run training, benchmarks or measurements.
argument-hint: E1 | E2 | E3 | E4 | E5 | M1
---

Experiment: $ARGUMENTS

1. Read its definition in `../../z/ext_plan_eng.md` section 10 (and RQ in section 2). State: question, variables, metric, data, stand (i5-9400F / VPS / GTX 1650 Super / Kaggle).
2. Everything lives in `ml/experiments/<id>/`:
   - `config.yaml` — all parameters (model, runtime, precision, image size, thresholds, seeds, dataset version);
   - script(s) with doc comments, runnable from the repo root, writing raw results to `results/` (CSV or JSON, with date, git commit, hardware);
   - `README.md` — how to run, how long it takes, where data comes from (license).
3. Long training runs: give the user the command to start overnight instead of running it here.
4. After a run: build the summary table (Markdown, ready for LaTeX) from raw results, note anomalies. Don't round away differences, report mean ± std when there are repeats.
5. Add an entry to `docs/decisions.md` if the result changes a choice (model, runtime, threshold T).
6. Datasets and weights are not committed; record their source and checksum in the README.

Answer in Russian. Results and conclusions are separate: conclusions for the thesis are the user's to write.
