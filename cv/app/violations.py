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

    """

    item_type: str
    start_sec: float
    end_sec: float
    best_confidence: float
    best_box: list[float]
    best_frame: Any = None


class EpisodeBuilder:
    """Merges per-frame hits of the same type into time intervals while the video is read.

    Without tracking (FR-04) several people with the same violation at the same time form one interval.
    Only the best frame of each open interval is kept in memory.
    """

    def __init__(self, max_gap_sec: float):
        """Create an empty builder.

        Args:
            max_gap_sec: Hits of one type closer than this are merged into one interval.

        """
        self._max_gap = max_gap_sec
        self._open: dict[str, Episode] = {}
        self._done: list[Episode] = []

    def add(self, t: float, item_type: str, confidence: float, box: list[float], frame: Any = None) -> None:
        """Add one hit. Hits must come in time order.

        Args:
            t: Frame time in seconds.
            item_type: Violation type.
            confidence: Detector confidence.
            box: Normalized box ``[x1, y1, x2, y2]``.
            frame: Optional frame to keep if this hit becomes the best one.

        """
        ep = self._open.get(item_type)
        if ep is not None and t - ep.end_sec <= self._max_gap:
            ep.end_sec = t
            if confidence > ep.best_confidence:
                ep.best_confidence, ep.best_box, ep.best_frame = confidence, box, frame
            return
        if ep is not None:
            self._done.append(ep)
        self._open[item_type] = Episode(item_type, t, t, confidence, box, frame)

    def finish(self) -> list[Episode]:
        """Close all intervals.

        Returns:
            All intervals ordered by start time.

        """
        episodes = self._done + list(self._open.values())
        self._done, self._open = [], {}
        return sorted(episodes, key=lambda e: (e.start_sec, e.item_type))
