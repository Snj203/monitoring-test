# Decisions

Short records of technical choices: what was chosen, alternatives, why. Source for the "technology selection" part of Section 3. Newest on top.

Format:

```markdown
## YYYY-MM-DD — <decision>
- Context: ...
- Options: A / B / C
- Chosen: ... because ...
- Consequences: licenses, risks, what to measure
```

## 2026-12-21 — UI end-to-end tests (PC)
- Context: the UI had only Vitest/jsdom unit tests; the pre-defense needs the whole path checked in a real browser, headless, in Docker.
- Options: Java + Selenium / TypeScript + `selenium-webdriver` in `frontend/`; browser: Chromium + chromedriver from Debian apt inside the runner / Selenium Manager downloads / `selenium/standalone-chrome`; target: the demo stack / a separate Compose project.
- Chosen: Java 21 module `e2e/` (main stack of the author), JUnit 6.1.3, Selenium 4.55.0, Jackson 3 for API test data. Browser in `selenium/standalone-chrome:159.0-chromedriver-159.0-grid-4.55.0-20261212` (Grid version = client version), `SE_NODE_MAX_SESSIONS` = JUnit threads = `E2E_THREADS` (3). Separate project `monitoring-e2e` (`docker-compose.e2e.yml`): own volumes, ports reset, removed with `down -v` in `finally`/`trap`, so test videos never reach the demo database. Selenium Manager is used only for a local run outside Docker. Debian `chromium` in the runner was the first version and was dropped: it lags Chrome (156 vs 159) and the Grid gives parallel sessions.
- Consequences: each test makes its own data (unique file names, REST upload) and checks only its rows; parallel run + random class order catch hidden dependencies. A `MethodOrderer` makes JUnit run a class's methods in one thread, so methods have no orderer. Surefire's JUnit provider is declared as a plugin dependency so the runner image works offline. Fixture `e2e/src/test/resources/fixtures/tiny.mp4` (2 s `testsrc`, 11 KB) is the only video in git.

## 2026-12-17 — One class per head: head/helmet suppression (FR-02, laptop)
- Context: NMS runs per class, so on real videos one head sometimes gets both a `head` and a `helmet` box; the `head` box makes a worker in a hard hat a violation. Found on the demo videos (laptop), measured by the PC on the HHW test split (`ml/eval_overlap.py`, `ml/results/overlap_hhw.md`).
- Options: fix in the model (more data, retrain) / class-agnostic NMS for all classes / suppress only conflicting pairs after per-class NMS.
- Chosen: after per-class NMS, of every `head`/`helmet` pair with IoU ≥ 0.5 keep only the more confident box (`suppress_cross_class` in `cv/app/detector.py`, setting `CROSS_CLASS_IOU`, default 0.5, 0 = off). Class-agnostic NMS for everything would also merge future pairs that should coexist (`person` and `vest`). Retraining is not worth it: at conf 0.4 the test split has only 3 such pairs; the problem is the domain shift to real videos.
- Consequences: on the test split (conf 0.4) conflict pairs 3 → 0, false violations 5 → 4, missed violations unchanged (44); results are the same for IoU 0.3–0.7. Pairs are listed in `CONFLICTING_PAIRS` — sanitary classes (e.g. `head` vs `head_cover`) get added there. E2/E3 can turn it off with `CROSS_CLASS_IOU=0`.

## 2026-12-17 — Person tracking and time filter (FR-04, laptop)
- Context: FR-04 needs one incident per person and violation; E2 compares frame-by-frame detection, tracking, and tracking + time filter T. The model has only `head` and `helmet`, no `person`.
- Options: ByteTrack from `supervision` (deprecated in 0.28, removed in 0.31) / `supervision` pinned to 0.30.9 / `trackers` 2.7 (Roboflow, Apache-2.0, the maintained successor) / own implementation.
- Chosen (user): `trackers` 2.7 `ByteTrackTracker` on head boxes, class-agnostic, so a head that flips between `head` and `helmet` keeps its id (`cv/app/tracking.py`). Frame times go in as timestamps; a new track needs 2 frames; boxes ≥ 0.5 start tracks, 0.4–0.5 only extend them (ByteTrack second stage); a lost track is kept 2 s. Violations are grouped per (track, type) with gaps ≤ 1 s; intervals shorter than T = 2 s (`MIN_VIOLATION_SEC`) are dropped. With tracking, only confirmed tracks create violations. `TRACKING_ENABLED=false` and `MIN_VIOLATION_SEC=0` give the E2 baselines.
- Consequences: `trackers` needs full `opencv-python` instead of headless, so the CV image installs `libgl1` and `libglib2.0-0t64`. Licenses: `trackers` Apache-2.0, `supervision` MIT. Track ids are in `detections.json` (`track`), not yet in the `video.events` message (incidents with person ids come with FR-07). Demo video (60 s): 4 intervals by type → 20 with tracking → 10 with T = 2 s, about one per person; ids reset at clip cuts. A child in the frame counts as a head without a helmet — a model issue for E3, not tracking.

## 2026-12-17 — ONNX Runtime threads (laptop)
- Context: the PC proposed `intra_op_num_threads = cores − 1` (p95 tail with all 6 cores).
- Result (i5-1235U, `ml/results/bench_laptop.md`): the default (12 logical cores) is the fastest, 31.0 ms mean and 32.8 ms p95 at 640, no tail; fewer threads are slower.
- Chosen: setting `ORT_THREADS`, 0 = ONNX Runtime default. Default stays 0; on a CPU without spare cores (the PC) set cores − 1. Thread count is a parameter to report in E1.

## 2026-12-17 — Diagrams in TikZ; target database schema (PC)
- Context: Section 3 and the pre-defense slides need C4, sequence, state, ER and deployment diagrams; the laptop has no LaTeX.
- Options: PlantUML (needs a downloaded jar) / Mermaid (needs Node CLI) / TikZ with the MiKTeX already used for the thesis.
- Chosen: TikZ + `pgf-umlsd`, sources in `docs/diagrams/`, rendered PDF (thesis) and PNG 300 dpi (slides) committed in `docs/diagrams/out/` so the laptop needs no LaTeX. Same fonts and look as the thesis.
- Target schema (approved by the user): users table `app_user` (`user` is reserved in PostgreSQL); role as an enum column (three fixed roles) instead of a role table; required items of a zone as an array column `zone.required_items` instead of a `zone_rule` table; `violation` (uploaded videos, MVP) and `incident` (live cameras) stay separate tables.
- Consequences: when tables, queues or statuses change, update `seq_mvp_upload`, `state_job` and the MVP part of `er`.

## 2026-12-17 — CPU benchmark method and ONNX Runtime threads (PC)
- Context: the research slide and RQ1 need CPU speed of `ppe.onnx`; the same script must run on the laptop.
- Chosen: `ml/bench.py` times only `session.run` (batch 1, FP32, fixed random input, 50 warm-up + 1000 runs) with ONNX Runtime and numpy only. 416 px is the same weights exported with `imgsz=416` (`ml/weights/ppe-416.onnx`); accuracy at each size from Ultralytics val on the test split.
- Result (i5-9400F, `ml/results/bench_pc.md`): 640 — 34–38 ms, mAP50 0.973; 416 — 13–14 ms, mAP50 0.961. With the default thread count (all 6 cores) 15–22 % of frames stall on background load (p95 65 ms at 640); with 5 threads p95 is 38 ms and the mean is lower.
- Consequences: proposal for `cv/` — `intra_op_num_threads = cores − 1` (laptop to confirm on the i5-1235U with P/E cores). Pre/post-processing is not in these numbers; full-video speed is NFR-05 / E1.

## 2026-12-17 — Demo video for the pre-defense (laptop)
- Context: MVP check and NFR-05 need a 1-min 720p H.264 video with people with and without hard hats; own recording only after the pre-defense.
- Options: Pexels / Pixabay / Mixkit stock clips. Pixabay blocks scripted downloads; Mixkit gives 720p for personal use only (Mixkit Restricted License); Pexels clips download directly and are mostly 1080p/4K H.264.
- Chosen: `data/videos/demo-60s-720p.mp4` (not in git) = four Pexels clips joined with ffmpeg (1280x720, 25 fps, libx264 CRF 23, no audio, 60 s):
  1. 0–15.6 s — https://www.pexels.com/video/10294766/ — rebar work, everyone in hard hats (control, no violations expected).
  2. 15.6–28.2 s — https://www.pexels.com/video/8965307/ — worker takes the hard hat off (violation starts in the middle).
  3. 28.2–45.7 s — https://www.pexels.com/video/13921040/ (first 17.5 s) — concrete pour, crowd, mostly hard hats.
  4. 45.7–60 s — https://www.pexels.com/video/11733685/ — brick yard, people without hard hats.
- License: Pexels License — free use, no attribution required; do not sell unaltered copies, do not show identifiable people in an offensive way. Sources are still named here and in the thesis.
- Found while choosing clips: the model takes turbans, headscarves and caps for `helmet` (https://www.pexels.com/video/9227135/ gives no violations though nobody wears a hard hat) and misses some small heads in crowds. Hard Hat Workers has almost no such head coverings. Keep 9227135 as a case for E3 (head coverings).
- Consequences: real faces in a public demo — use the video only for the defense and the thesis; replace with own recording later.

## 2026-12-16 — First PPE dataset and training setup (PC)
- Context: FR-01 needs a real hard-hat model before the pre-defense; training on GTX 1650 Super (4 GB).
- Options: Hard Hat Workers versions on Roboflow: v14 head only (helmet relabelled to head) / v5 head+helmet / v10 raw all classes (head, helmet, person).
- Chosen: v10 `raw_AllClasses` (original images, 70/20/10 split), reduced to `head` and `helmet` by `ml/prepare_dataset.py`. `person` is dropped: 449 boxes in 4916 train images, far too sparse; people will come from a COCO model later. v14 cannot tell a head with a helmet from one without.
- License: Hard Hat Workers, Northeastern University – China via Roboflow, Public Domain. Model: YOLO11n (Ultralytics, AGPL-3.0, training only; the CV service runs ONNX without Ultralytics).
- Training: 640 px, batch 8, images cached in RAM. Batch 16 fills the 4 GB VRAM and spills into shared memory, ~5x slower (11.5 min per epoch). One-epoch smoke run: test mAP50 0.868 (head 0.837, helmet 0.898). Full run (2026-12-17): early stop after 113 epochs (3 h 40 min, ~2 min per epoch with batch 8), test mAP50 0.973, mAP50-95 0.681; details in `ml/results/train_hhw_yolo11n.md`.
- Consequences: export without NMS and dynamic axes (opset 17) as the CV service expects; class `head` = no hard hat.

## 2026-12-16 — Video processing pipeline (FR-01–FR-03)
- Context: MVP for the pre-defense; CPU only; NFR-05 (1-min 720p in ≤ 3 min).
- Chosen: backend stores the file in MinIO, then the DB row, then publishes `{jobId, bucket, objectKey}` to `video.jobs`; CV answers on `video.events` with `PROCESSING` and `DONE`/`FAILED` (plain JSON, camelCase). Status only moves forward (`VideoJobStatus.canMoveTo`), late or repeated events are ignored. CV analyses 5 frames/s (`SAMPLE_FPS`), writes per-frame boxes to `results/{id}/detections.json` and one snapshot per violation interval; hits of one type with gaps ≤ 1 s form one interval (no tracking yet, FR-04 replaces this). Browser gets the video and snapshots through presigned MinIO links, boxes through the backend.
- Upload check: extension + first bytes (`ftyp`/RIFF AVI); real decoding check in CV, reported as `FAILED` with a reason.
- Inference: ONNX Runtime with own letterbox/NMS code, no Ultralytics package at runtime (AGPL-3.0 stays in training only). Class names come from the ONNX metadata, mapping to violations in `cv/class_map.json`, so a new model needs no code change.
- CV worker: one job at a time; the job runs in a thread while the consumer thread keeps RabbitMQ heartbeats; ack after the result event is sent.
- Consequences: several people with the same violation at once give one interval until FR-04; frames are analysed at 5 fps, so boxes in the player update 5 times per second.

## 2026-12-16 — Versions and images
- Spring Boot 4.2 (not 3.x as in the plan: 3.x open-source support has ended), Jackson 3, Testcontainers 2. Python 3.12, React 19 + Vite 8 + TypeScript, React Router 7, Vitest.
- MinIO: the official `minio/minio` image is no longer published; `cgr.dev/chainguard/minio:latest` (built from source by Chainguard; only `latest` is free, so the version is not pinned). Alternatives if it disappears: RustFS, SeaweedFS (both S3-compatible).
- PostgreSQL in Compose is published on host port 5433 (`DB_PORT`), because the laptop already runs a local PostgreSQL on 5432.

## 2026-12-16 — Repository layout, build tools, Compose modes
- Context: monorepo for three services + ML; short time to the pre-defense; dev on a laptop (24 GB RAM, i5-1235U), training on a PC (GTX 1650 Super).
- Chosen: `backend/` (Maven, not Gradle — user's preference), `cv/`, `frontend/` (Vite), `ml/`, `infra/`, one `docker-compose.yml`. Default `docker compose up` = infrastructure only, services from the IDE for fast debugging; profile `app` = full system for demo and reproducibility (NFR-11). Backend packaging by layer: controller / service + service/impl / repository (+ repository/impl when needed).
- Consequences: two run modes must both stay working; CI builds every service.

## 2026-12-16 — Hardware roles
- PC (i5-9400F, no AVX-VNNI, 16 GB, GTX 1650 Super): training (CUDA), overnight runs, E1 stand "cheap old server".
- Laptop (i5-1235U with AVX-VNNI, Iris Xe, 24 GB): development with full Compose stack, second E1 stand (INT8 gain, OpenVINO on iGPU). U-series throttles: measure on mains power, max performance mode, and record it.

## 2026-11-19 — Initial stack (from the project plan)
- Context: CPU-only on-premise system, async video processing, roles and incidents, thesis category Full-Stack.
- Chosen: Spring Boot backend, FastAPI CV service, React + TypeScript frontend, PostgreSQL + Flyway, RabbitMQ, MinIO, Docker Compose. Detection models compared in E1 (YOLO family, YOLOX, RT-DETR) on PyTorch / ONNX Runtime / OpenVINO.
- Full justification and alternatives: `../../z/ext_plan_eng.md` section 7.
- Licenses to watch: Ultralytics is AGPL-3.0; SH17 is non-commercial only; YOLOX and RT-DETR are Apache-2.0.
