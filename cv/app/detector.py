"""Object detection with a YOLO model exported to ONNX, run on the CPU with ONNX Runtime."""

import ast
from dataclasses import dataclass
from pathlib import Path
from typing import Protocol

import cv2
import numpy as np


@dataclass(frozen=True)
class Detection:
    """One detected object.

    Attributes:
        cls_name: Class name from the model, e.g. ``helmet`` or ``head``.
        confidence: Score in 0..1.
        box: ``(x1, y1, x2, y2)`` in pixels of the original frame.

    """

    cls_name: str
    confidence: float
    box: tuple[float, float, float, float]


class Detector(Protocol):
    """Anything that finds objects on a BGR frame."""

    def detect(self, frame: np.ndarray) -> list[Detection]:
        """Find objects on one frame.

        Args:
            frame: BGR image, shape ``(H, W, 3)``.

        Returns:
            Detections after confidence filtering and NMS.

        """
        ...


@dataclass(frozen=True)
class Letterbox:
    """How a frame was resized and padded to the model input.

    Attributes:
        scale: Resize factor applied to the frame.
        pad_x: Left padding in model input pixels.
        pad_y: Top padding in model input pixels.

    """

    scale: float
    pad_x: float
    pad_y: float


def letterbox(frame: np.ndarray, size: int) -> tuple[np.ndarray, Letterbox]:
    """Resize keeping the aspect ratio and pad to a square, as during YOLO training.

    Args:
        frame: BGR image.
        size: Side of the square model input.

    Returns:
        The padded image and the transform needed to map boxes back.

    """
    h, w = frame.shape[:2]
    scale = min(size / h, size / w)
    new_w, new_h = round(w * scale), round(h * scale)
    resized = cv2.resize(frame, (new_w, new_h), interpolation=cv2.INTER_LINEAR)
    pad_x, pad_y = (size - new_w) / 2, (size - new_h) / 2
    top, left = round(pad_y - 0.1), round(pad_x - 0.1)
    out = cv2.copyMakeBorder(resized, top, size - new_h - top, left, size - new_w - left,
                             cv2.BORDER_CONSTANT, value=(114, 114, 114))
    return out, Letterbox(scale, left, top)


def postprocess(output: np.ndarray, names: list[str], lb: Letterbox, frame_shape: tuple[int, ...],
                conf_threshold: float, iou_threshold: float) -> list[Detection]:
    """Turn raw YOLOv8/YOLO11 output into detections on the original frame.

    Args:
        output: Model output of shape ``(1, 4 + num_classes, num_boxes)``; boxes are ``cx, cy, w, h``.
        names: Class names by index.
        lb: Transform from :func:`letterbox`.
        frame_shape: Shape of the original frame.
        conf_threshold: Minimum class score.
        iou_threshold: IoU threshold for per-class NMS.

    Returns:
        Detections sorted by confidence, highest first.

    Raises:
        ValueError: If the output shape does not match the number of classes.

    """
    pred = output[0]
    if pred.shape[0] != 4 + len(names):
        raise ValueError(f"Model output has {pred.shape[0]} rows, expected {4 + len(names)}")
    pred = pred.T
    scores = pred[:, 4:]
    class_ids = scores.argmax(axis=1)
    confidences = scores[np.arange(len(scores)), class_ids]
    keep = confidences >= conf_threshold
    if not keep.any():
        return []
    boxes, class_ids, confidences = pred[keep, :4], class_ids[keep], confidences[keep]

    h, w = frame_shape[:2]
    x1 = (boxes[:, 0] - boxes[:, 2] / 2 - lb.pad_x) / lb.scale
    y1 = (boxes[:, 1] - boxes[:, 3] / 2 - lb.pad_y) / lb.scale
    x2 = (boxes[:, 0] + boxes[:, 2] / 2 - lb.pad_x) / lb.scale
    y2 = (boxes[:, 1] + boxes[:, 3] / 2 - lb.pad_y) / lb.scale
    xyxy = np.stack([x1.clip(0, w), y1.clip(0, h), x2.clip(0, w), y2.clip(0, h)], axis=1)

    result: list[Detection] = []
    for cls in np.unique(class_ids):
        idx = np.where(class_ids == cls)[0]
        xywh = [[float(b[0]), float(b[1]), float(b[2] - b[0]), float(b[3] - b[1])] for b in xyxy[idx]]
        kept = cv2.dnn.NMSBoxes(xywh, confidences[idx].tolist(), conf_threshold, iou_threshold)
        for k in np.array(kept).flatten():
            i = idx[k]
            result.append(Detection(names[cls], float(confidences[i]), tuple(float(v) for v in xyxy[i])))
    return sorted(result, key=lambda d: d.confidence, reverse=True)


CONFLICTING_PAIRS: tuple[tuple[str, str], ...] = (("head", "helmet"),)
"""Class pairs that cannot both sit on one object: ``head`` means no hard hat, ``helmet`` means a hard hat."""


def iou(a: tuple[float, ...], b: tuple[float, ...]) -> float:
    """Intersection over union of two ``(x1, y1, x2, y2)`` boxes.

    Args:
        a: First box.
        b: Second box.

    Returns:
        IoU in 0..1; 0 for empty boxes.

    """
    iw = max(0.0, min(a[2], b[2]) - max(a[0], b[0]))
    ih = max(0.0, min(a[3], b[3]) - max(a[1], b[1]))
    inter = iw * ih
    union = (a[2] - a[0]) * (a[3] - a[1]) + (b[2] - b[0]) * (b[3] - b[1]) - inter
    return inter / union if union > 0 else 0.0


def suppress_cross_class(dets: list[Detection], iou_threshold: float,
                         pairs: tuple[tuple[str, str], ...] = CONFLICTING_PAIRS) -> list[Detection]:
    """Keep only the more confident box of every overlapping pair of conflicting classes.

    NMS runs per class, so a ``head`` box and a ``helmet`` box on one head both survive it,
    and the ``head`` box turns a worker in a hard hat into a violation. Measured on the
    Hard Hat Workers test split in ``ml/results/overlap_hhw.md`` (from ``ml/eval_overlap.py``).

    Args:
        dets: Detections after per-class NMS.
        iou_threshold: Boxes of a conflicting pair with IoU at or above this are one object;
            0 or less turns the suppression off.
        pairs: Class pairs that exclude each other.

    Returns:
        Detections without the suppressed boxes, sorted by confidence, highest first.

    """
    ordered = sorted(dets, key=lambda d: d.confidence, reverse=True)
    if iou_threshold <= 0:
        return ordered
    conflicts = {frozenset(p) for p in pairs}
    kept: list[Detection] = []
    for d in ordered:
        if any(frozenset((k.cls_name, d.cls_name)) in conflicts and iou(k.box, d.box) >= iou_threshold
               for k in kept):
            continue
        kept.append(d)
    return kept


def read_class_names(metadata: dict[str, str]) -> list[str]:
    """Read class names stored by the Ultralytics ONNX export.

    Args:
        metadata: Custom metadata of the ONNX model.

    Returns:
        Class names ordered by index.

    Raises:
        ValueError: If the model has no ``names`` metadata.

    """
    raw = metadata.get("names")
    if not raw:
        raise ValueError("Model has no 'names' metadata; export it with class names")
    parsed = ast.literal_eval(raw)
    return [parsed[i] for i in sorted(parsed)] if isinstance(parsed, dict) else list(parsed)


class OnnxYoloDetector:
    """YOLO detector on ONNX Runtime (CPU)."""

    def __init__(self, model_path: Path, input_size: int, conf_threshold: float, iou_threshold: float,
                 threads: int = 0, cross_class_iou: float = 0.0):
        """Load the model.

        Args:
            model_path: Path to the ``.onnx`` file.
            input_size: Side of the square model input, e.g. 640.
            conf_threshold: Minimum class score.
            iou_threshold: IoU threshold for NMS.
            threads: ONNX Runtime intra-op thread count; 0 keeps the default (all cores).
            cross_class_iou: IoU threshold for :func:`suppress_cross_class`; 0 turns it off.

        Raises:
            FileNotFoundError: If the model file does not exist.

        """
        import onnxruntime as ort

        if not Path(model_path).is_file():
            raise FileNotFoundError(f"Model file not found: {model_path}")
        opts = ort.SessionOptions()
        if threads > 0:
            opts.intra_op_num_threads = threads
        self._session = ort.InferenceSession(str(model_path), sess_options=opts,
                                             providers=["CPUExecutionProvider"])
        self._input_name = self._session.get_inputs()[0].name
        self.names = read_class_names(self._session.get_modelmeta().custom_metadata_map)
        self._size = input_size
        self._conf = conf_threshold
        self._iou = iou_threshold
        self._cross_iou = cross_class_iou

    def detect(self, frame: np.ndarray) -> list[Detection]:
        """Find objects on one frame.

        Args:
            frame: BGR image.

        Returns:
            Detections on the original frame, after per-class NMS and cross-class suppression.

        """
        img, lb = letterbox(frame, self._size)
        blob = cv2.dnn.blobFromImage(img, 1 / 255.0, swapRB=True)
        output = self._session.run(None, {self._input_name: blob})[0]
        dets = postprocess(output, self.names, lb, frame.shape, self._conf, self._iou)
        return suppress_cross_class(dets, self._cross_iou)
