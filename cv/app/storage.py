"""Access to the shared object storage (MinIO)."""

import io
from pathlib import Path
from typing import Protocol

from minio import Minio

from app.config import Settings


class Storage(Protocol):
    """Object storage operations the worker needs."""

    def download(self, bucket: str, key: str, target: Path) -> None:
        """Download an object to a local file.

        Args:
            bucket: Bucket name.
            key: Object key.
            target: Local file path.

        """
        ...

    def upload(self, key: str, data: bytes, content_type: str) -> None:
        """Upload bytes to the project bucket.

        Args:
            key: Object key.
            data: Content.
            content_type: MIME type.

        """
        ...


class MinioStorage:
    """:class:`Storage` on MinIO."""

    def __init__(self, settings: Settings):
        """Create a client; no network call is made here.

        Args:
            settings: Service settings with MinIO address and keys.

        """
        self._client = Minio(settings.minio_endpoint, access_key=settings.minio_access_key,
                             secret_key=settings.minio_secret_key, secure=settings.minio_secure)
        self._bucket = settings.minio_bucket

    def download(self, bucket: str, key: str, target: Path) -> None:
        """Download an object to a local file.

        Args:
            bucket: Bucket name.
            key: Object key.
            target: Local file path.

        """
        self._client.fget_object(bucket, key, str(target))

    def upload(self, key: str, data: bytes, content_type: str) -> None:
        """Upload bytes to the project bucket.

        Args:
            key: Object key.
            data: Content.
            content_type: MIME type.

        """
        self._client.put_object(self._bucket, key, io.BytesIO(data), len(data), content_type=content_type)
