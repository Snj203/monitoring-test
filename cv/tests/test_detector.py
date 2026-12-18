import numpy as np
import onnx
import pytest
from onnx import TensorProto, helper

from app.detector import (
    Detection,
    Letterbox,
    OnnxYoloDetector,
    iou,
    letterbox,
    postprocess,
    read_class_names,
    suppress_cross_class,
)


def yolo_output(rows: list[list[float]], num_classes: int) -> np.ndarray:
    """rows: [cx, cy, w, h, score_0, ..., score_n] in model input pixels."""
    arr = np.array(rows, dtype=np.float32)
    assert arr.shape[1] == 4 + num_classes
    return arr.T[np.newaxis, ...]


def test_letterbox_keeps_aspect_and_pads():
    frame = np.zeros((360, 640, 3), dtype=np.uint8)
    img, lb = letterbox(frame, 640)
    assert img.shape == (640, 640, 3)
    assert lb.scale == pytest.approx(1.0)
    assert lb.pad_x == 0 and lb.pad_y == 140


def test_postprocess_maps_boxes_back_and_applies_nms():
    names = ["helmet", "head"]
    out = yolo_output([
        [100, 240, 40, 40, 0.9, 0.0],
        [102, 241, 40, 40, 0.8, 0.0],
        [300, 300, 20, 20, 0.0, 0.7],
        [500, 500, 20, 20, 0.1, 0.2],
    ], 2)
    lb = Letterbox(scale=0.5, pad_x=0, pad_y=140)
    dets = postprocess(out, names, lb, (720, 1280, 3), conf_threshold=0.4, iou_threshold=0.5)
    assert [d.cls_name for d in dets] == ["helmet", "head"]
    assert dets[0].confidence == pytest.approx(0.9)
    assert dets[0].box == pytest.approx((160, 160, 240, 240))


def test_postprocess_empty_when_below_threshold():
    out = yolo_output([[10, 10, 5, 5, 0.1, 0.2]], 2)
    assert postprocess(out, ["a", "b"], Letterbox(1, 0, 0), (100, 100, 3), 0.4, 0.5) == []


def test_postprocess_rejects_wrong_class_count():
    out = yolo_output([[10, 10, 5, 5, 0.9, 0.2]], 2)
    with pytest.raises(ValueError):
        postprocess(out, ["only-one"], Letterbox(1, 0, 0), (100, 100, 3), 0.4, 0.5)


def test_read_class_names_from_ultralytics_metadata():
    names = read_class_names({"names": "{0: 'helmet', 1: 'head', 2: 'person'}"})
    assert names == ["helmet", "head", "person"]
    with pytest.raises(ValueError):
        read_class_names({})


def test_iou():
    assert iou((0, 0, 10, 10), (0, 0, 10, 10)) == pytest.approx(1.0)
    assert iou((0, 0, 10, 10), (5, 0, 15, 10)) == pytest.approx(50 / 150)
    assert iou((0, 0, 10, 10), (20, 20, 30, 30)) == 0.0
    assert iou((0, 0, 0, 0), (0, 0, 0, 0)) == 0.0


def test_suppress_cross_class_keeps_more_confident_of_head_helmet_on_one_head():
    head = Detection("head", 0.6, (100, 100, 140, 140))
    helmet = Detection("helmet", 0.8, (102, 98, 142, 138))
    other_head = Detection("head", 0.7, (400, 100, 440, 140))
    assert suppress_cross_class([head, helmet, other_head], 0.5) == [helmet, other_head]
    # a more confident head wins over the helmet
    strong_head = Detection("head", 0.9, head.box)
    assert suppress_cross_class([strong_head, helmet], 0.5) == [strong_head]


def test_suppress_cross_class_leaves_other_cases_alone():
    head = Detection("head", 0.6, (100, 100, 140, 140))
    near_helmet = Detection("helmet", 0.8, (125, 100, 165, 140))  # IoU about 0.23
    same_class = Detection("head", 0.5, (101, 101, 141, 141))  # not a conflicting pair
    person = Detection("person", 0.9, (90, 90, 200, 400))
    dets = [head, near_helmet, same_class, person]
    assert set(suppress_cross_class(dets, 0.5)) == set(dets)
    # 0 turns the suppression off, even for a full overlap
    helmet = Detection("helmet", 0.8, head.box)
    assert suppress_cross_class([head, helmet], 0.0) == [helmet, head]


def test_onnx_detector_drops_head_under_helmet_when_enabled(tmp_path):
    rows = [[320, 320, 64, 64, 0.9, 0.0], [322, 318, 64, 64, 0.0, 0.6]]
    path = tmp_path / "fake.onnx"
    save_constant_model(path, rows)
    frame = np.zeros((640, 640, 3), dtype=np.uint8)
    assert [d.cls_name for d in OnnxYoloDetector(path, 640, 0.4, 0.5).detect(frame)] == ["helmet", "head"]
    on = OnnxYoloDetector(path, 640, 0.4, 0.5, cross_class_iou=0.5)
    assert [d.cls_name for d in on.detect(frame)] == ["helmet"]


def save_constant_model(path, rows: list[list[float]]) -> None:
    """Save an ONNX model that always outputs the given YOLO rows (classes helmet, head)."""
    const = np.array(rows, dtype=np.float32).T[np.newaxis, ...]
    graph = helper.make_graph(
        [helper.make_node("Constant", [], ["output0"], value=helper.make_tensor(
            "v", TensorProto.FLOAT, const.shape, const.flatten().tolist()))],
        "fake-yolo",
        [helper.make_tensor_value_info("images", TensorProto.FLOAT, [1, 3, 640, 640])],
        [helper.make_tensor_value_info("output0", TensorProto.FLOAT, list(const.shape))],
    )
    model = helper.make_model(graph, opset_imports=[helper.make_opsetid("", 17)])
    model.ir_version = 9
    helper.set_model_props(model, {"names": "{0: 'helmet', 1: 'head'}"})
    onnx.save(model, path)


def test_onnx_detector_runs_a_model_with_metadata(tmp_path):
    path = tmp_path / "fake.onnx"
    save_constant_model(path, [[320, 320, 64, 64, 0.1, 0.95], [100, 100, 10, 10, 0.05, 0.05]])

    detector = OnnxYoloDetector(path, 640, 0.4, 0.5)
    dets = detector.detect(np.zeros((640, 640, 3), dtype=np.uint8))
    assert detector.names == ["helmet", "head"]
    assert len(dets) == 1 and dets[0].cls_name == "head"
    assert dets[0].box == pytest.approx((288, 288, 352, 352))


def test_onnx_detector_missing_file(tmp_path):
    with pytest.raises(FileNotFoundError):
        OnnxYoloDetector(tmp_path / "none.onnx", 640, 0.4, 0.5)
