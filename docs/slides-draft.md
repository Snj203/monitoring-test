# Pre-defense slides — draft

Pre-defense 22–23 Dec 2026. Graded on presentation, MVP and research (`../../z/predefence.txt`). Order: problem and research → goal and RQ → architecture → MVP demo → plan. Aim for about 10 minutes; cut slides 3 and 11 first if the limit is shorter.

Each slide: what goes on it, the picture, and a short note for the talk. Numbers come from `ml/results/` and `docs/traceability.md`; screenshots from `data/screenshots/` (not in git), diagrams from `docs/diagrams/out/`.

## 1. Title

- System for monitoring occupational safety and sanitary compliance at production sites
- Name, group; supervisor (placeholder); Ala-Too International University, FEI; December 2026

## 2. Problem

- Kyrgyzstan, Jan–Sep 2025: 135 people injured at work, 51 of them died; 935 inspections for the whole country (Ministry of Labour)
- Missing PPE is a common cause of serious injuries on construction sites and in plants
- Food production: broken sanitary rules → contaminated batches, recalls, fines
- Sites already have cameras, but nobody watches them all the time

Picture: one frame from the demo video with a worker without a hard hat (`data/screenshots/03-no-hardhat-21s.png`, cropped).

Note: inspections are rare and manual; the cameras are there but unused for safety.

## 3. Existing solutions and the gap

| Solution | Limitation |
|---|---|
| Intenseye, Protex AI, viAct | subscription, cloud, own devices on site |
| Hikvision DeepinView | new AI cameras, one algorithm per camera |
| Amazon Rekognition PPE | cloud, frames leave the company |
| Smart Technologies (KG) | wearable sensors on every worker |
| Open-source on GitHub | detection only, no rules, incidents or alerts |

Gap: no on-premise system for ordinary hardware without a GPU that turns detections into incidents; studies report accuracy on GPUs and single images, not alert quality.

## 4. Goal and research questions

- Goal: a web system that finds missing safety and sanitary items on existing cameras, on a CPU-only server, and turns them into incidents for a responsible person
- RQ1: can a CPU-only system reach mAP@0.5 ≥ 0.80 and ≥ 10 fps per camera on affordable hardware?
- RQ2: how much do person tracking and a time filter reduce false alarms, and what delay do they add?
- RQ3: what losses can early detection help avoid, compared with the cost of the system?

Note: industrial set (hard hat, vest) first, sanitary set (head cover, mask, gloves) after it works end to end. A person confirms every violation; no face recognition.

## 5. Requirements and scope

- Core: video upload and processing, detection, result view, tracking + time filter, roles, incident log, cameras and live view, zones and rules, Telegram alerts, dashboard, face blur, KG/RU interface (FR-01–FR-17)
- Key targets: ≥ 10 fps per camera on 4 vCPU (NFR-01), mAP@0.5 ≥ 0.80 (NFR-03), ≤ 2 false alarms per hour per camera (NFR-04), 1 min of 720p video processed in ≤ 3 min (NFR-05)
- Users: safety officer, sanitary officer, site manager, administrator

Note: by the pre-defense — FR-01–FR-04; by 26 Jan — about half of the code (FR-01–FR-10).

## 6. Architecture

Picture: `docs/diagrams/out/c4_container.png` (dashed = after the MVP).

- React web UI → Spring Boot backend (REST, roles, incidents) → RabbitMQ → Python CV service (ONNX Runtime, ByteTrack)
- PostgreSQL for data, MinIO for videos and snapshots
- Everything in Docker Compose: one command on a company's own server

Note: services talk only through the queue, so the CV service can be scaled or moved to another machine; video never leaves the company.

## 7. MVP: what works

Picture: `docs/diagrams/out/seq_mvp_upload.png`.

- FR-01: upload (MP4/MOV/AVI, up to 500 MB) → MinIO → queue → CV service → statuses
- FR-02: hard hat detection with our trained model (`head` / `helmet`)
- FR-03: result page — video with boxes, list of violations with snapshots, click → jump to the moment
- FR-04: one violation per person — ByteTrack + time filter T = 2 s
- Tests: backend 13 (Testcontainers), CV 32, frontend 10; CI on every push

## 8. Demo

Live: open http://localhost:3000, upload `demo-60s-720p.mp4`, wait ~20 s, click violations.
Backup: `data/demo-backup.mp4` (1 min screen recording of the same steps).
Fallback pictures: `data/screenshots/02-result.png`, `05-group-54s.png`.

Note: the demo video is four open Pexels clips joined into one minute. Point at the first clip (0:00–0:15, everyone in hard hats): no violations there. Then the worker taking the hard hat off (0:21), the concrete pour crowd (0:28–0:34) and the brick yard without hard hats (0:47–1:00). In the brick yard, a turban is taken for a hard hat and a child counts as a head — say it before someone asks (slide 11).

## 9. Research: data and model

- Dataset: Hard Hat Workers (public domain), classes `head` (no hard hat) and `helmet`; 4916 train / 1413 val / 706 test images
- Model: YOLO11n, trained on the PC GPU (GTX 1650 Super), 113 epochs, 3 h 40 min
- Test split: mAP@0.5 0.973 (head 0.967, helmet 0.978), mAP@0.5:0.95 0.681 — above the 0.80 target (NFR-03) for the hard hat

Picture: a small table with these numbers (source `ml/results/train_hhw_yolo11n.md`).

## 10. Research: speed on a CPU

| CPU | Input | Mean, ms | FPS (model only) | mAP@0.5 |
|---|---|---|---|---|
| i5-9400F (desktop, 2019) | 640 | 34.1 (5 threads) | 29 | 0.973 |
| i5-9400F | 416 | 13.4 (5 threads) | 75 | 0.961 |
| i5-1235U (laptop, 2022) | 640 | 31.0 | 32 | 0.973 |
| i5-1235U | 416 | 15.0 | 67 | 0.961 |

- Whole system in Docker on the laptop: 60 s of 720p video processed in about 20–25 s, NFR-05 needs ≤ 3 min
- 416 input is ~2.5× faster for −0.012 mAP@0.5; it loses small, distant heads first

Note: sources `ml/results/bench_pc.md`, `bench_laptop.md`. On the PC all 6 threads give a p95 tail (65 ms), 5 threads remove it — a deployment setting (`ORT_THREADS`). Full E1 (OpenVINO, INT8, 4 vCPU VPS) — February.

## 11. Research: first findings

- Per-class NMS can leave both `head` and `helmet` on one head → false violation. Fix: keep the more confident box of such a pair; on the test split conflicting pairs 3 → 0, false violations 5 → 4, no extra misses
- Tracking (RQ2, first look on the demo video): violations grouped only by type — 4 intervals that mix people; per person with ByteTrack — 20; with T = 2 s — 10, about one per real person. Proper measurement (E2) needs hand-labelled videos
- Limits seen on real videos: turbans and caps taken for hard hats, small heads in crowds missed, a track is lost at a cut. Input for E3 and the next dataset

## 12. Plan

| When | Code | Research / text |
|---|---|---|
| 24 Dec – 26 Jan | roles and login, users, incident log, cameras (RTSP) and live view (FR-05–FR-10); vest model (SH17) | fixes after the pre-defense |
| Feb – Mar | zones and rules, Telegram alerts, dashboard, face blur; sanitary set | E1 (models × runtimes × INT8), E2 (tracking + filter), E3 |
| Apr | tests, deployment on a VPS for the committee | E4 latency, E5 user test (SUS), M1 economics |

## 13. Questions

Thank you.

## Likely questions (prepare answers, not for the slides)

- Why CPU only? Cost and data: small companies have no GPU servers and do not want video in the cloud; RQ1 checks if it is enough. Numbers on slide 10.
- Why YOLO11n and not a larger model? Smallest model that already passes the accuracy target on the test split; larger ones are compared in E1. Ultralytics is AGPL-3.0 — noted in `docs/decisions.md`.
- 0.973 is on the test split; how good is it on real video? Lower: domain shift (headwear, crowds, angles). That is why E3 and own staged recordings are planned; slide 11 shows the known errors.
- Where is the vest? Hard Hat Workers has no vest class; SH17 has `safety-vest` and `person`, training after the pre-defense, NO_VEST = person without a vest box. Deadline 26 Jan.
- Privacy and ethics? No face recognition, faces blurred on snapshots (FR-14), retention limit (FR-15), a person confirms each violation, data stays on site.
- How do you measure false alarms (RQ2)? E2: hand-labelled start and end of every violation on staged videos; false alarms per hour, event recall and alert delay for T = 1, 2, 3, 5 s.
- Why Spring Boot + Python and not one language? Backend in the stack I know best; CV ecosystem (ONNX Runtime, trackers) is Python; they meet only through RabbitMQ.
- How is the economic effect estimated (RQ3)? Model M1: avoided losses = accidents × share related to PPE × reduction × average cost; three company types, three scenarios.
