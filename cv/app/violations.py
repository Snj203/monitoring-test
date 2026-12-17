"""Rules that turn detections into violations, and grouping of per-frame hits into time intervals."""

import json
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from app.detector import Detection


def load_class_map(path: Path) -> dict[str, str]:
    """Load the mapping from model class names to violation types.

    Args:
        path: JSON file ``{"class name": "VIOLATION_TYPE"}``; keys starting with ``_`` are ignored.

    Returns:
        Mapping with lower-case class names.

    """
    raw = json.loads(Path(path).read_text(encoding="utf-8"))
    return {k.lower(): v for k, v in raw.items() if not k.startswith("_")}


def violation_type(detection: Detection, class_map: dict[str, str]) -> str | None:
    """Return the violation type for a detection, or ``None`` if the class is not a violation.

    Args:
        detection: One detection.
        class_map: Result of :func:`load_class_map`.

    Returns:
        Violation type such as ``NO_HARDHAT``, or ``None``.

    """
    return class_map.get(detection.cls_name.lower())


@dataclass
class Episode:
    """A violation seen on sampled frames with gaps no longer than ``max_gap_sec``.

    Attributes:
        item_type: Violation type.
        start_sec: Time of the first hit.
        end_sec: Time of the last hit.
        best_confidence: Highest confidence among hits.
        best_box: Normalized box ``[x1, y1, x2, y2]`` of that hit.
        best_frame: Frame of that hit, kept for the snapshot; ``None`` if not given.
        track_id: Track of the person (FR-04); ``None`` when tracking is off.

    """

    item_type: str
    start_sec: float
    end_sec: float
    best_confidence: float
    best_box: list[float]
    best_frame: Any = None
    track_id: int | None = None

    @property
    def duration_sec(self) -> float:
        """Time between the first and the last hit, in seconds."""
        return self.end_sec - self.start_sec


class EpisodeBuilder:
    """Merges per-frame hits into violation intervals while the video is read.

    Hits are grouped by ``(track_id, item_type)``: with tracking (FR-04) one person with one missing item
    gives one interval; without tracking (``track_id=None``) all people with the same violation share one.
    The time filter drops intervals shorter than ``min_duration_sec``, so a violation must last that long
    to count. Only the best frame of each open interval is kept in memory.
    """

    # sampled frame times are rounded to 1 ms, so 0.4 → 2.4 may come out as 1.9999999
    _EPS = 1e-6

    def __init__(self, max_gap_sec: float, min_duration_sec: float = 0.0):
        """Create an empty builder.

        Args:
            max_gap_sec: Hits of one group closer than this are merged into one interval.
            min_duration_sec: Time filter T; shorter intervals are dropped. 0 keeps every interval.

        """
        self._max_gap = max_gap_sec
        self._min_duration = min_duration_sec
        self._open: dict[tuple[int | None, str], Episode] = {}
        self._done: list[Episode] = []

    def add(self, t: float, item_type: str, confidence: float, box: list[float], frame: Any = None,
            track_id: int | None = None) -> None:
        """Add one hit. Hits must come in time order.

        Args:
            t: Frame time in seconds.
            item_type: Violation type.
            confidence: Detector confidence.
            box: Normalized box ``[x1, y1, x2, y2]``.
            frame: Optional frame to keep if this hit becomes the best one.
            track_id: Track of the person, or ``None`` without tracking.

        """
        key = (track_id, item_type)
        ep = self._open.get(key)
        if ep is not None and t - ep.end_sec <= self._max_gap:
            ep.end_sec = t
            if confidence > ep.best_confidence:
                ep.best_confidence, ep.best_box, ep.best_frame = confidence, box, frame
            return
        if ep is not None:
            self._close(ep)
        self._open[key] = Episode(item_type, t, t, confidence, box, frame, track_id)

    def finish(self) -> list[Episode]:
        """Close all intervals.

        Returns:
            Intervals that passed the time filter, ordered by start time.

        """
        for ep in self._open.values():
            self._close(ep)
        episodes, self._done, self._open = self._done, [], {}
        return sorted(episodes, key=lambda e: (e.start_sec, e.item_type, e.track_id or 0))

    def _close(self, ep: Episode) -> None:
        """Keep a finished interval if it passes the time filter.

        Args:
            ep: Interval that will get no more hits.

        """
        if ep.duration_sec + self._EPS >= self._min_duration:
            self._done.append(ep)
