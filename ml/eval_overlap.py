"""Measure how often the model puts both ``head`` and ``helmet`` on one head, and what a fix costs.

The CV service runs NMS per class, so a ``head`` box and a ``helmet`` box on the
same head both survive. A ``head`` box means NO_HARDHAT, so a person in a hard
hat can get a false violation. This script runs the model on the test split with
the service's own pre- and post-processing (``cv/app/detector.py``) and compares:

* ``per-class``: what the service does now;
* ``cross@T``: per-class NMS, then of every ``head``/``helmet`` pair with IoU >= T
  only the more confident box is kept.

For each mode and confidence threshold it counts conflicting pairs left in the
output and matches predictions to ground truth (IoU >= 0.5, greedy by score):
precision and recall per class, plus "false violations" (a predicted ``head``
on a ground-truth ``helmet``) and "missed violations" (a ground-truth ``head``
with no predicted ``head``).

Example:
    .venv/Scripts/python.exe eval_overlap.py weights/ppe.onnx datasets/hhw-head-helmet/test
"""

from __future__ import annotations

import argparse
import sys
from dataclasses import dataclass, field
from pathlib import Path

import cv2
import onnxruntime as ort

ML_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(ML_DIR.parent / "cv"))

from app.detector import Detection, letterbox, postprocess, read_class_names  # noqa: E402

MATCH_IOU = 0.5
SERVICE_NMS_IOU = 0.5  # cv/app/config.py iou_threshold
PAIR = ("head", "helmet")


@dataclass
class Counts:
    """Totals for one mode and confidence threshold.

    Attributes:
        tp: True positives per class.
        fp: False positives per class.
        fn: False negatives per class.
        false_violations: Predicted ``head`` matched to a ground-truth ``helmet``.
        missed_violations: Ground-truth ``head`` boxes left without a predicted ``head``.
        conflict_pairs: ``head``/``helmet`` pairs with IoU >= 0.5 left in the output.
        conflict_images: Images with at least one such pair.

    """

    tp: dict[str, int] = field(default_factory=lambda: {c: 0 for c in PAIR})
    fp: dict[str, int] = field(default_factory=lambda: {c: 0 for c in PAIR})
    fn: dict[str, int] = field(default_factory=lambda: {c: 0 for c in PAIR})
    false_violations: int = 0
    missed_violations: int = 0
    conflict_pairs: int = 0
    conflict_images: int = 0


def parse_args() -> argparse.Namespace:
    """Read command-line options.

    Returns:
        Parsed options: model, split folder, thresholds, output file.

    """
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("model", type=Path, help="ONNX model with class names in metadata.")
    p.add_argument("split", type=Path, help="Folder with images/ and labels/ (YOLO format).")
    p.add_argument("--conf", type=float, nargs="+", default=[0.25, 0.4, 0.5],
                   help="Confidence thresholds to try; the service uses 0.4.")
    p.add_argument("--cross-iou", type=float, nargs="+", default=[0.3, 0.5, 0.7],
                   help="IoU thresholds for head/helmet suppression.")
    p.add_argument("--out", type=Path, default=ML_DIR / "results" / "overlap_hhw.md",
                   help="Markdown file for the results table.")
    return p.parse_args()


def iou(a: tuple[float, ...], b: tuple[float, ...]) -> float:
    """Intersection over union of two ``(x1, y1, x2, y2)`` boxes.

    Args:
        a: First box.
        b: Second box.

    Returns:
        IoU in 0..1.

    """
    iw = max(0.0, min(a[2], b[2]) - max(a[0], b[0]))
    ih = max(0.0, min(a[3], b[3]) - max(a[1], b[1]))
    inter = iw * ih
    union = (a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - inter
    return inter / union if union > 0 else 0.0


def suppress_cross_class(dets: list[Detection], iou_threshold: float) -> list[Detection]:
    """Keep only the more confident box of every overlapping ``head``/``helmet`` pair.

    Args:
        dets: Detections after per-class NMS.
        iou_threshold: Pairs with IoU at or above this are treated as one head.

    Returns:
        Detections without the suppressed boxes, sorted by confidence.

    """
    ordered = sorted(dets, key=lambda d: d.confidence, reverse=True)
    kept: list[Detection] = []
    for d in ordered:
        if d.cls_name in PAIR and any(
            k.cls_name in PAIR and k.cls_name != d.cls_name and iou(k.box, d.box) >= iou_threshold
            for k in kept
        ):
            continue
        kept.append(d)
    return kept


def read_labels(path: Path, names: list[str], w: int, h: int) -> list[tuple[str, tuple[float, ...]]]:
    """Read YOLO labels of one image as pixel boxes.

    Args:
        path: ``.txt`` label file; a missing file means no objects.
        names: Class names by index.
        w: Image width.
        h: Image height.

    Returns:
        ``(class name, (x1, y1, x2, y2))`` per object.

    """
    if not path.is_file():
        return []
    out = []
    for line in path.read_text().split("\n"):
        parts = line.split()
        if len(parts) != 5:
            continue
        c, cx, cy, bw, bh = int(parts[0]), *map(float, parts[1:])
        out.append((names[c], ((cx - bw / 2) * w, (cy - bh / 2) * h, (cx + bw / 2) * w, (cy + bh / 2) * h)))
    return out


def score_image(dets: list[Detection], gts: list[tuple[str, tuple[float, ...]]], counts: Counts) -> None:
    """Match one image's detections to ground truth and add the result to the totals.

    Args:
        dets: Final detections of the image.
        gts: Ground-truth objects of the image.
        counts: Totals to update in place.

    """
    for cls in PAIR:
        preds = sorted((d for d in dets if d.cls_name == cls), key=lambda d: d.confidence, reverse=True)
        free = [i for i, g in enumerate(gts) if g[0] == cls]
        for d in preds:
            best, best_iou = None, MATCH_IOU
            for i in free:
                v = iou(d.box, gts[i][1])
                if v >= best_iou:
                    best, best_iou = i, v
            if best is None:
                counts.fp[cls] += 1
                if cls == "head" and any(g[0] == "helmet" and iou(d.box, g[1]) >= MATCH_IOU for g in gts):
                    counts.false_violations += 1
            else:
                counts.tp[cls] += 1
                free.remove(best)
        counts.fn[cls] += len(free)
        if cls == "head":
            counts.missed_violations += len(free)

    heads = [d for d in dets if d.cls_name == "head"]
    helmets = [d for d in dets if d.cls_name == "helmet"]
    pairs = sum(1 for a in heads for b in helmets if iou(a.box, b.box) >= MATCH_IOU)
    counts.conflict_pairs += pairs
    counts.conflict_images += pairs > 0


def ratio(a: int, b: int) -> str:
    """Format ``a / b`` with three decimals, or a dash when ``b`` is zero.

    Args:
        a: Numerator.
        b: Denominator.

    Returns:
        The formatted value.

    """
    return f"{a / b:.3f}" if b else "-"


def main() -> None:
    """Run the model once per image, score every mode and threshold, print and save the table."""
    args = parse_args()
    session = ort.InferenceSession(str(args.model), providers=["CPUExecutionProvider"])
    inp = session.get_inputs()[0]
    size = inp.shape[2]
    names = read_class_names(session.get_modelmeta().custom_metadata_map)
    if not set(PAIR) <= set(names):
        raise SystemExit(f"model classes {names} do not contain {PAIR}")

    images = sorted(p for p in (args.split / "images").iterdir() if p.suffix.lower() in {".jpg", ".jpeg", ".png"})
    modes = [("per-class", None)] + [(f"cross@{t:g}", t) for t in args.cross_iou]
    counts = {(m, c): Counts() for m, _ in modes for c in args.conf}
    gt_total = {c: 0 for c in PAIR}

    for n, path in enumerate(images, 1):
        frame = cv2.imread(str(path))
        h, w = frame.shape[:2]
        gts = read_labels(args.split / "labels" / f"{path.stem}.txt", names, w, h)
        for cls, _ in gts:
            if cls in gt_total:
                gt_total[cls] += 1
        img, lb = letterbox(frame, size)
        blob = cv2.dnn.blobFromImage(img, 1 / 255.0, swapRB=True)
        output = session.run(None, {inp.name: blob})[0]
        for conf in args.conf:
            base = postprocess(output, names, lb, frame.shape, conf, SERVICE_NMS_IOU)
            for mode, t in modes:
                dets = base if t is None else suppress_cross_class(base, t)
                score_image(dets, gts, counts[(mode, conf)])
        if n % 100 == 0:
            print(f"{n}/{len(images)} images")

    header = ("| conf | mode | head P | head R | helmet P | helmet R | false viol. | missed viol. "
              "| conflict pairs | images w/ conflict |")
    lines = [
        f"# head/helmet overlap: `{args.model.name}` on `{args.split.as_posix()}`",
        "",
        f"{len(images)} images, ground truth: {gt_total['head']} head, {gt_total['helmet']} helmet. "
        f"Input {size}px, service NMS IoU {SERVICE_NMS_IOU}, match IoU {MATCH_IOU}.",
        "False viol. = predicted `head` on a ground-truth `helmet` (worker in a hard hat flagged). "
        "Missed viol. = ground-truth `head` without a predicted `head`. "
        "Conflict pairs = `head` and `helmet` boxes with IoU >= 0.5 left in the output.",
        "",
        header,
        "|---" * (header.count("|") - 1) + "|",
    ]
    for conf in args.conf:
        for mode, _ in modes:
            k = counts[(mode, conf)]
            lines.append(
                f"| {conf:g} | {mode} | {ratio(k.tp['head'], k.tp['head'] + k.fp['head'])} "
                f"| {ratio(k.tp['head'], k.tp['head'] + k.fn['head'])} "
                f"| {ratio(k.tp['helmet'], k.tp['helmet'] + k.fp['helmet'])} "
                f"| {ratio(k.tp['helmet'], k.tp['helmet'] + k.fn['helmet'])} "
                f"| {k.false_violations} | {k.missed_violations} | {k.conflict_pairs} | {k.conflict_images} |"
            )
    text = "\n".join(lines) + "\n"
    print(text)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(text, encoding="utf-8")
    print(f"Saved to {args.out}")


if __name__ == "__main__":
    main()
