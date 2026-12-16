import json
import shutil
from pathlib import Path

from app.jobs import JobHandler
from tests.conftest import ScriptedDetector


class FakeStorage:
    def __init__(self, source: Path):
        self.source = source
        self.uploads: dict[str, tuple[bytes, str]] = {}

    def download(self, bucket, key, target):
        shutil.copy(self.source, target)

    def upload(self, key, data, content_type):
        self.uploads[key] = (data, content_type)


def run(handler: JobHandler, message: dict) -> list[dict]:
    events: list[dict] = []
    handler.handle(message, events.append)
    return events


def test_job_produces_processing_then_done_with_results(video, class_map):
    storage = FakeStorage(video)
    handler = JobHandler(storage, lambda: ScriptedDetector({1, 2}), class_map, 5, 1.0)
    events = run(handler, {"jobId": "j1", "bucket": "b", "objectKey": "videos/j1.mp4"})

    assert [e["status"] for e in events] == ["PROCESSING", "DONE"]
    done = events[1]
    assert done["resultKey"] == "results/j1/detections.json"
    assert done["video"]["width"] == 64
    [v] = done["violations"]
    assert v["itemType"] == "NO_HARDHAT" and v["startSec"] == 0.2
    assert v["snapshotKey"] == "snapshots/j1/0.jpg"
    doc = json.loads(storage.uploads["results/j1/detections.json"][0])
    assert len(doc["frames"]) == 10
    assert storage.uploads["snapshots/j1/0.jpg"][1] == "image/jpeg"


def test_undecodable_video_fails_with_reason(tmp_path, class_map):
    bad = tmp_path / "bad.mp4"
    bad.write_bytes(b"not a video")
    handler = JobHandler(FakeStorage(bad), lambda: ScriptedDetector(set()), class_map, 5, 1.0)
    events = run(handler, {"jobId": "j2", "bucket": "b", "objectKey": "videos/j2.mp4"})
    assert events[-1]["status"] == "FAILED"
    reason = events[-1]["errorMessage"]
    assert "cannot be opened" in reason or "no readable frames" in reason


def test_missing_model_fails_the_job_not_the_service(video, class_map):
    def no_model():
        raise FileNotFoundError("Model file not found: x.onnx")

    handler = JobHandler(FakeStorage(video), no_model, class_map, 5, 1.0)
    events = run(handler, {"jobId": "j3", "bucket": "b", "objectKey": "videos/j3.mp4"})
    assert events[-1] == {"jobId": "j3", "status": "FAILED",
                          "errorMessage": "Detection model is not installed on the server."}


def test_malformed_message_is_dropped(video, class_map):
    handler = JobHandler(FakeStorage(video), lambda: ScriptedDetector(set()), class_map, 5, 1.0)
    assert run(handler, {"bucket": "b"}) == []
