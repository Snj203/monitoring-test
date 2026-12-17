import pytest

from app.detector import Detection
from app.processor import process_video
from app.tracking import ByteTrackHeadTracker
from tests.conftest import write_video


def head(cls: str, x: float, conf: float = 0.8) -> Detection:
    return Detection(cls, conf, (x, 100.0, x + 40, 150.0))


def test_track_is_confirmed_on_second_frame_and_keeps_id_when_class_changes():
    tr = ByteTrackHeadTracker(sample_fps=5, lost_sec=2.0, high_conf=0.5)
    assert tr.update([head("head", 100)], 0.0) == [None]
    [first] = tr.update([head("head", 104)], 0.2)
    assert first is not None
    assert tr.update([head("helmet", 108)], 0.4) == [first]


def test_two_heads_get_different_ids_and_low_confidence_extends_a_track():
    tr = ByteTrackHeadTracker(sample_fps=5, lost_sec=2.0, high_conf=0.5)
    tr.update([head("head", 100), head("head", 400)], 0.0)
    a, b = tr.update([head("head", 102), head("head", 402)], 0.2)
    assert a is not None and b is not None and a != b
    assert tr.update([head("head", 104), head("head", 404, conf=0.42)], 0.4) == [a, b]


def test_new_low_confidence_box_does_not_start_a_track():
    tr = ByteTrackHeadTracker(sample_fps=5, lost_sec=2.0, high_conf=0.5)
    for k in range(3):
        assert tr.update([head("head", 100, conf=0.42)], k * 0.2) == [None]


def test_lost_track_comes_back_with_same_id_within_lost_time():
    tr = ByteTrackHeadTracker(sample_fps=5, lost_sec=2.0, high_conf=0.5)
    tr.update([head("head", 100)], 0.0)
    [tid] = tr.update([head("head", 100)], 0.2)
    for t in (0.4, 0.6, 0.8):
        assert tr.update([], t) == []
    assert tr.update([head("head", 100)], 1.0) == [tid]


class Scene:
    """Scripted scene, 5 analysed frames per second.

    A and B have no hard hat during the whole video, C is a false 'head' on two frames only,
    D wears a hard hat.
    """

    def __init__(self):
        self.calls = 0

    def detect(self, frame):
        t = self.calls * 0.2
        self.calls += 1
        dets = [head("head", 50 + t * 5), head("head", 300 - t * 5), head("helmet", 500)]
        if self.calls - 1 in (5, 6):  # t = 1.0 and 1.2 s
            dets.append(head("head", 180))
        return dets


@pytest.fixture
def scene_video(tmp_path):
    return write_video(tmp_path / "scene.mp4", seconds=4.0, fps=10, size=(640, 360))


def test_fr04_one_person_with_violation_gives_one_interval(scene_video, class_map):
    tracked = process_video(scene_video, Scene(), class_map, 5, 1.0, min_duration_sec=2.0,
                            tracker=ByteTrackHeadTracker(5, 2.0, 0.5))
    assert len(tracked.episodes) == 2
    assert {e.item_type for e in tracked.episodes} == {"NO_HARDHAT"}
    assert len({e.track_id for e in tracked.episodes}) == 2
    assert all(e.duration_sec >= 2.0 for e in tracked.episodes)
    boxes = tracked.frames[5]["boxes"]
    assert all("track" in b for b in boxes)


def test_fr04_modes_for_e2_differ_as_expected(scene_video, class_map):
    by_type = process_video(scene_video, Scene(), class_map, 5, 1.0)
    assert len(by_type.episodes) == 1

    tracked_no_filter = process_video(scene_video, Scene(), class_map, 5, 1.0, min_duration_sec=0.0,
                                      tracker=ByteTrackHeadTracker(5, 2.0, 0.5))
    assert len(tracked_no_filter.episodes) == 3
    assert all(b["track"] is None for b in by_type.frames[5]["boxes"])
