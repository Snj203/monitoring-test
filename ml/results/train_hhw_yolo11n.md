# Training: YOLO11n on Hard Hat Workers (head / helmet)

- Date: 2026-12-17, PC (i5-9400F, GTX 1650 Super 4 GB), `ml/train.py`, Ultralytics 8.4.240, torch 2.11 CUDA 12.8.
- Data: Hard Hat Workers v10 raw, classes `head`, `helmet` (`ml/prepare_dataset.py`); train 4916 / valid 1413 / test 706 images.
- Settings: pretrained `yolo11n.pt`, 640 px, batch 8, cache RAM, seed 0, patience 20, time budget 10 h.
- Run: stopped early after 113 epochs (3 h 40 min), best epoch 93 (val mAP50-95 0.676).

Test split (706 images, 2641 boxes):

| Class | Precision | Recall | mAP50 | mAP50-95 |
|---|---|---|---|---|
| all | 0.946 | 0.944 | 0.973 | 0.681 |
| head (no hard hat) | 0.938 | 0.939 | 0.967 | 0.680 |
| helmet | 0.955 | 0.949 | 0.978 | 0.683 |

GPU inference (PyTorch, 640): 4.3 ms per image. CPU speed: see `bench` results (todo).

Export: `ml/weights/hhw-yolo11n.onnx` = `ppe.onnx`, opset 17, input 1x3x640x640, output 1x6x8400, names in metadata {0: head, 1: helmet}.
Raw logs and curves: `ml/runs/hhw-yolo11n/` (not in git).
