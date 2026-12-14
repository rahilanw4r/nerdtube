from __future__ import annotations

import argparse
import json
import sqlite3
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

def validate(export_dir: Path) -> dict:
    manifest_path = export_dir / "manifest.json"
    if not manifest_path.is_file():
        raise FileNotFoundError(manifest_path)
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    with tempfile.NamedTemporaryFile(suffix=".db") as temp:
        db = sqlite3.connect(temp.name)
        try:
            db.executescript((ROOT / "migrations" / "0001_initial.sql").read_text(encoding="utf-8"))
            files = sorted(export_dir.glob("part-*.sql"))
            if len(files) != manifest["sql_files"]:
                raise RuntimeError("SQL chunk count does not match manifest")
            for path in files:
                db.executescript(path.read_text(encoding="utf-8"))
            counts = {
                "videos": db.execute("SELECT COUNT(*) FROM videos").fetchone()[0],
                "mentions": db.execute("SELECT COUNT(*) FROM mentions").fetchone()[0],
                "related_edges": db.execute("SELECT COUNT(*) FROM related_videos").fetchone()[0],
                "video_search_rows": db.execute("SELECT COUNT(*) FROM video_search").fetchone()[0],
                "mention_search_rows": db.execute("SELECT COUNT(*) FROM mention_search").fetchone()[0],
            }
            for key in ("videos", "mentions", "related_edges"):
                if counts[key] != manifest[key]:
                    raise RuntimeError(f"{key} mismatch: manifest={manifest[key]}, database={counts[key]}")
            if counts["video_search_rows"] != counts["videos"]:
                raise RuntimeError("Video full-text index is incomplete")
            if counts["mention_search_rows"] != counts["mentions"]:
                raise RuntimeError("Mention full-text index is incomplete")
            return {**manifest, **counts}
        finally:
            db.close()

def main() -> None:
    parser = argparse.ArgumentParser(description="Execute and validate generated D1 SQL using SQLite.")
    parser.add_argument("export_dir", type=Path)
    args = parser.parse_args()
    print(json.dumps(validate(args.export_dir), indent=2))

if __name__ == "__main__":
    main()
