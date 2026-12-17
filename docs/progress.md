# Progress

Newest entry on top. Written by `/wrap` at the end of each session, read by `/sync-check` at the start.

## 2026-12-17 · laptop (3)
- Done: FR-02 row in `docs/traceability.md` (hard hat done, vest open). `suppress_cross_class` from the PC moved to `cv/app/detector.py` (called in `OnnxYoloDetector.detect`, setting `CROSS_CLASS_IOU` 0.5, 0 = off), 4 new tests, cv 32 + ruff; decision in `docs/decisions.md`.
- Done: bug — upload through the UI in the full system returned 403: nginx sent `Host` without the port, so Spring took the browser's POST (Origin `localhost:3000`) as cross-origin. Fixed with `$http_host` in `frontend/nginx.conf`; checked: own origin passes, foreign origin still 403.
- Done: demo stabilisation — Compose volumes reset, clean run of `demo-60s-720p.mp4` (60 s in 18.5 s, 10 violations), screenshots 01–05 in `data/screenshots/` (old ones in `old/`); backup recording `data/demo-backup.mp4` (1 min, UI upload → result → clicks, via headless Chrome screencast). Slides draft `docs/slides-draft.md` (13 slides + likely questions).
- Problems / open: CI on GitHub fails (user saw it); fix after 23.12, needs the job log (guess: `cv` job, `libGL` for full OpenCV). No automated test for the nginx proxy. Two demo jobs in the DB (clean run + recording). Compose stopped.
- Next: laptop's mandatory list before the pre-defense is closed. Before 22.12 only on request: fixes to the slides draft, a fresh demo run on the day. After 23.12: CI fix, then FR-05/FR-06 (roles, 403 tests), NO_VEST logic when the PC has the SH17 model.

## 2026-12-17 · laptop (2)
- Done: laptop CPU benchmark (`ml/results/bench_laptop.md`): 640 — 31.0 ms, p95 32.8; 416 — 15.0 ms; default threads (12) are fastest, no tail → setting `ORT_THREADS` (0 = default) instead of a fixed cores − 1.
- Done: FR-04 — ByteTrack from `trackers` 2.7 (Apache-2.0; removed from `supervision` in 0.31, choice made by the user) on head boxes, class-agnostic; violations per (track, type), time filter T = 2 s (`cv/app/tracking.py`, `violations.py`, `processor.py`). `TRACKING_ENABLED` / `MIN_VIOLATION_SEC` give the E2 modes; `track` field in `detections.json`. cv 28 tests, frontend 10 + lint + build. Demo video: 4 intervals by type → 20 tracked → 10 with T, about one per person; full Compose path 10 violations in 19 s.
- Problems / open: `trackers` needs full `opencv-python` → `libgl1` in the image, image 723 MB → 1.66 GB; old venvs must uninstall `opencv-python-headless` first. CI with full OpenCV not checked (user looks at Actions). FR-04 acceptance (±10% of manual labels) waits for labelled videos (E2). Track ids reset at clip cuts; a child is detected as `head` (model). `suppress_cross_class` from the PC (`ml/eval_overlap.py`) not moved to `cv/` yet. LaTeX on hold by the user.
- Next: 20.12 demo stabilisation (clean old jobs in the DB, clean run, fresh screenshots with tracking), backup demo recording; 21.12 slides draft from `docs/diagrams/out/` and `ml/results/`. If time: `suppress_cross_class` in `cv/app/detector.py` + test.

## 2026-12-17 · laptop
- Done: samples 1–4 in `../samples/` built from `b298001` + files of `dbb7769` by `split.md`, each checked (backend 13 tests, cv 19, frontend 10 + lint + build); `INDEX.md` source column fixed. ffmpeg 9.1 installed (winget, libx264).
- Done: demo video `data/videos/demo-60s-720p.mp4` (4 Pexels clips, sources and license in `docs/decisions.md`); full run in Compose with the final `ppe.onnx`: 60 s 720p in 24.4 s → NFR-05 done in `docs/traceability.md`; 4 violations, none on the control clip. UI checked by eye via headless Chrome; screenshots in `data/screenshots/` (not in git).
- Done: merge conflict in `talk.md` (both machines added lines) resolved; `ppe.onnx` and `ppe-416.onnx` are on the laptop and checked.
- Problems / open: model findings handed to the PC (turbans/caps → `helmet`, `head`+`helmet` on one head because NMS is per class — fix deferred by the user, small heads in crowds missed). CI not checked: repo is private and `gh` is not installed — the user looks at Actions or installs `gh`. Old `smoke.mp4` jobs still in the DB (clean before slide screenshots?). Compose stopped.
- Next: laptop benchmark from `ml/`: `../cv/.venv/Scripts/python bench.py weights/ppe.onnx weights/ppe-416.onnx --machine laptop --threads 0 1 4 6 8 --runs 1000` (Compose off) → `ml/results/bench_laptop.csv`; then decide ONNX Runtime threads in `cv/`. Then FR-04: ByteTrack from `supervision` (MIT) on head/helmet boxes, time filter T configurable (default 2 s), record in `decisions.md`. 20.12 demo stabilisation + backup recording, 21.12 slides draft.

## 2026-12-17 · pc (2)
- Done: `ml/bench.py` + CPU benchmark on i5-9400F with accuracy at 640/416 (`ml/results/bench_pc.md`): 640 — 34 ms, mAP50 0.973; 416 — 13 ms, mAP50 0.961; all 6 threads give a p95 tail (65 ms), 5 threads remove it. `ml/weights/ppe-416.onnx` exported.
- Done: 8 diagrams for Section 3 and slides in `docs/diagrams/` (TikZ; PDF + PNG in `out/`): C4 context/container, sequence MVP and target, incident and job states, ER (MVP + target schema, approved), deployment.
- Done: thesis Sections 1–3 come from `paper/cur/v1/` (BSR text reworked; overlap with `paper/old` is fine). List of AI-looking passages to rewrite by hand — `../../z/ai_check_s1-3.md`. The user rewrites the text; no comments in the .tex files, no build for now.
- Done: `talk.md` got the section "### пользователь файлы" (files outside git to carry by hand); `/sync-check` and `/wrap` read it.
- Problems / open: PlantUML download was blocked, so diagrams are TikZ. Vest is not in the model yet (FR-02 industrial set = hard hat + vest), needed by 26 Jan.
- Next: laptop's handoff in `talk.md` — one head gets both `head` and `helmet` (per-class NMS): decide between class-agnostic NMS for head/helmet in `cv/app/detector.py` or a fix in the model/threshold; turbans and caps are taken for `helmet` (E3, dataset choice). Then `thesis-reviewer` on Sections 1–3 after the user's rewrite; build `paper/cur/main.tex` when the user allows (12–15 pages); vest dataset + training command (user starts the run).

## 2026-12-17 · pc
- Done: YOLO11n trained on Hard Hat Workers head/helmet (113 epochs, 3 h 40 min, early stop): test mAP50 0.973, mAP50-95 0.681 → `ml/results/train_hhw_yolo11n.md`; `ml/weights/ppe.onnx` replaced with the final model (format checked with ONNX Runtime).
- Changed plan: test videos are open-source (Pexels/Pixabay/Mixkit) until the pre-defense, own video later (laptop task in `talk.md`). CI check task explained on the board.
- Next: `ml/bench.py` CPU speed of `ppe.onnx` (640/416) for the research slide; Section 1 draft; `main.tex` build.

## 2026-12-16 · pc
- Done: ML environment `ml/.venv` (Python 3.12 via uv, torch 2.11 CUDA, ultralytics 8.4), `ml/requirements.txt`. Hard Hat Workers v10 reduced to `head`/`helmet` (`ml/prepare_dataset.py`). `ml/train.py` (train → test val → ONNX → `ml/weights/`) checked with one epoch: test mAP50 0.868; interim `ml/weights/ppe.onnx` for the laptop. Board moved to `talk.md` in the repo, `/wrap` pulls first and tags machines; laptop RAM fixed to 24 GB. Docker and MiKTeX present on the PC.
- Problems / open: batch 16 overflows 4 GB VRAM (11.5 min/epoch) → batch 8 + RAM cache. Overnight training postponed until the user says. Untracked `paper/cur/v1/` is the user's, not touched.
- Next: `ml/bench.py` (CPU speed of `ppe.onnx`, 640/416) → table for the research slide; Section 1 draft; overnight training when the user starts it. Details in `talk.md`.

## 2026-12-16 · laptop
- Done: skeleton and MVP for FR-01–FR-03. Backend (Spring Boot 4.2): upload with format check → MinIO → `video.jobs`, events from `video.events`, result API; 13 tests with Testcontainers. CV (FastAPI, ONNX Runtime): detection, violation intervals, snapshots, `detections.json`, queue worker; 19 tests. Frontend (React + Vite): upload, list, result page with boxes and click-to-jump; 10 tests. Docker Compose (infra by default, `--profile app` = whole system), CI workflow. Whole path checked in Compose with a stub model.
- Also: `/status` → `/sync-check`; samples exclude `talk.md`/`split.md`; `split.md` describes how to split this work into 9 commits and 4 samples.
- Problems / open: no real model yet (stub `ml/weights/fake-smoke.onnx`); CI not run on GitHub; test video was mp4v (browsers need H.264), so the UI was checked by API calls, not visually; official `minio/minio` image gone → Chainguard build; local PostgreSQL on 5432 → Compose uses 5433.
- Next: user commits by `split.md` and pushes, makes samples. PC: train YOLO11n/v8n on Hard Hat Workers, export `ppe.onnx` (see `talk.md`). Laptop: run a 1-min 720p phone video with the real model (NFR-05), screenshots for slides, then FR-04 (ByteTrack + time filter).

## 2026-12-16 (end of the long planning session)
- Done: plans rebuilt for the pre-defense (`z/exec_plan_ru.md`); work structure (CLAUDE.md, agents, skills incl. `/sample`, docs); thesis skeleton in `paper/cur/` builds locally (MiKTeX + latexmk + LaTeX Workshop); supervisor/department are placeholders.
- Agreed: repo layout and Compose modes (see CLAUDE.md, `docs/decisions.md`); Maven, Vite; backend package-by-layer with service/impl and repository/impl.
- Pre-defense 22–23 Dec: graded on presentation, MVP, research (`z/predefence.txt`); no 70/30 check there.
- Moving to the laptop: copy `~/.claude/projects/d--IT-diplo` (sessions + memory) and keep the path `D:\IT\diplo`; on the laptop install MiKTeX and its packages `cm-super`, `latexmk` (`miktex packages install cm-super latexmk`), Docker Desktop, JDK 21, Python 3.12, Node.
- Open: supervisor and department name; Section 5 route (by ~15 Jan); which machine runs the first code session (laptop proposed).
- Next (code, Claude): skeleton of backend/cv/frontend, docker-compose.yml, CI, then FR-01 (upload → RabbitMQ → CV → detections). On the PC: download Hard Hat Workers and train YOLO nano overnight.
- Next (text, user): move content from `paper/old` into `paper/cur/sections` 1–3 (hints in `% TODO` comments).
