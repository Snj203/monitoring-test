# Traceability matrix

Requirement → architecture component → code → test → evaluation. Requirements text: `../../z/ext_plan_eng.md` sections 4–5. Status: `—` not started, `wip`, `done`.

Update the row when a feature is finished (`/feature`, `/wrap`). Checked by the `trace-checker` agent.

## Functional requirements (core)

| ID | Short name | Component | Code | Test | Evaluation | Status |
|---|---|---|---|---|---|---|
| FR-01 | Video upload, async processing | backend, cv, RabbitMQ, MinIO | `VideoJobController`, `VideoJobServiceImpl`, `VideoFileValidator`, `cv/app/worker.py`, `cv/app/jobs.py`, `UploadForm.tsx` | `VideoJobFlowIntegrationTest`, `VideoFileValidatorTest`, `VideoJobStatusTest`, `cv/tests/test_jobs.py`, `UploadForm.test.tsx`; e2e `UploadTest`, `VideoListTest` | NFR-05 | done |
| FR-02 | Detection: industrial / sanitary sets | cv, ml | `cv/app/detector.py` (ONNX Runtime, per-class NMS + `suppress_cross_class` for `head`/`helmet`), `cv/app/violations.py`, `cv/class_map.json`; model `ml/train.py` → `ml/weights/ppe.onnx` (YOLO11n, `head`/`helmet`) | `cv/tests/test_detector.py`, `test_violations.py`, `test_processor.py`; `ml/eval_overlap.py` | E1, E3; test mAP50 0.973 (`ml/results/train_hhw_yolo11n.md`) | wip (hard hat done: model trained, pipeline works; vest needs SH17 + NO_VEST logic, after the pre-defense; sanitary set — later) |
| FR-03 | Result view with boxes and violations | frontend, backend | `VideoResultPage.tsx`, `VideoPlayer.tsx`, `ViolationList.tsx`, `GET /api/videos/{id}`, `/detections` | `VideoResultPage.test.tsx` (click → `currentTime`), `VideoJobFlowIntegrationTest`; e2e `VideoResultTest` (full CV run to DONE, not found) | | done |
| FR-04 | Tracking + time threshold | cv | `cv/app/tracking.py` (ByteTrack, `trackers`), `EpisodeBuilder` in `cv/app/violations.py`, `cv/app/processor.py`; settings `TRACKING_ENABLED`, `MIN_VIOLATION_SEC` | `cv/tests/test_tracking.py` (one interval per person, short false hits dropped, E2 modes), `test_violations.py` | E2 (±10% of manual labels on reference videos) | wip (code and unit tests done; acceptance check needs labelled videos, E2) |
| FR-05 | Login, roles, server-side checks | backend | | | | — |
| FR-06 | User management | backend, frontend | | | | — |
| FR-07 | Incident log, statuses, history | backend, frontend | | | | — |
| FR-08 | Cameras (RTSP / webcam), status | backend, cv | | | | — |
| FR-09 | Live view with boxes | cv, frontend | | | | — |
| FR-10 | Incidents from live cameras | cv, backend | | | NFR-02 | — |
| FR-11 | Zones, required items, templates | backend, cv, frontend | | | E2 | — |
| FR-12 | Telegram notifications | backend | | | E4 | — |
| FR-13 | Dashboard | backend, frontend | | | | — |
| FR-14 | Face blurring | cv | | | NFR-08 | — |
| FR-15 | Snapshot retention | backend | | | | — |
| FR-16 | Audit log | backend | | | | — |
| FR-17 | Kyrgyz and Russian UI | frontend | | | | — |

## Non-functional requirements

| ID | Quality | Target | Measured by | Result | Status |
|---|---|---|---|---|---|
| NFR-01 | Performance | ≥ 10 fps, 640 px, 4 vCPU | E1 | | — |
| NFR-02 | Latency | Telegram ≤ 5 s p95 | E4 | | — |
| NFR-03 | Accuracy | mAP@0.5 ≥ 0.80 (hard hat, vest, head cover, mask) | E1 | | — |
| NFR-04 | False alarms | ≤ 2/h per camera, ≥ 2× fewer than without tracking | E2 | | — |
| NFR-05 | File processing | 1 min 720p ≤ 3 min on CPU | measurement | 2026-12-17, laptop i5-1235U, Compose `--profile app`, YOLO11n ONNX 640, 5 fps: 60 s 720p video processed in 24.4 s (upload to DONE 26 s); video and sources in `decisions.md` | done (MVP check; repeat on the old-CPU stand in E1) |
| NFR-06 | Reliability | no lost events when backend is down | integration test | | — |
| NFR-07 | Security | HTTPS, bcrypt, encrypted camera passwords, ZAP no High | ZAP + tests | | — |
| NFR-08 | Privacy | ≤ 5% faces missed, 30-day retention | test set | | — |
| NFR-09 | Usability | SUS ≥ 70 | E5 | | — |
| NFR-10 | Accessibility | Lighthouse ≥ 90, keyboard | Lighthouse / axe | | — |
| NFR-11 | Reproducibility | clean machine, one command, ≤ 15 min | clean VM | | — |
| NFR-12 | Maintainability | backend business logic coverage ≥ 70% | JaCoCo | | — |
