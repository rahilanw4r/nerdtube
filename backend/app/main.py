from __future__ import annotations

import json
import re
import sqlite3
from contextlib import asynccontextmanager
from typing import Any

from fastapi import FastAPI, HTTPException, Query, Response
from fastapi.middleware.cors import CORSMiddleware

from .db import database, ready

TOKEN_RE = re.compile(r"[\\w-]{2,}", re.UNICODE)
MAX_PAGE_SIZE = 50


@asynccontextmanager
async def lifespan(_: FastAPI):
    yield


app = FastAPI(
    title="NerdTube API",
    version="1.0.0",
    description="Public catalogue API. No user accounts or personal-library endpoints.",
    lifespan=lifespan,
)
# Native Android clients do not require CORS. These headers only support the public
# read-only API documentation and optional web clients; no credentials are enabled.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["GET"],
    allow_headers=["*"],
)


def video_dict(row: sqlite3.Row) -> dict[str, Any]:
    item = dict(row)
    for key in ("tags", "categories", "quote", "hn"):
        try:
            item[key] = json.loads(item.pop(f"{key}_json") or ("[]" if key in ("tags", "categories") else "null"))
        except (TypeError, json.JSONDecodeError):
            item[key] = [] if key in ("tags", "categories") else None
    return item


def page_size(limit: int) -> int:
    return max(1, min(limit, MAX_PAGE_SIZE))


def base_video_query() -> str:
    return """SELECT videos.vid, videos.url, videos.title, videos.channel, videos.summary,
        videos.why_hn, videos.content_type, videos.level, videos.shelf_life,
        videos.primary_topic, videos.tags_json, videos.categories_json, videos.quote_json,
        videos.hn_json, videos.hn_mentions, videos.hn_recommenders, videos.hn_rec_months,
        videos.hn_strong_recs, videos.hn_first_year, videos.hn_last_year, videos.score
        FROM videos"""


@app.get("/health")
def health():
    return {"status": "ok" if ready() else "not_ready", "catalogue_ready": ready()}


@app.get("/v1/meta")
def metadata():
    if not ready():
        raise HTTPException(503, "Catalogue has not been imported yet")
    with database() as db:
        row = db.execute("SELECT COUNT(*) videos FROM videos").fetchone()
        mentions = db.execute("SELECT COUNT(*) FROM mentions").fetchone()[0]
        return {"video_count": row["videos"], "mention_count": mentions, "api_version": "1"}


@app.get("/v1/home")
def home(limit: int = Query(12, ge=1, le=MAX_PAGE_SIZE)):
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    with database() as db:
        picks = db.execute(base_video_query() + """
            WHERE shelf_life != 'news' AND hn_recommenders > 0
            ORDER BY score DESC, vid LIMIT ?""", (page_size(limit),)).fetchall()
        hidden = db.execute(base_video_query() + """
            WHERE shelf_life != 'news' AND hn_recommenders BETWEEN 1 AND 5
            ORDER BY score DESC, vid LIMIT 8""").fetchall()
        discussed = db.execute(base_video_query() + """
            WHERE shelf_life != 'news' ORDER BY hn_mentions DESC, score DESC, vid LIMIT 8""").fetchall()
        return {"picks": [video_dict(x) for x in picks],
                "hidden_gems": [video_dict(x) for x in hidden],
                "most_discussed": [video_dict(x) for x in discussed]}


@app.get("/v1/categories")
def categories():
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    with database() as db:
        types = [r[0] for r in db.execute(
            "SELECT DISTINCT content_type FROM videos WHERE content_type != '' ORDER BY content_type")]
        topics = [dict(r) for r in db.execute(
            "SELECT primary_topic AS id, primary_topic AS name, COUNT(*) AS video_count "
            "FROM videos WHERE primary_topic != '' AND shelf_life != 'news' "
            "GROUP BY primary_topic ORDER BY video_count DESC, name")]
        return {"content_types": types, "topics": topics}


@app.get("/v1/videos")
def browse(
    type: str = "",
    topic: str = "",
    sort: str = "recommended",
    limit: int = Query(30, ge=1, le=MAX_PAGE_SIZE),
    offset: int = Query(0, ge=0, le=1_000_000),
):
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    order = {
        "recommended": "score DESC",
        "discussed": "hn_mentions DESC, score DESC",
        "recommenders": "hn_recommenders DESC, score DESC",
        "recent": "hn_last_year DESC, score DESC",
    }.get(sort)
    if order is None:
        raise HTTPException(400, "Unsupported sort value")
    sql = base_video_query() + """
        WHERE shelf_life != 'news' AND (? = '' OR content_type = ?)
          AND (? = '' OR primary_topic = ?)
        ORDER BY """ + order + ", vid LIMIT ? OFFSET ?"
    with database() as db:
        rows = db.execute(sql, (type, type, topic, topic, page_size(limit), offset)).fetchall()
        return {"items": [video_dict(r) for r in rows], "limit": page_size(limit),
                "offset": offset, "has_more": len(rows) == page_size(limit)}


@app.get("/v1/search")
def search(
    q: str = Query(..., min_length=1, max_length=160),
    limit: int = Query(30, ge=1, le=MAX_PAGE_SIZE),
    offset: int = Query(0, ge=0, le=1_000_000),
):
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    terms = list(dict.fromkeys(TOKEN_RE.findall(q.casefold())))[:12]
    if not terms:
        return {"items": [], "limit": page_size(limit), "offset": offset, "has_more": False}
    match = " AND ".join('"' + term.replace('"', '""') + '"*' for term in terms)
    sql = """WITH hits AS (
        SELECT vid, bm25(video_search) AS rank FROM video_search WHERE video_search MATCH ?
        UNION ALL
        SELECT vid, bm25(mention_search) AS rank FROM mention_search WHERE mention_search MATCH ?
    ), ranked AS (SELECT vid, MIN(rank) AS rank FROM hits GROUP BY vid)
    """ + base_video_query().replace("SELECT", "SELECT", 1) + """
        INNER JOIN ranked ON ranked.vid = videos.vid
        WHERE videos.shelf_life != 'news'
        ORDER BY ranked.rank ASC, videos.score DESC, videos.vid
        LIMIT ? OFFSET ?"""
    with database() as db:
        rows = db.execute(sql, (match, match, page_size(limit), offset)).fetchall()
        return {"items": [video_dict(r) for r in rows], "limit": page_size(limit),
                "offset": offset, "has_more": len(rows) == page_size(limit)}


@app.get("/v1/videos/{vid}")
def detail(vid: str):
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    with database() as db:
        row = db.execute(base_video_query() + " WHERE vid = ? LIMIT 1", (vid,)).fetchone()
        if row is None:
            raise HTTPException(404, "Video not found")
        mentions = db.execute("""SELECT hn_comment_id, hn_url, author, month,
            story_title, stance, why, quote, text FROM mentions
            WHERE vid = ? AND stance IN ('rec', 'strong_rec')
            ORDER BY month DESC LIMIT 100""", (vid,)).fetchall()
        return {"video": video_dict(row), "mentions": [dict(m) for m in mentions]}


@app.get("/v1/videos/{vid}/related")
def related(vid: str, limit: int = Query(8, ge=1, le=20)):
    if not ready():
        raise HTTPException(503, "Catalogue is being prepared")
    with database() as db:
        exists = db.execute("SELECT 1 FROM videos WHERE vid = ?", (vid,)).fetchone()
        if not exists:
            raise HTTPException(404, "Video not found")
        rows = db.execute(base_video_query() + """
            INNER JOIN related_videos r ON r.related_vid = videos.vid
            WHERE r.vid = ? AND videos.shelf_life != 'news'
            ORDER BY r.shared_recommenders DESC, videos.score DESC LIMIT ?""",
            (vid, min(limit, 20))).fetchall()
        return {"items": [video_dict(r) for r in rows]}


@app.get("/")
def root(response: Response):
    response.headers["Cache-Control"] = "public, max-age=60"
    return {"name": "NerdTube API", "docs": "/docs", "health": "/health", "version": "1"}
