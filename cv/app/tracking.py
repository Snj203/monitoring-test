"""Tracking of heads across sampled frames (FR-04) with ByteTrack from the ``trackers`` package.

The model has no ``person`` class, so the tracked object is the head box (``head`` or ``helmet``). Matching
ignores the class: the same head can be ``head`` on one frame and ``helmet`` on the next.
"""

from typing import Protocol

import numpy as np
import supervision as sv

from app.detector import Detection


class Tracker(Protocol):
    """Anything that gives detections of consecutive frames stable ids."""

    def update(self, detections: list[Detection], t: float) -> list[int | None]:
        """Match the detections of one frame to the tracks.

        Args:
            detections: Detections of the frame.
            t: Frame time in seconds; frames must come in time order.

        Returns:
            Track id per detection, in the same order; ``None`` while a track is not confirmed yet.

        """
        ...


class ByteTrackHeadTracker:
    """ByteTrack (Zhang et al., 2022) on head boxes; one instance per video or camera stream."""

    def __init__(self, sample_fps: float, lost_sec: float, high_conf: float):
        """Create an empty tracker.

        Args:
            sample_fps: Rate of the analysed frames.
            lost_sec: How long a track without matches is kept before it is dropped.
            high_conf: Boxes at or above this start new tracks; lower boxes only extend existing tracks
                (second ByteTrack stage).

        """
        from trackers import ByteTrackTracker

        self._tracker = ByteTrackTracker(
            # the library counts this buffer in frames of a 30 fps video
            lost_track_buffer=max(1, round(lost_sec * 30)),
            frame_rate=sample_fps,
            track_activation_threshold=high_conf,
            high_conf_det_threshold=high_conf,
            minimum_consecutive_frames=2,
        )

    def update(self, detections: list[Detection], t: float) -> list[int | None]:
        """Match the detections of one frame to the tracks.

        Args:
            detections: Detections of the frame; an empty list still ages the tracks.
            t: Frame time in seconds.

        Returns:
            Track id per detection, in the same order; ``None`` for boxes not yet confirmed
            (a new track needs two frames in a row).

        """
        n = len(detections)
        dets = sv.Detections(
            xyxy=np.array([d.box for d in detections], dtype=np.float32).reshape(n, 4),
            confidence=np.array([d.confidence for d in detections], dtype=np.float32),
            class_id=np.zeros(n, dtype=int),
            data={"idx": np.arange(n)},
        )
        out = self._tracker.update(dets, timestamp=t)
        ids: list[int | None] = [None] * n
        for i, tid in zip(out.data["idx"], out.tracker_id, strict=True):
            if tid >= 0:
                ids[int(i)] = int(tid)
        return ids
