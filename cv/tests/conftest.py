from pathlib import Path

import cv2
import numpy as np
import pytest

from app.detector import Detection


def write_video(path: Path, seconds: float = 2.0, fps: int = 10, size: tuple[int, int] = (64, 48)) -> Path:
    """Write a small synthetic MP4: frame brightness grows with the frame index."""
    writer = cv2.VideoWriter(str(path), cv2.VideoWriter_fourcc(*"mp4v"), fps, size)
    for i in range(int(seconds * fps)):
        writer.write(np.full((size[1], size[0], 3), i * 5 % 255, dtype=np.uint8))
    writer.release()
    return path


class ScriptedDetector:
    """Returns a 'head' (no hard hat) on calls listed in ``hit_calls`` and a 'helmet' otherwise."""

    def __init__(self, hit_calls: set[int]):
        self.hit_calls = hit_calls
        self.calls = 0

    def detect(self, frame):
        n = self.calls
        self.calls += 1
        h, w = frame.shape[:2]
        if n in self.hit_calls:
            return [Detection("head", 0.5 + n / 100, (w * 0.25, h * 0.25, w * 0.5, h * 0.75))]
        return [Detection("helmet", 0.9, (0.0, 0.0, w / 2, h / 2))]


@pytest.fixture
def class_map() -> dict[str, str]:
    return {"head": "NO_HARDHAT", "no-safety vest": "NO_VEST"}


@pytest.fixture
def video(tmp_path: Path) -> Path:
    return write_video(tmp_path / "clip.mp4")
