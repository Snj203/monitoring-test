# CPU speed, YOLO11n head/helmet (laptop, 2026-12-17)

Stand: Intel Core i5-1235U (2 P-cores with HT + 8 E-cores, 12 logical), on AC power, Windows "Balanced" plan, ONNX Runtime 1.32.0, CPUExecutionProvider, FP32, batch 1. Docker Compose stopped.
Method: same as the PC (`ml/bench.py`, 50 warm-up + 1000 timed runs of `session.run`, no pre/post-processing), run from `cv/.venv`. Raw rows in `bench_laptop.csv`. Accuracy is the same weights as on the PC, see `bench_pc.md`.

| Input | Threads | Mean, ms | p95, ms | FPS |
|---|---|---|---|---|
| 640 | default (12) | 31.0 | 32.8 | 32.3 |
| 640 | 10 | 34.1 | 35.4 | 29.3 |
| 640 | 8 | 36.3 | 40.9 | 27.5 |
| 640 | 6 | 37.3 | 38.7 | 26.8 |
| 640 | 4 | 42.9 | 44.6 | 23.3 |
| 640 | 2 | 41.8 | 43.0 | 23.9 |
| 640 | 1 | 70.9 | 75.7 | 14.1 |
| 416 | default (12) | 15.0 | 15.8 | 66.7 |
| 416 | 10 | 15.1 | 15.7 | 66.4 |
| 416 | 8 | 15.8 | 16.9 | 63.2 |
| 416 | 6 | 16.7 | 17.8 | 60.1 |
| 416 | 4 | 17.8 | 19.1 | 56.0 |
| 416 | 2 | 17.6 | 19.4 | 56.9 |
| 416 | 1 | 28.6 | 30.6 | 35.0 |

Notes:
- Unlike the PC, the default (all logical cores) is the fastest and has no p95 tail: p95 is within 2 ms of the mean. The PC tail came from a busy core stalling all 6 threads; here 12 logical cores leave room for background load.
- 2 and 4 threads give the same speed: the extra threads land on slow E-cores. 2 threads are probably the two P-cores; one P-core alone is 70.9 ms.
- The laptop (2022 mobile CPU, 15 W) is about as fast as the PC (2019 desktop, 65 W) at 640 with default threads: 31.0 vs 37.6 ms mean.
- Decision for `cv/`: `ORT_THREADS` setting, 0 = ONNX Runtime default; the PC can set cores − 1 (5). See `docs/decisions.md`.
