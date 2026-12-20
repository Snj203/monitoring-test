# Model weights

Not in git. Put the exported ONNX model here as `ppe.onnx` (or set `MODEL_FILE` in `.env`).
The CV service reads class names from the model metadata and maps them to violations with `cv/class_map.json`.
Trained on the PC with `ml/train.py` (results in `ml/results/`).
