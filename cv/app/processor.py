"""Video file processing: sample frames, detect, collect boxes for the player and violation intervals."""

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import cv2
import numpy as np

from app.detector import Detection, Detector
from app.tracking import Tracker
from app.violations import Episode, EpisodeBuilder, violation_type


class VideoDecodeError(Exception):
    """The file cannot be opened or has no readable frames."""


@dataclass
class VideoInfo:
    """Basic video metadata.

    Attributes:
        duration_sec: Length in seconds.
        fps: Frame rate.
        width: Frame width in pixels.
        height: Frame height in pixels.

    """

    duration_sec: float
    fps: float
    width: int
    height: int


@dataclass
class ProcessingResult:
    """Everything found in one video.

    Attributes:
        info: Video metadata.
        sample_fps: Rate at which frames were analysed.
        frames: Per sampled frame: time and boxes, for drawing in the player.
        episodes: Violation intervals with their best frames.

    """

    info: VideoInfo
    sample_fps: float
    frames: list[dict[str, Any]] = field(default_factory=list)
    episodes: list[Episode] = field(default_factory=list)

    def detections_document(self) -> dict[str, Any]:
        """Build the JSON document the frontend uses to draw boxes.

        Returns:
            Serializable dict with video size, sample rate and frames.

        """
        return {
            "version": 1,
            "width": self.info.width,
            "height": self.info.height,
            "sampleFps": self.sample_fps,
            "frames": self.frames,
        }


def normalize(box: tuple[float, float, float, float], width: int, height: int) -> list[float]:
    """Convert a pixel box to 0..1 of the frame size.

    Args:
        box: ``(x1, y1, x2, y2)`` in pixels.
        width: Frame width.
        height: Frame height.

    Returns:
        ``[x1, y1, x2, y2]`` rounded to 4 digits.

    """
    x1, y1, x2, y2 = box
    return [round(x1 / width, 4), round(y1 / height, 4), round(x2 / width, 4), round(y2 / height, 4)]


def process_video(path: Path, detector: Detector, class_map: dict[str, str], sample_fps: float,
                  max_gap_sec: float, min_duration_sec: float = 0.0,
                  tracker: Tracker | None = None) -> ProcessingResult:
    """Analyse a video file.

    Args:
        path: Local path to the video.
        detector: Object detector.
        class_map: Model class name to violation type.
        sample_fps: How many frames per second to analyse; lower is faster (NFR-05).
        max_gap_sec: Gap that still joins hits into one violation interval.
        min_duration_sec: Time filter T: violations shorter than this are dropped (FR-04); 0 = off.
        tracker: A new tracker for this video (FR-04); ``None`` groups violations by type only.

    Returns:
        Boxes per sampled frame and violation intervals.

    Raises:
        VideoDecodeError: If the file cannot be decoded.

    """
    cap = cv2.VideoCapture(str(path))
    if not cap.isOpened():
        raise VideoDecodeError("Video cannot be opened. The file may be damaged or use an unsupported codec.")
    try:
        fps = cap.get(cv2.CAP_PROP_FPS) or 25.0
        width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
        height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
        step = max(1, round(fps / sample_fps))
        builder = EpisodeBuilder(max_gap_sec, min_duration_sec)
        frames: list[dict[str, Any]] = []
        index = 0
        while True:
            if index % step != 0:
                if not cap.grab():
                    break
                index += 1
                continue
            ok, frame = cap.read()
            if not ok:
                break
            t = round(index / fps, 3)
            detections = detector.detect(frame)
            track_ids = tracker.update(detections, t) if tracker is not None else None
            frames.append({"t": t, "boxes": _collect(detections, track_ids, frame, t, width, height,
                                                       class_map, builder)})
            index += 1
        if not frames:
            raise VideoDecodeError("Video has no readable frames.")
        info = VideoInfo(round(index / fps, 3), fps, width, height)
        return ProcessingResult(info, round(fps / step, 3), frames, builder.finish())
    finally:
        cap.release()


def _collect(detections: list[Detection], track_ids: list[int | None] | None, frame: np.ndarray, t: float,
             width: int, height: int, class_map: dict[str, str],
             builder: EpisodeBuilder) -> list[dict[str, Any]]:
    """Convert detections of one frame to player boxes and feed violations to the builder.

    With tracking, a violation counts only on a confirmed track, so a box seen on one frame alone never
    becomes a violation.

    Args:
        detections: Detections on the frame.
        track_ids: Track id per detection, or ``None`` when tracking is off.
        frame: The frame, kept by the builder for snapshots.
        t: Frame time in seconds.
        width: Frame width.
        height: Frame height.
        class_map: Model class name to violation type.
        builder: Collects violation intervals.

    Returns:
        Boxes for the detections document.

    """
    boxes = []
    for i, d in enumerate(detections):
        box = normalize(d.box, width, height)
        vtype = violation_type(d, class_map)
        track = track_ids[i] if track_ids is not None else None
        if vtype is not None and (track_ids is None or track is not None):
            builder.add(t, vtype, d.confidence, box, frame, track)
        boxes.append({"cls": d.cls_name, "conf": round(d.confidence, 3), "box": box, "violation": vtype,
                      "track": track})
    return boxes


def render_snapshot(episode: Episode) -> bytes:
    """Draw the violation box on its best frame and encode it as JPEG.

    Args:
        episode: Interval with ``best_frame`` set.

    Returns:
        JPEG bytes.

    Raises:
        ValueError: If the episode has no frame.

    """
    if episode.best_frame is None:
        raise ValueError("Episode has no frame")
    img = episode.best_frame.copy()
    h, w = img.shape[:2]
    x1, y1, x2, y2 = (int(episode.best_box[0] * w), int(episode.best_box[1] * h),
                      int(episode.best_box[2] * w), int(episode.best_box[3] * h))
    cv2.rectangle(img, (x1, y1), (x2, y2), (0, 0, 255), 2)
    label = f"{episode.item_type} {episode.best_confidence:.2f}"
    cv2.putText(img, label, (x1, max(15, y1 - 6)), cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 0, 255), 1, cv2.LINE_AA)
    ok, buf = cv2.imencode(".jpg", img, [cv2.IMWRITE_JPEG_QUALITY, 85])
    if not ok:
        raise ValueError("JPEG encoding failed")
    return buf.tobytes()
