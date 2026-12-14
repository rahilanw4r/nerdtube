from __future__ import annotations

import argparse
import json
import shutil
import zipfile
from pathlib import Path
from typing import Iterable

def sql(value: object) -> str:
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "1" if value else "0"
    if isinstance(value, (int, float)):
        return str(value)
    return "'" + str(value).replace("'", "''") + "'"

def compact(value: object) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":"))

def searchable(value: object) -> str:
    if isinstance(value, dict):
        return " ".join(searchable(v) for v in value.values())
    if isinstance(value, (list, tuple)):
        return " ".join(searchable(v) for v in value)
    return str(value) if value is not None else ""

def entries(archive: zipfile.ZipFile, filename: str) -> Iterable[dict]:
    matches = [name for name in archive.namelist() if name == filename or name.endswith("/" + filename)]
    if not matches:
        raise RuntimeError(f"Required archive entry missing: {filename}")
    with archive.open(matches[0]) as stream:
        for line_number, raw in enumerate(stream, 1):
            if raw.strip():
                try:
                    yield json.loads(raw)
                except json.JSONDecodeError as exc:
                    raise RuntimeError(f"{filename}:{line_number}: invalid JSON") from exc

class ChunkWriter:
    def __init__(self, directory: Path, max_statements: int):
        self.directory = directory
        self.max_statements = max_statements
        self.statements: list[str] = []
        self.files: list[Path] = []
        directory.mkdir(parents=True, exist_ok=True)

    def add(self, statement: str) -> None:
        self.statements.append(statement.rstrip(";") + ";")
        if len(self.statements) >= self.max_statements:
            self.flush()

    def flush(self) -> None:
        if not self.statements:
            return
        path = self.directory / f"part-{len(self.files):04d}.sql"
        path.write_text("\n".join(self.statements) + "\n", encoding="utf-8")
        self.files.append(path)
        self.statements.clear()

    def finish(self) -> list[Path]:
        self.flush()
        return self.files

def export(archive_path: Path, output_dir: Path, max_statements: int = 250) -> dict:
    if not archive_path.is_file():
        raise FileNotFoundError(archive_path)
    if output_dir.exists():
        shutil.rmtree(output_dir)
    writer = ChunkWriter(output_dir, max_statements)
    # Make repeated imports deterministic and safe: clear dependent tables before parent rows.
    for statement in (
        "DELETE FROM video_search",
        "DELETE FROM related_videos", "DELETE FROM mentions",
        "DELETE FROM videos", "DELETE FROM catalogue_meta",
    ):
        writer.add(statement)
    video_ids: set[str] = set()
    search_docs: dict[str, dict[str, str]] = {}
    videos = mentions = related = 0
    with zipfile.ZipFile(archive_path) as archive:
        bad = archive.testzip()
        if bad:
            raise RuntimeError(f"Corrupt archive entry: {bad}")
        for obj in entries(archive, "videos.jsonl"):
            vid = str(obj["vid"])
            video_ids.add(vid)
            hn = obj.get("hn") or {}
            quote = obj.get("quote")
            values = [
                vid, obj.get("url") or f"https://www.youtube.com/watch?v={vid}",
                obj.get("title", ""), obj.get("channel", ""), obj.get("summary", ""),
                obj.get("why_hn", ""), obj.get("content_type", ""), obj.get("level", ""),
                obj.get("shelf_life", ""), obj.get("primary_topic", ""),
                compact(obj.get("tags") or []), compact(obj.get("categories") or []),
                compact(quote) if quote is not None else None, compact(hn),
                int(hn.get("mentions", 0)), int(hn.get("recommenders", 0)),
                int(hn.get("rec_months", 0)), int(hn.get("strong_recs", 0)),
                hn.get("first_year", hn.get("first")), hn.get("last_year", hn.get("last")),
                float(obj.get("score", 0)),
            ]
            writer.add("INSERT OR REPLACE INTO videos VALUES (" + ",".join(map(sql, values)) + ")")
            search_docs[vid] = {
                "title": obj.get("title", ""), "channel": obj.get("channel", ""),
                "summary": obj.get("summary", ""), "why_hn": obj.get("why_hn", ""),
                "tags": searchable(obj.get("tags") or []),
                "categories": searchable(obj.get("categories") or []), "mentions": "",
            }
            videos += 1

        for obj in entries(archive, "mentions.jsonl"):
            vid = str(obj["vid"])
            if vid not in video_ids:
                raise RuntimeError(f"Comment references unknown video: {vid}")
            values = [int(obj["hn_comment_id"]), obj.get("hn_url", ""), vid,
                obj.get("author", ""), obj.get("month", ""), obj.get("story_title", ""),
                obj.get("stance", ""), obj.get("why", ""), obj.get("quote", ""), obj.get("text", "")]
            writer.add("INSERT OR REPLACE INTO mentions VALUES (" + ",".join(map(sql, values)) + ")")
            searchable_text = " ".join(filter(None, (
                obj.get("text", ""), obj.get("quote", ""), obj.get("why", ""), obj.get("story_title", "")
            )))
            search_docs[vid]["mentions"] += " " + searchable_text
            mentions += 1

        # One FTS row per video keeps the initial D1 import within the free daily row-write quota.
        for vid, doc in search_docs.items():
            values = [vid, doc["title"], doc["channel"], doc["summary"], doc["why_hn"],
                      doc["tags"], doc["categories"], doc["mentions"]]
            writer.add("INSERT INTO video_search(vid,title,channel,summary,why_hn,tags,categories,mentions) VALUES (" +
                       ",".join(map(sql, values)) + ")")

        for obj in entries(archive, "related.jsonl"):
            source = str(obj["vid"])
            if source not in video_ids:
                raise RuntimeError(f"Related-video source does not exist: {source}")
            for rel in obj.get("related", []):
                target = str(rel["vid"])
                if target not in video_ids:
                    raise RuntimeError(f"Related-video target does not exist: {target}")
                values = [source, target, int(rel.get("shared_recommenders", 0))]
                writer.add("INSERT OR REPLACE INTO related_videos VALUES (" + ",".join(map(sql, values)) + ")")
                related += 1

    for key, value in (("video_count", videos), ("mention_count", mentions),
                       ("related_count", related), ("source", "HackerTube export")):
        writer.add("INSERT OR REPLACE INTO catalogue_meta(key,value) VALUES (" + sql(key) + "," + sql(value) + ")")
    files = writer.finish()
    manifest = {"videos": videos, "mentions": mentions, "related_edges": related,
                "sql_files": len(files), "source_archive": archive_path.name}
    (output_dir / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    return {**manifest, "output_dir": str(output_dir)}

def main() -> None:
    parser = argparse.ArgumentParser(description="Export the pinned HackerTube archive into D1 SQL chunks.")
    parser.add_argument("archive", type=Path)
    parser.add_argument("--output", type=Path, default=Path("cloudflare/generated"))
    parser.add_argument("--statements-per-file", type=int, default=250)
    args = parser.parse_args()
    if not 1 <= args.statements_per_file <= 1000:
        parser.error("--statements-per-file must be between 1 and 1000")
    print(json.dumps(export(args.archive, args.output, args.statements_per_file), indent=2))

if __name__ == "__main__":
    main()
