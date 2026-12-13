from __future__ import annotations

import argparse
import json
import sqlite3
import zipfile
from pathlib import Path
from typing import Iterable


SCHEMA = """
PRAGMA journal_mode = WAL;
PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS videos (
 vid TEXT PRIMARY KEY, url TEXT NOT NULL, title TEXT NOT NULL, channel TEXT NOT NULL,
 summary TEXT NOT NULL, why_hn TEXT NOT NULL, content_type TEXT NOT NULL, level TEXT NOT NULL,
 shelf_life TEXT NOT NULL, primary_topic TEXT NOT NULL, tags_json TEXT NOT NULL,
 categories_json TEXT NOT NULL, quote_json TEXT, hn_json TEXT NOT NULL,
 hn_mentions INTEGER NOT NULL, hn_recommenders INTEGER NOT NULL, hn_rec_months INTEGER NOT NULL,
 hn_strong_recs INTEGER NOT NULL, hn_first_year INTEGER, hn_last_year INTEGER, score REAL NOT NULL
);
CREATE TABLE IF NOT EXISTS mentions (
 hn_comment_id INTEGER NOT NULL, hn_url TEXT NOT NULL, vid TEXT NOT NULL,
 author TEXT NOT NULL, month TEXT NOT NULL, story_title TEXT NOT NULL,
 stance TEXT NOT NULL, why TEXT NOT NULL, quote TEXT NOT NULL, text TEXT NOT NULL,
 PRIMARY KEY(hn_comment_id, vid), FOREIGN KEY(vid) REFERENCES videos(vid)
);
CREATE TABLE IF NOT EXISTS related_videos (
 vid TEXT NOT NULL, related_vid TEXT NOT NULL, shared_recommenders INTEGER NOT NULL,
 PRIMARY KEY(vid, related_vid), FOREIGN KEY(vid) REFERENCES videos(vid),
 FOREIGN KEY(related_vid) REFERENCES videos(vid)
);
CREATE INDEX IF NOT EXISTS idx_videos_topic ON videos(primary_topic);
CREATE INDEX IF NOT EXISTS idx_videos_type ON videos(content_type);
CREATE INDEX IF NOT EXISTS idx_videos_score ON videos(score DESC);
CREATE INDEX IF NOT EXISTS idx_mentions_vid ON mentions(vid);
CREATE INDEX IF NOT EXISTS idx_related_vid ON related_videos(vid);
CREATE VIRTUAL TABLE IF NOT EXISTS video_search USING fts5(
 vid UNINDEXED, title, channel, summary, why_hn, tags, categories, tokenize='unicode61'
);
CREATE VIRTUAL TABLE IF NOT EXISTS mention_search USING fts5(
 vid UNINDEXED, text, quote, why, story_title, tokenize='unicode61'
);
"""


def lines(archive: zipfile.ZipFile, name: str) -> Iterable[dict]:
    matches = [n for n in archive.namelist() if n == name or n.endswith("/" + name)]
    if not matches:
        raise RuntimeError(f"Required dataset entry missing: {name}")
    with archive.open(matches[0]) as stream:
        for number, raw in enumerate(stream, 1):
            if raw.strip():
                try:
                    yield json.loads(raw)
                except json.JSONDecodeError as exc:
                    raise RuntimeError(f"{name}:{number}: invalid JSON") from exc


def import_archive(archive_path: Path, db_path: Path) -> dict[str, int]:
    if not archive_path.is_file():
        raise FileNotFoundError(archive_path)
    db_path.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive_path) as archive:
        bad = archive.testzip()
        if bad:
            raise RuntimeError(f"Corrupt dataset archive entry: {bad}")
        db = sqlite3.connect(db_path)
        try:
            db.executescript(SCHEMA)
            db.execute("PRAGMA synchronous = NORMAL")
            db.execute("BEGIN IMMEDIATE")
            db.execute("DELETE FROM mention_search")
            db.execute("DELETE FROM video_search")
            db.execute("DELETE FROM related_videos")
            db.execute("DELETE FROM mentions")
            db.execute("DELETE FROM videos")
            video_count = mention_count = related_count = 0
            for obj in lines(archive, "videos.jsonl"):
                hn = obj.get("hn") or {}
                quote = obj.get("quote")
                values = (
                    obj["vid"], obj.get("url", ""), obj.get("title", ""), obj.get("channel", ""),
                    obj.get("summary", ""), obj.get("why_hn", ""), obj.get("content_type", ""),
                    obj.get("level", ""), obj.get("shelf_life", ""), obj.get("primary_topic", ""),
                    json.dumps(obj.get("tags") or [], ensure_ascii=False),
                    json.dumps(obj.get("categories") or [], ensure_ascii=False),
                    json.dumps(quote, ensure_ascii=False) if quote is not None else None,
                    json.dumps(hn, ensure_ascii=False), int(hn.get("mentions", 0)),
                    int(hn.get("recommenders", 0)), int(hn.get("rec_months", 0)),
                    int(hn.get("strong_recs", 0)), hn.get("first_year"), hn.get("last_year"),
                    float(obj.get("score", 0)),
                )
                db.execute("INSERT INTO videos VALUES (" + ",".join("?" for _ in values) + ")", values)
                db.execute("""INSERT INTO video_search(vid,title,channel,summary,why_hn,tags,categories)
                    VALUES(?,?,?,?,?,?,?)""", (obj["vid"], obj.get("title", ""), obj.get("channel", ""),
                    obj.get("summary", ""), obj.get("why_hn", ""),
                    " ".join(obj.get("tags") or []), " ".join(obj.get("categories") or [])))
                video_count += 1
            for obj in lines(archive, "mentions.jsonl"):
                values = (int(obj["hn_comment_id"]), obj.get("hn_url", ""), obj["vid"],
                    obj.get("author", ""), obj.get("month", ""), obj.get("story_title", ""),
                    obj.get("stance", ""), obj.get("why", ""), obj.get("quote", ""), obj.get("text", ""))
                db.execute("INSERT OR IGNORE INTO mentions VALUES (" + ",".join("?" for _ in values) + ")", values)
                db.execute("INSERT INTO mention_search(vid,text,quote,why,story_title) VALUES(?,?,?,?,?)",
                    (obj["vid"], obj.get("text", ""), obj.get("quote", ""), obj.get("why", ""), obj.get("story_title", "")))
                mention_count += 1
            for obj in lines(archive, "related.jsonl"):
                for rel in obj.get("related", []):
                    db.execute("INSERT OR IGNORE INTO related_videos VALUES(?,?,?)",
                        (obj["vid"], rel["vid"], int(rel.get("shared_recommenders", 0))))
                    related_count += 1
            missing = db.execute("""SELECT COUNT(*) FROM related_videos r
                LEFT JOIN videos v ON v.vid=r.related_vid WHERE v.vid IS NULL""").fetchone()[0]
            if missing:
                raise RuntimeError(f"{missing} related-video edges point to unknown videos")
            db.execute("CREATE TABLE IF NOT EXISTS catalogue_meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
            for key, value in (("video_count", str(video_count)), ("mention_count", str(mention_count)),
                               ("related_count", str(related_count)), ("source", "HackerTube export")):
                db.execute("INSERT OR REPLACE INTO catalogue_meta VALUES(?,?)", (key, value))
            db.commit()
            return {"videos": video_count, "mentions": mention_count, "related_edges": related_count}
        except Exception:
            db.rollback()
            raise
        finally:
            db.close()


def main():
    parser = argparse.ArgumentParser(description="Import the pinned HackerTube export into the NerdTube API database.")
    parser.add_argument("archive", type=Path)
    parser.add_argument("--database", type=Path, default=Path("/data/nerdtube.db"))
    args = parser.parse_args()
    print(json.dumps(import_archive(args.archive, args.database), indent=2))


if __name__ == "__main__":
    main()
