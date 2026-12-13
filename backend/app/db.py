from __future__ import annotations

import os
import sqlite3
from contextlib import contextmanager
from pathlib import Path

DB_PATH = Path(os.getenv("NERDTUBE_DB_PATH", "/data/nerdtube.db"))


def connect() -> sqlite3.Connection:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(DB_PATH, timeout=15)
    db.row_factory = sqlite3.Row
    db.execute("PRAGMA foreign_keys = ON")
    db.execute("PRAGMA busy_timeout = 15000")
    return db


@contextmanager
def database():
    db = connect()
    try:
        yield db
    finally:
        db.close()


def ready() -> bool:
    if not DB_PATH.exists():
        return False
    try:
        with database() as db:
            row = db.execute("SELECT name FROM sqlite_master WHERE name='videos'").fetchone()
            return row is not None
    except sqlite3.Error:
        return False
