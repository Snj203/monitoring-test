# Results summary for the pre-defense (research slide)

State on 2026-12-17. One table per slide; every number links to its source file. Model: YOLO11n, classes `head` (no hard hat) and `helmet`, trained on Hard Hat Workers.

## 1. Accuracy (test split, 706 images, 2641 boxes)

| Class | Precision | Recall | mAP50 | Target (NFR-03) |
|---|---|---|---|---|
| head (no hard hat) | 0.938 | 0.939 | 0.967 | ≥ 0.80 |
| helmet | 0.955 | 0.949 | 0.978 | ≥ 0.80 |
| all | 0.946 | 0.944 | 0.973 | ≥ 0.80 |

Input 640 px. At 416 px mAP50 is 0.961 (−0.012). Source: `train_hhw_yolo11n.md`, `bench_pc.md`.

## 2. Speed on ordinary CPUs (ONNX Runtime, FP32, batch 1, network only)

| CPU | Input | Mean, ms | p95, ms | FPS |
|---|---|---|---|---|
| i5-9400F (2019 desktop, 6 cores) | 640 | 34.1 | 37.8 | 29.3 |
| i5-9400F | 416 | 13.4 | 14.9 | 74.6 |
| i5-1235U (2022 laptop, 15 W) | 640 | 31.0 | 32.8 | 32.3 |
| i5-1235U | 416 | 15.0 | 15.8 | 66.7 |

Best thread setting per machine: 5 of 6 cores on the PC (all 6 give a p95 tail of 65 ms), all 12 logical cores on the laptop. Target NFR-01: ≥ 10 FPS at 640 px. Even one core of the i5-9400F gives 11.4 FPS at 640. The service analyses 5 frames per second, so one CPU has room for several cameras (to be confirmed in E1). Source: `bench_pc.md`, `bench_laptop.md`.

## 3. Whole system on a 60 s 720p video (laptop, Docker Compose)

| Check | Result | Target |
|---|---|---|
| Processing time, MVP (17.12) | 24.4 s | NFR-05: ≤ 3 min |
| Processing time with tracking (FR-04) | 19 s | NFR-05: ≤ 3 min |
| Violations on the control clip (all workers in hard hats) | 0 | — |
| Violation intervals: per frame type → with tracking → tracking + T = 2 s | 4 → 20 → 10 (about one per person) | — |

The jump from 4 to 20 is expected: per-type intervals merge different people into one, tracking splits them per person. The time filter then removes short false hits. Source: `docs/traceability.md` (NFR-05), `docs/decisions.md` (FR-04), `docs/progress.md`.

## 4. Error analysis: `head` and `helmet` on the same head

| Confidence | Pairs on 706 test images | False violations (`head` on a helmet) | After cross-class suppression |
|---|---|---|---|
| 0.4 (service) | 3 | 5 | 0 pairs, 4 false violations, no extra misses |

Rare on the test split, more frequent on real videos: a domain shift, not a training defect. A post-processing rule fixes it at no cost. Source: `overlap_hhw.md`.

## Messages for the slide

- Accuracy is above the target: mAP50 0.973 against ≥ 0.80 (NFR-03, hard hat part).
- No GPU needed: 30 FPS on a 2019 desktop CPU and on a 15 W laptop CPU, 3× the target.
- A one-minute video is processed in under 25 s, about 7× faster than required.
- Tracking with a time filter turns raw detections into about one violation per person.

## Limits (for questions)

- The test split comes from the same dataset as training. Real videos show errors the test split does not: turbans, headscarves and caps taken for `helmet`, small heads in crowds missed, a child counted as a worker without a hard hat. Planned in E3.
- The vest is not in the model yet (FR-02 industrial set = hard hat + vest). The SH17 dataset is chosen, training after the pre-defense, target 26 Jan.
- The speed numbers measure the network only, without video decoding and post-processing. The end-to-end time is in table 3.
- The FR-04 acceptance check (±10 % of manual labels) needs labelled videos. It is part of E2.
