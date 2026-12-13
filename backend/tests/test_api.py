from fastapi.testclient import TestClient
from app.main import app


def test_health_is_explicit_when_catalogue_missing():
    client = TestClient(app)
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] in {"ok", "not_ready"}


def test_search_rejects_empty_query():
    client = TestClient(app)
    response = client.get("/v1/search")
    assert response.status_code == 422


def test_browse_rejects_invalid_sort():
    client = TestClient(app)
    response = client.get("/v1/videos", params={"sort": "arbitrary-sql"})
    assert response.status_code == 400
