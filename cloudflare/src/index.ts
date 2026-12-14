export interface Env {
  DB: D1Database;
}

type VideoRow = {
  vid: string; url: string; title: string; channel: string; summary: string;
  why_hn: string; content_type: string; level: string; shelf_life: string;
  primary_topic: string; tags_json: string; categories_json: string;
  quote_json: string | null; hn_json: string; hn_mentions: number;
  hn_recommenders: number; hn_rec_months: number; hn_strong_recs: number;
  hn_first_year: number | null; hn_last_year: number | null; score: number;
};

const MAX_LIMIT = 50;
const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

function json(data: unknown, status = 200, cache = "public, max-age=60, s-maxage=300"): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": cache, ...CORS },
  });
}

function error(message: string, status: number): Response {
  return json({ error: message }, status, "no-store");
}

function boundedInt(value: string | null, fallback: number, min: number, max: number): number {
  const parsed = value === null ? fallback : Number(value);
  return Number.isInteger(parsed) ? Math.max(min, Math.min(max, parsed)) : fallback;
}

function video(row: VideoRow): Record<string, unknown> {
  const parse = (value: string | null, fallback: unknown) => {
    if (!value) return fallback;
    try { return JSON.parse(value); } catch { return fallback; }
  };
  const hn = parse(row.hn_json, {}) as Record<string, unknown>;
  const normalizedHn = {
    ...hn,
    mentions: row.hn_mentions,
    recommenders: row.hn_recommenders,
    first_year: row.hn_first_year ?? hn.first_year ?? hn.first ?? null,
    last_year: row.hn_last_year ?? hn.last_year ?? hn.last ?? null,
  };
  return {
    vid: row.vid, url: row.url, title: row.title, channel: row.channel,
    summary: row.summary, why_hn: row.why_hn, content_type: row.content_type,
    level: row.level, shelf_life: row.shelf_life, primary_topic: row.primary_topic,
    tags: parse(row.tags_json, []), categories: parse(row.categories_json, []),
    quote: parse(row.quote_json, null), hn: normalizedHn,
    duration_s: 0, score: row.score,
  };
}

const SELECT_VIDEO = `SELECT videos.vid,videos.url,videos.title,videos.channel,videos.summary,videos.why_hn,videos.content_type,videos.level,
  videos.shelf_life,videos.primary_topic,videos.tags_json,videos.categories_json,videos.quote_json,videos.hn_json,videos.hn_mentions,
  videos.hn_recommenders,videos.hn_rec_months,videos.hn_strong_recs,videos.hn_first_year,videos.hn_last_year,videos.score FROM videos`;

async function rows(db: D1Database, sql: string, values: unknown[] = []): Promise<VideoRow[]> {
  const result = await db.prepare(sql).bind(...values).all<VideoRow>();
  return result.results ?? [];
}

async function route(request: Request, env: Env): Promise<Response> {
  const url = new URL(request.url);
  const path = url.pathname.replace(/\/+$/, "") || "/";
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (request.method !== "GET") return error("Method not allowed", 405);

  if (path === "/" || path === "/health") {
    const check = await env.DB.prepare("SELECT COUNT(*) AS count FROM videos").first<{count:number}>();
    return json({ status: "ok", catalogue_ready: (check?.count ?? 0) > 0, video_count: check?.count ?? 0 });
  }

  if (path === "/v1/meta") {
    const [v, m, r] = await Promise.all([
      env.DB.prepare("SELECT COUNT(*) AS n FROM videos").first<{n:number}>(),
      env.DB.prepare("SELECT COUNT(*) AS n FROM mentions").first<{n:number}>(),
      env.DB.prepare("SELECT COALESCE(SUM(hn_recommenders),0) AS n FROM videos").first<{n:number}>(),
    ]);
    return json({ video_count: v?.n ?? 0, mention_count: m?.n ?? 0, recommenders_count: r?.n ?? 0, api_version: "1" });
  }

  if (path === "/v1/categories") {
    const [types, topics] = await Promise.all([
      env.DB.prepare("SELECT DISTINCT content_type FROM videos WHERE content_type != '' ORDER BY content_type").all<{content_type:string}>(),
      env.DB.prepare("SELECT primary_topic AS id, primary_topic AS name, COUNT(*) AS video_count FROM videos WHERE primary_topic != '' AND shelf_life != 'news' GROUP BY primary_topic ORDER BY video_count DESC, name").all<{id:string;name:string;video_count:number}>(),
    ]);
    return json({ content_types: (types.results ?? []).map(x => x.content_type), topics: topics.results ?? [] });
  }

  if (path === "/v1/home") {
    const limit = boundedInt(url.searchParams.get("limit"), 20, 1, MAX_LIMIT);
    const offset = boundedInt(url.searchParams.get("offset"), 0, 0, 1_000_000);
    const [feed, picks, hidden, discussed] = await Promise.all([
      rows(env.DB, SELECT_VIDEO + " WHERE shelf_life != 'news' ORDER BY score DESC, vid LIMIT ? OFFSET ?", [limit + 1, offset]),
      rows(env.DB, SELECT_VIDEO + " WHERE shelf_life != 'news' AND hn_recommenders > 0 ORDER BY score DESC, vid LIMIT ?", [12]),
      rows(env.DB, SELECT_VIDEO + " WHERE shelf_life != 'news' AND hn_recommenders BETWEEN 1 AND 5 ORDER BY score DESC, vid LIMIT 8"),
      rows(env.DB, SELECT_VIDEO + " WHERE shelf_life != 'news' ORDER BY hn_mentions DESC, score DESC, vid LIMIT 8"),
    ]);
    return json({
      feed: feed.slice(0, limit).map(video), limit, offset, has_more: feed.length > limit,
      picks: picks.map(video), hidden_gems: hidden.map(video), most_discussed: discussed.map(video)
    });
  }

  if (path === "/v1/videos") {
    const type = url.searchParams.get("type") ?? "";
    const topic = url.searchParams.get("topic") ?? url.searchParams.get("area") ?? "";
    const requestedSort = url.searchParams.get("sort") ?? "recommended";
    const sort = requestedSort === "hn" ? "discussed" : requestedSort;
    const limit = boundedInt(url.searchParams.get("limit"), 30, 1, MAX_LIMIT);
    const offset = boundedInt(url.searchParams.get("offset"), 0, 0, 1_000_000);
    const orderBy: Record<string,string> = {
      recommended: "score DESC", discussed: "hn_mentions DESC, score DESC",
      recommenders: "hn_recommenders DESC, score DESC", recent: "hn_last_year DESC, score DESC",
    };
    if (!(sort in orderBy)) return error("Unsupported sort value", 400);
    const found = await rows(env.DB, SELECT_VIDEO + `
      WHERE shelf_life != 'news' AND (? = '' OR content_type = ?)
      AND (? = '' OR primary_topic = ?)
      ORDER BY ${orderBy[sort]}, vid LIMIT ? OFFSET ?`,
      [type,type,topic,topic,limit+1,offset]);
    return json({ items: found.slice(0,limit).map(video), limit, offset, has_more: found.length > limit });
  }

  if (path === "/v1/search") {
    const q = (url.searchParams.get("q") ?? "").trim();
    if (!q || q.length > 160) return error("Search query must contain 1–160 characters", 400);
    const terms = q.toLowerCase().match(/[\p{L}\p{N}_-]{2,}/gu) ?? [];
    if (!terms.length) return json({ items: [], limit: 30, offset: 0, has_more: false });
    const limit = boundedInt(url.searchParams.get("limit"), 30, 1, MAX_LIMIT);
    const offset = boundedInt(url.searchParams.get("offset"), 0, 0, 1_000_000);
    const match = [...new Set(terms)].slice(0,12).map(t => '"' + t.replaceAll('"','""') + '"*').join(" AND ");
    const found = await rows(env.DB, `
      WITH hits AS (
        SELECT vid, bm25(video_search) AS rank FROM video_search WHERE video_search MATCH ?
        UNION ALL
        SELECT vid, bm25(mention_search) AS rank FROM mention_search WHERE mention_search MATCH ?
      ), ranked AS (SELECT vid, MIN(rank) AS rank FROM hits GROUP BY vid)
      ${SELECT_VIDEO} INNER JOIN ranked ON ranked.vid = videos.vid
      WHERE videos.shelf_life != 'news'
      ORDER BY ranked.rank ASC, videos.score DESC, videos.vid LIMIT ? OFFSET ?`,
      [match,match,limit+1,offset]);
    return json({ items: found.slice(0,limit).map(video), limit, offset, has_more: found.length > limit });
  }

  const detailMatch = path.match(/^\/v1\/videos\/([^/]+)$/);
  if (detailMatch) {
    const vid = decodeURIComponent(detailMatch[1]);
    const row = await env.DB.prepare(SELECT_VIDEO + " WHERE vid = ? LIMIT 1").bind(vid).first<VideoRow>();
    if (!row) return error("Video not found", 404);
    const comments = await env.DB.prepare(`SELECT hn_comment_id AS id, hn_url, author, month AS ym,
      story_title AS story, stance, why, quote, text FROM mentions
      WHERE vid = ? AND stance IN ('rec','strong_rec') ORDER BY month DESC LIMIT 100`).bind(vid).all();
    return json({ video: video(row), mentions: comments.results ?? [] });
  }

  const relatedMatch = path.match(/^\/v1\/videos\/([^/]+)\/related$/);
  if (relatedMatch) {
    const vid = decodeURIComponent(relatedMatch[1]);
    const exists = await env.DB.prepare("SELECT 1 AS ok FROM videos WHERE vid = ?").bind(vid).first();
    if (!exists) return error("Video not found", 404);
    const limit = boundedInt(url.searchParams.get("limit"), 8, 1, 20);
    const found = await rows(env.DB, SELECT_VIDEO + `
      INNER JOIN related_videos r ON r.related_vid = videos.vid
      WHERE r.vid = ? AND videos.shelf_life != 'news'
      ORDER BY r.shared_recommenders DESC, videos.score DESC LIMIT ?`, [vid,limit]);
    return json({ items: found.map(video) });
  }

  return error("Not found", 404);
}

export default {
  fetch(request: Request, env: Env): Promise<Response> {
    return route(request, env).catch((cause: unknown) => {
      console.error("NerdTube API request failed", cause);
      return error("Internal server error", 500);
    });
  },
};
