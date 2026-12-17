"""Handling of one video job: from the queue message to the result event."""

import json
import logging
import tempfile
import time
from collections.abc import Callable
from pathlib import Path
from typing import Any

from app.detector import Detector
from app.processor import VideoDecodeError, process_video, render_snapshot
from app.storage import Storage
from app.tracking import Tracker

log = logging.getLogger(__name__)

EventSink = Callable[[dict[str, Any]], None]


class JobHandler:
    """Processes video jobs and reports their status through events (FR-01)."""

    def __init__(self, storage: Storage, detector_factory: Callable[[], Detector], class_map: dict[str, str],
                 sample_fps: float, max_gap_sec: float, min_violation_sec: float = 0.0,
                 tracker_factory: Callable[[], Tracker] | None = None):
        """Create a handler.

        Args:
            storage: Object storage with videos; results are written there too.
            detector_factory: Returns the detector; called on the first job so a missing model fails the job,
                not the service start.
            class_map: Model class name to violation type.
            sample_fps: Frames per second to analyse.
            max_gap_sec: Gap that still joins hits into one violation interval.
            min_violation_sec: Time filter T (FR-04); shorter violations are dropped, 0 = off.
            tracker_factory: Returns a new tracker for each video (FR-04); ``None`` turns tracking off.

        """
        self._storage = storage
        self._detector_factory = detector_factory
        self._detector: Detector | None = None
        self._class_map = class_map
        self._sample_fps = sample_fps
        self._max_gap = max_gap_sec
        self._min_violation = min_violation_sec
        self._tracker_factory = tracker_factory

    def handle(self, message: dict[str, Any], emit: EventSink) -> None:
        """Process one job message. Never raises: any error becomes a ``FAILED`` event.

        Args:
            message: ``{"jobId", "bucket", "objectKey"}`` from the backend.
            emit: Sends an event to the backend.

        """
        job_id = message.get("jobId")
        if not job_id or not message.get("objectKey"):
            log.warning("Dropping malformed job message: %s", message)
            return
        emit({"jobId": job_id, "status": "PROCESSING"})
        started = time.monotonic()
        try:
            event = self._process(job_id, message.get("bucket"), message["objectKey"])
        except VideoDecodeError as e:
            event = _failed(job_id, str(e))
        except FileNotFoundError as e:
            log.error("Job %s: %s", job_id, e)
            event = _failed(job_id, "Detection model is not installed on the server.")
        except Exception:
            log.exception("Job %s failed", job_id)
            event = _failed(job_id, "Processing failed because of an internal error.")
        log.info("Job %s finished as %s in %.1f s", job_id, event["status"], time.monotonic() - started)
        emit(event)

    def _detector_instance(self) -> Detector:
        """Create the detector on first use.

        Returns:
            The detector.

        Raises:
            FileNotFoundError: If the model file is missing.

        """
        if self._detector is None:
            self._detector = self._detector_factory()
        return self._detector

    def _process(self, job_id: str, bucket: str | None, key: str) -> dict[str, Any]:
        """Download, analyse, upload results and build the ``DONE`` event.

        Args:
            job_id: Job id.
            bucket: Bucket with the video.
            key: Object key of the video.

        Returns:
            ``DONE`` event for the backend.

        """
        detector = self._detector_instance()
        with tempfile.TemporaryDirectory(prefix="job-") as tmp:
            local = Path(tmp) / Path(key).name
            self._storage.download(bucket, key, local)
            tracker = self._tracker_factory() if self._tracker_factory else None
            result = process_video(local, detector, self._class_map, self._sample_fps, self._max_gap,
                                   self._min_violation, tracker)

        result_key = f"results/{job_id}/detections.json"
        self._storage.upload(result_key, json.dumps(result.detections_document()).encode("utf-8"),
                             "application/json")
        violations = []
        for n, ep in enumerate(result.episodes):
            snapshot_key = f"snapshots/{job_id}/{n}.jpg"
            self._storage.upload(snapshot_key, render_snapshot(ep), "image/jpeg")
            violations.append({
                "itemType": ep.item_type,
                "startSec": ep.start_sec,
                "endSec": ep.end_sec,
                "confidence": round(ep.best_confidence, 3),
                "box": ep.best_box,
                "snapshotKey": snapshot_key,
            })
        info = result.info
        return {
            "jobId": job_id,
            "status": "DONE",
            "resultKey": result_key,
            "video": {"durationSec": info.duration_sec, "fps": info.fps, "width": info.width,
                      "height": info.height},
            "violations": violations,
        }


def _failed(job_id: str, reason: str) -> dict[str, Any]:
    """Build a ``FAILED`` event.

    Args:
        job_id: Job id.
        reason: Message shown to the user.

    Returns:
        Event for the backend.

    """
    return {"jobId": job_id, "status": "FAILED", "errorMessage": reason}
