"""FastAPI entry point of the CV service: health endpoint and the queue worker."""

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI

from app.config import get_settings
from app.detector import OnnxYoloDetector
from app.jobs import JobHandler
from app.storage import MinioStorage
from app.tracking import ByteTrackHeadTracker, Tracker
from app.violations import load_class_map
from app.worker import QueueWorker

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
logging.getLogger("pika").setLevel(logging.WARNING)


def build_worker() -> QueueWorker:
    """Wire the queue worker from settings.

    Returns:
        A worker that is not started yet.

    """
    s = get_settings()

    def detector() -> OnnxYoloDetector:
        """Load the ONNX model from settings."""
        return OnnxYoloDetector(s.model_path, s.input_size, s.conf_threshold, s.iou_threshold, s.ort_threads,
                                s.cross_class_iou)

    def tracker() -> Tracker:
        """Create a new head tracker for one video (FR-04)."""
        return ByteTrackHeadTracker(s.sample_fps, s.track_lost_sec, s.track_high_conf)

    handler = JobHandler(MinioStorage(s), detector, load_class_map(s.class_map_path), s.sample_fps,
                         s.max_gap_sec, s.min_violation_sec, tracker if s.tracking_enabled else None)
    return QueueWorker(s, handler)


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Start the worker with the app and stop it on shutdown.

    Args:
        app: The FastAPI application.

    """
    worker = build_worker() if get_settings().worker_enabled else None
    app.state.worker = worker
    if worker:
        worker.start()
    yield
    if worker:
        worker.stop()


app = FastAPI(title="Monitoring CV service", version="0.1.0", lifespan=lifespan)


@app.get("/health")
def health() -> dict[str, object]:
    """Report liveness, queue connection and whether the model file exists.

    Returns:
        ``{"status": "ok", "queue": bool | None, "model": bool}``.

    """
    s = get_settings()
    worker = app.state.worker
    return {
        "status": "ok",
        "queue": worker.connected if worker else None,
        "model": s.model_path.is_file(),
    }
