import json

from app.detector import Detection
from app.violations import EpisodeBuilder, load_class_map, violation_type


def test_class_map_is_case_insensitive_and_skips_comments(tmp_path):
    path = tmp_path / "map.json"
    path.write_text(json.dumps({"_comment": "x", "Head": "NO_HARDHAT"}), encoding="utf-8")
    cmap = load_class_map(path)
    assert cmap == {"head": "NO_HARDHAT"}
    assert violation_type(Detection("HEAD", 0.9, (0, 0, 1, 1)), cmap) == "NO_HARDHAT"
    assert violation_type(Detection("helmet", 0.9, (0, 0, 1, 1)), cmap) is None


def test_hits_within_gap_form_one_episode_with_best_frame():
    b = EpisodeBuilder(max_gap_sec=1.0)
    b.add(1.0, "NO_HARDHAT", 0.5, [0, 0, 1, 1], "f1")
    b.add(1.6, "NO_HARDHAT", 0.9, [0, 0, 0.5, 0.5], "f2")
    b.add(2.4, "NO_HARDHAT", 0.7, [0, 0, 1, 1], "f3")
    [ep] = b.finish()
    assert (ep.start_sec, ep.end_sec) == (1.0, 2.4)
    assert ep.best_confidence == 0.9 and ep.best_frame == "f2"


def test_long_gap_splits_episodes_and_types_are_separate():
    b = EpisodeBuilder(max_gap_sec=1.0)
    b.add(0.0, "NO_HARDHAT", 0.6, [0, 0, 1, 1])
    b.add(0.5, "NO_VEST", 0.6, [0, 0, 1, 1])
    b.add(3.0, "NO_HARDHAT", 0.6, [0, 0, 1, 1])
    eps = b.finish()
    got = [(e.item_type, e.start_sec) for e in eps]
    assert got == [("NO_HARDHAT", 0.0), ("NO_VEST", 0.5), ("NO_HARDHAT", 3.0)]


def test_time_filter_drops_short_intervals():
    b = EpisodeBuilder(max_gap_sec=1.0, min_duration_sec=2.0)
    b.add(0.4, "NO_HARDHAT", 0.6, [0, 0, 1, 1])
    b.add(2.4, "NO_HARDHAT", 0.6, [0, 0, 1, 1])  # gap 2.0 > 1.0: two single-hit intervals
    b.add(5.0, "NO_VEST", 0.6, [0, 0, 1, 1])
    b.add(5.6, "NO_VEST", 0.6, [0, 0, 1, 1])
    assert b.finish() == []


def test_interval_exactly_t_long_passes_filter_despite_float_rounding():
    b = EpisodeBuilder(max_gap_sec=1.0, min_duration_sec=2.0)
    for t in (0.4, 1.2, 2.0, 2.4):
        b.add(t, "NO_HARDHAT", 0.6, [0, 0, 1, 1])
    [ep] = b.finish()
    assert (ep.start_sec, ep.end_sec) == (0.4, 2.4)


def test_same_type_on_two_tracks_gives_two_intervals():
    b = EpisodeBuilder(max_gap_sec=1.0)
    b.add(0.0, "NO_HARDHAT", 0.6, [0, 0, 1, 1], track_id=1)
    b.add(0.0, "NO_HARDHAT", 0.7, [0, 0, 1, 1], track_id=2)
    b.add(0.2, "NO_HARDHAT", 0.6, [0, 0, 1, 1], track_id=1)
    eps = b.finish()
    assert sorted(e.track_id for e in eps) == [1, 2]
