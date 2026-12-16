import pytest

from app.processor import VideoDecodeError, normalize, process_video, render_snapshot
from tests.conftest import ScriptedDetector


def test_samples_frames_and_builds_episodes(video, class_map):
    detector = ScriptedDetector(hit_calls={2, 3, 4})
    result = process_video(video, detector, class_map, sample_fps=5, max_gap_sec=1.0)

    assert result.info.width == 64 and result.info.height == 48
    assert result.info.fps == pytest.approx(10)
    assert result.sample_fps == pytest.approx(5)
    assert len(result.frames) == 10
    assert [f["t"] for f in result.frames[:3]] == [0.0, 0.2, 0.4]

    [ep] = result.episodes
    assert ep.item_type == "NO_HARDHAT"
    assert (ep.start_sec, ep.end_sec) == (0.4, 0.8)
    assert ep.best_box == [0.25, 0.25, 0.5, 0.75]
    doc = result.detections_document()
    assert doc["frames"][2]["boxes"][0]["violation"] == "NO_HARDHAT"
    assert doc["frames"][0]["boxes"][0]["violation"] is None


def test_snapshot_is_jpeg(video, class_map):
    result = process_video(video, ScriptedDetector({0}), class_map, 5, 1.0)
    assert render_snapshot(result.episodes[0])[:2] == b"\xff\xd8"


def test_broken_file_raises_decode_error(tmp_path, class_map):
    bad = tmp_path / "bad.mp4"
    bad.write_bytes(b"\x00\x00\x00\x18ftypmp42" + b"garbage" * 100)
    with pytest.raises(VideoDecodeError):
        process_video(bad, ScriptedDetector(set()), class_map, 5, 1.0)


def test_normalize():
    assert normalize((32, 12, 64, 48), 64, 48) == [0.5, 0.25, 1.0, 1.0]
