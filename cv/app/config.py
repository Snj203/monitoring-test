"""Service settings from environment variables."""

from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """All settings of the CV service. Every field can be set with an upper-case environment variable."""

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    rabbitmq_host: str = "localhost"
    rabbitmq_port: int = 5672
    rabbitmq_user: str = "monitoring"
    rabbitmq_password: str = "monitoring"
    queue_video_jobs: str = "video.jobs"
    queue_video_events: str = "video.events"

    minio_endpoint: str = "localhost:9000"
    minio_access_key: str = "monitoring"
    minio_secret_key: str = "monitoring-secret"
    minio_secure: bool = False
    minio_bucket: str = "monitoring"

    model_path: Path = Path("../ml/weights/ppe.onnx")
    class_map_path: Path = Path("class_map.json")
    input_size: int = 640
    conf_threshold: float = 0.4
    iou_threshold: float = 0.5
    sample_fps: float = 5.0
    max_gap_sec: float = 1.0

    worker_enabled: bool = True


@lru_cache
def get_settings() -> Settings:
    """Return the settings, read once per process.

    Returns:
        Cached settings instance.

    """
    return Settings()
