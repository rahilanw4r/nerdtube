import json
import zipfile

from fastapi.testclient import TestClient

from app.main import app
from app.scripts.import_dataset import import_archive
import app.db as db_module


def make_dataset(path):
    video = {
        "vid": "v1", "url": "https://www.youtube.com/watch?v=abcdefghijk",
        "title": "Distributed Systems Explained", "channel": "Example",
        "summary": "A systems lecture", "why_hn": "Recommended by engineers",
        "content_type": "lecture", "level": "intermediate", "shelf_life": "evergreen",
        "primary_topic": "distributed systems", "tags": ["systems"],
        "categories": ["Computer Science"], "hn": {"mentions": 1, "recommenders": 1},
        "score": 4.2
    }
    mention = {"hn_comment_id": 10, "hn_url": "https://news.ycombinator.com/item?id=10",
        "vid": "v1", "author": "reader", "month": "2026-01", "story_title": "Systems",
        "stance": "rec", "why": "Clear explanation", "quote": "distributed consensus",
        "text": "A useful distributed systems explanation"}
    related = {"vid": "v1", "related": []}
    with zipfile.ZipFile(path, "w") as archive:
        archive.writestr("videos.jsonl", json.dumps(video) + "\n")
        archive.writestr("mentions.jsonl", json.dumps(mention) + "\n")
        archive.writestr("related.jsonl", json.dumps(related) + "\n")


def test_import_and_public_read_api(tmp_path, monkeypatch):
    archive = tmp_path / "catalogue.zip"
    database = tmp_path / "catalogue.db"
    make_dataset(archive)
    counts = import_archive(archive, database)
    assert counts == {"videos": 1, "mentions": 1, "related_edges": 0}
    monkeypatch.setattr(db_module, "DB_PATH", database)

    client = TestClient(app)
    assert client.get("/health").json()["catalogue_ready"] is True
    assert client.get("/v1/meta").json()["video_count"] == 1
    assert client.get("/v1/videos").json()["items"][0]["vid"] == "v1"
    assert client.get("/v1/search", params={"q": "distributed systems"}).json()["items"][0]["vid"] == "v1"
    detail = client.get("/v1/videos/v1").json()
    assert detail["video"]["title"] == "Distributed Systems Explained"
    assert len(detail["mentions"]) == 1


def test_search_rejects_empty_query():
    assert TestClient(app).get("/v1/search").status_code == 422


def test_browse_rejects_invalid_sort():
    response = TestClient(app).get("/v1/videos", params={"sort": "arbitrary-sql"})
    assert response.status_code == 400
