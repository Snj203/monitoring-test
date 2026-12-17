# CPU speed vs accuracy, YOLO11n head/helmet (PC, 2026-12-17)

Stand: Intel Core i5-9400F (6 cores, 6 threads, no SMT), ONNX Runtime 1.32.0, CPUExecutionProvider, FP32, batch 1.
Speed: `ml/bench.py`, 50 warm-up + 1000 timed runs of `session.run`, without pre/post-processing (raw rows in `bench_pc.csv`; the first rows with 200 runs are an earlier check).
Accuracy: Ultralytics val on the Hard Hat Workers test split (706 images), same weights `hhw-yolo11n.pt` at each input size.

| Input | Threads | Mean, ms | Median, ms | p95, ms | FPS | mAP50 | mAP50-95 | Recall |
|---|---|---|---|---|---|---|---|---|
| 640 | 6 (default) | 37.6 | 33.2 | 65.2 | 26.6 | 0.973 | 0.681 | 0.946 |
| 640 | 5 | 34.1 | 33.5 | 37.8 | 29.3 | | | |
| 640 | 4 | 35.1 | 34.8 | 38.5 | 28.5 | | | |
| 640 | 1 | 87.9 | 87.7 | 90.0 | 11.4 | | | |
| 416 | 6 (default) | 13.9 | 12.3 | 19.8 | 72.2 | 0.961 | 0.666 | 0.925 |
| 416 | 5 | 13.4 | 13.1 | 14.9 | 74.6 | | | |
| 416 | 4 | 14.1 | 13.9 | 15.6 | 71.0 | | | |
| 416 | 1 | 35.8 | 35.6 | 37.1 | 28.0 | | | |

Per class mAP50 at 640 / 416: head 0.967 / 0.951, helmet 0.978 / 0.971.

Notes:
- 416 is about 2.5x faster for −0.012 mAP50; recall drops 2 points (small, far heads are lost first).
- Default threads = all 6 cores. Then any background process that takes a core stalls the whole frame: 15–22 % of runs at 640 take over 50 ms, p95 is 65–80 ms. Leaving one core free (5 threads) removes the tail (p95 37.8 ms) and is even faster on average. Worth setting `intra_op_num_threads = cores − 1` in the CV service.
- Even one core at 640 gives 11.4 FPS; the service analyses 5 frames per second (`SAMPLE_FPS`, `cv/app/config.py`), so one 6-core CPU can serve several cameras. To be checked on full videos in E1.
- The model was trained at 640; the 416 file (`ml/weights/ppe-416.onnx`) is the same weights exported with `imgsz=416`.

Laptop: run the same script from `cv/.venv` with `--machine laptop --threads 0 1 --runs 1000` and the same two ONNX files. The i5-1235U has P- and E-cores, so also try a few thread counts.
