from __future__ import annotations

import json
import sqlite3
import tempfile
import unittest
import zipfile
from pathlib import Path

from scripts.export_d1 import export

ROOT = Path(__file__).resolve().parents[1]
SCHEMA = ROOT / "migrations" / "0001_initial.sql"


class ExportD1Tests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.archive = self.root / "catalogue.zip"
        videos = [
            {"vid": "video001", "url": "https://www.youtube.com/watch?v=video001",
             "title": "Practical Machine Learning", "channel": "Example",
             "summary": "A guide to machine learning systems", "why_hn": "Recommended by engineers",
             "content_type": "lecture", "level": "intermediate", "shelf_life": "evergreen",
             "primary_topic": "machine-learning", "tags": ["ml", "systems"],
             "categories": [{"id": "AI", "name": "Artificial Intelligence"}], "hn": {"mentions": 2, "recommenders": 2,
             "rec_months": 1, "strong_recs": 1, "first_year": "2022", "last_year": "2025"},
             "score": 12.5},
            {"vid": "video002", "url": "https://www.youtube.com/watch?v=video002",
             "title": "Distributed Systems", "channel": "Example",
             "summary": "Systems design foundations", "content_type": "talk",
             "level": "advanced", "shelf_life": "evergreen", "primary_topic": "systems",
             "tags": ["distributed"], "categories": [], "hn": {"mentions": 1, "recommenders": 1},
             "score": 8.0},
        ]
        mentions = [
            {"hn_comment_id": 12345, "hn_url": "https://news.ycombinator.com/item?id=12345",
             "vid": "video001", "author": "reader1", "month": "2025-01",
             "story_title": "Good ML resources", "stance": "rec", "why": "Clear explanation",
             "quote": "Excellent", "text": "A practical machine learning course."}
        ]
        related = [{"vid": "video001", "related": [{"vid": "video002", "shared_recommenders": 1}]}]
        with zipfile.ZipFile(self.archive, "w") as z:
            for name, records in (("videos.jsonl", videos), ("mentions.jsonl", mentions),
                                  ("related.jsonl", related)):
                z.writestr(name, "\n".join(json.dumps(x) for x in records) + "\n")
        self.output = self.root / "generated"

    def tearDown(self):
        self.temp.cleanup()

    def test_export_generates_valid_repeatable_d1_sql(self):
        manifest = export(self.archive, self.output, max_statements=3)
        self.assertEqual(manifest["videos"], 2)
        self.assertEqual(manifest["mentions"], 1)
        self.assertEqual(manifest["related_edges"], 1)
        self.assertTrue((self.output / "manifest.json").is_file())

        db = sqlite3.connect(":memory:")
        db.executescript(SCHEMA.read_text(encoding="utf-8"))
        for sql_file in sorted(self.output.glob("part-*.sql")):
            db.executescript(sql_file.read_text(encoding="utf-8"))

        self.assertEqual(db.execute("SELECT COUNT(*) FROM videos").fetchone()[0], 2)
        self.assertEqual(db.execute("SELECT COUNT(*) FROM mentions").fetchone()[0], 1)
        self.assertEqual(db.execute("SELECT COUNT(*) FROM related_videos").fetchone()[0], 1)
        self.assertEqual(db.execute(
            "SELECT COUNT(*) FROM video_search WHERE video_search MATCH 'machine'"
        ).fetchone()[0], 1)
        self.assertEqual(db.execute(
            "SELECT COUNT(*) FROM mention_search WHERE mention_search MATCH 'course'"
        ).fetchone()[0], 1)

        # A second import into the same database must replace, not duplicate, FTS records.
        export(self.archive, self.output, max_statements=3)
        for sql_file in sorted(self.output.glob("part-*.sql")):
            db.executescript(sql_file.read_text(encoding="utf-8"))
        self.assertEqual(db.execute("SELECT COUNT(*) FROM videos").fetchone()[0], 2)
        self.assertEqual(db.execute("SELECT COUNT(*) FROM video_search").fetchone()[0], 2)
        self.assertEqual(db.execute("SELECT COUNT(*) FROM mention_search").fetchone()[0], 1)
        db.close()


if __name__ == "__main__":
    unittest.main()
