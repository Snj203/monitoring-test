"""RabbitMQ consumer that runs video jobs in a background thread."""

import json
import logging
import threading
import time
from concurrent.futures import ThreadPoolExecutor
from typing import Any

import pika
from pika.adapters.blocking_connection import BlockingChannel

from app.config import Settings
from app.jobs import JobHandler

log = logging.getLogger(__name__)

RECONNECT_DELAY_SEC = 5


class QueueWorker:
    """Consumes ``video.jobs`` one message at a time and publishes events to ``video.events``.

    The job runs in a separate thread while this thread keeps the connection alive, so long videos
    do not break RabbitMQ heartbeats. The message is acknowledged only after the result event is sent.
    """

    def __init__(self, settings: Settings, handler: JobHandler):
        """Create a worker; call :meth:`start` to run it.

        Args:
            settings: Queue names and broker address.
            handler: Processes one job.

        """
        self._settings = settings
        self._handler = handler
        self._stop = threading.Event()
        self._thread: threading.Thread | None = None
        self._executor = ThreadPoolExecutor(max_workers=1, thread_name_prefix="job")
        self.connected = False

    def start(self) -> None:
        """Start consuming in a daemon thread."""
        self._thread = threading.Thread(target=self._run, name="queue-worker", daemon=True)
        self._thread.start()

    def stop(self) -> None:
        """Ask the worker to stop after the current job."""
        self._stop.set()

    def _run(self) -> None:
        """Consume until stopped, reconnecting after broker errors."""
        while not self._stop.is_set():
            try:
                self._consume()
            except pika.exceptions.AMQPError as e:
                self.connected = False
                log.warning("RabbitMQ connection lost (%s), retrying in %s s", e, RECONNECT_DELAY_SEC)
                time.sleep(RECONNECT_DELAY_SEC)

    def _consume(self) -> None:
        """Open a connection and process jobs one by one until stopped or disconnected."""
        s = self._settings
        params = pika.ConnectionParameters(
            host=s.rabbitmq_host, port=s.rabbitmq_port,
            credentials=pika.PlainCredentials(s.rabbitmq_user, s.rabbitmq_password), heartbeat=60)
        connection = pika.BlockingConnection(params)
        channel = connection.channel()
        channel.queue_declare(queue=s.queue_video_jobs, durable=True)
        channel.queue_declare(queue=s.queue_video_events, durable=True)
        channel.basic_qos(prefetch_count=1)
        self.connected = True
        log.info("Waiting for jobs on %s", s.queue_video_jobs)
        try:
            while not self._stop.is_set():
                method, _props, body = channel.basic_get(s.queue_video_jobs, auto_ack=False)
                if method is None:
                    connection.process_data_events(time_limit=1)
                    continue
                self._run_job(connection, channel, body)
                channel.basic_ack(method.delivery_tag)
        finally:
            self.connected = False
            if connection.is_open:
                connection.close()

    def _run_job(self, connection: pika.BlockingConnection, channel: BlockingChannel, body: bytes) -> None:
        """Run one job in the job thread while serving the connection and sending its events.

        Args:
            connection: Open broker connection.
            channel: Channel to publish events on.
            body: Raw job message.

        """
        try:
            message = json.loads(body)
        except ValueError:
            log.warning("Dropping non-JSON job message")
            return
        events: list[dict[str, Any]] = []
        lock = threading.Lock()

        def emit(event: dict[str, Any]) -> None:
            """Queue an event from the job thread; it is sent by the consumer thread."""
            with lock:
                events.append(event)

        future = self._executor.submit(self._handler.handle, message, emit)
        while not future.done():
            connection.process_data_events(time_limit=1)
            self._flush(channel, events, lock)
        self._flush(channel, events, lock)

    def _flush(self, channel: BlockingChannel, events: list[dict[str, Any]], lock: threading.Lock) -> None:
        """Publish queued events as persistent JSON messages.

        Args:
            channel: Channel to publish on.
            events: Events waiting to be sent; emptied here.
            lock: Guards ``events``.

        """
        with lock:
            pending, events[:] = list(events), []
        for event in pending:
            channel.basic_publish(
                exchange="", routing_key=self._settings.queue_video_events, body=json.dumps(event),
                properties=pika.BasicProperties(content_type="application/json", delivery_mode=2))
