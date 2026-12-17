# head/helmet overlap: `ppe.onnx` on `datasets/hhw-head-helmet/test`

706 images, ground truth: 726 head, 1915 helmet. Input 640px, service NMS IoU 0.5, match IoU 0.5.
False viol. = predicted `head` on a ground-truth `helmet` (worker in a hard hat flagged). Missed viol. = ground-truth `head` without a predicted `head`. Conflict pairs = `head` and `helmet` boxes with IoU >= 0.5 left in the output.

| conf | mode | head P | head R | helmet P | helmet R | false viol. | missed viol. | conflict pairs | images w/ conflict |
|---|---|---|---|---|---|---|---|---|---|
| 0.25 | per-class | 0.890 | 0.957 | 0.920 | 0.969 | 5 | 31 | 7 | 7 |
| 0.25 | cross@0.3 | 0.892 | 0.955 | 0.921 | 0.968 | 4 | 33 | 0 | 0 |
| 0.25 | cross@0.5 | 0.892 | 0.955 | 0.921 | 0.968 | 4 | 33 | 0 | 0 |
| 0.25 | cross@0.7 | 0.892 | 0.955 | 0.921 | 0.968 | 4 | 33 | 0 | 0 |
| 0.4 | per-class | 0.923 | 0.939 | 0.945 | 0.955 | 5 | 44 | 3 | 3 |
| 0.4 | cross@0.3 | 0.924 | 0.939 | 0.946 | 0.954 | 4 | 44 | 0 | 0 |
| 0.4 | cross@0.5 | 0.924 | 0.939 | 0.946 | 0.954 | 4 | 44 | 0 | 0 |
| 0.4 | cross@0.7 | 0.924 | 0.939 | 0.946 | 0.954 | 4 | 44 | 0 | 0 |
| 0.5 | per-class | 0.939 | 0.931 | 0.958 | 0.940 | 3 | 50 | 0 | 0 |
| 0.5 | cross@0.3 | 0.939 | 0.931 | 0.958 | 0.940 | 3 | 50 | 0 | 0 |
| 0.5 | cross@0.5 | 0.939 | 0.931 | 0.958 | 0.940 | 3 | 50 | 0 | 0 |
| 0.5 | cross@0.7 | 0.939 | 0.931 | 0.958 | 0.940 | 3 | 50 | 0 | 0 |
