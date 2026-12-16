from fastapi.testclient import TestClient


def test_health_without_worker(monkeypatch):
    monkeypatch.setenv("WORKER_ENABLED", "false")
    from app.config import get_settings

    get_settings.cache_clear()
    from app.main import app

    with TestClient(app) as client:
        body = client.get("/health").json()
    assert body["status"] == "ok"
    assert body["queue"] is None
    assert isinstance(body["model"], bool)
    get_settings.cache_clear()
