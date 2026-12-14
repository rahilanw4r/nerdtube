PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS videos (
  vid TEXT PRIMARY KEY,
  url TEXT NOT NULL,
  title TEXT NOT NULL,
  channel TEXT NOT NULL DEFAULT '',
  summary TEXT NOT NULL DEFAULT '',
  why_hn TEXT NOT NULL DEFAULT '',
  content_type TEXT NOT NULL DEFAULT '',
  level TEXT NOT NULL DEFAULT '',
  shelf_life TEXT NOT NULL DEFAULT '',
  primary_topic TEXT NOT NULL DEFAULT '',
  tags_json TEXT NOT NULL DEFAULT '[]',
  categories_json TEXT NOT NULL DEFAULT '[]',
  quote_json TEXT,
  hn_json TEXT NOT NULL DEFAULT '{}',
  hn_mentions INTEGER NOT NULL DEFAULT 0,
  hn_recommenders INTEGER NOT NULL DEFAULT 0,
  hn_rec_months INTEGER NOT NULL DEFAULT 0,
  hn_strong_recs INTEGER NOT NULL DEFAULT 0,
  hn_first_year INTEGER,
  hn_last_year INTEGER,
  score REAL NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_videos_topic ON videos(primary_topic);
CREATE INDEX IF NOT EXISTS idx_videos_type ON videos(content_type);
CREATE INDEX IF NOT EXISTS idx_videos_score ON videos(score DESC);
CREATE INDEX IF NOT EXISTS idx_videos_mentions ON videos(hn_mentions DESC);
CREATE INDEX IF NOT EXISTS idx_videos_recommenders ON videos(hn_recommenders DESC);

CREATE TABLE IF NOT EXISTS mentions (
  hn_comment_id INTEGER NOT NULL,
  hn_url TEXT NOT NULL DEFAULT '',
  vid TEXT NOT NULL,
  author TEXT NOT NULL DEFAULT '',
  month TEXT NOT NULL DEFAULT '',
  story_title TEXT NOT NULL DEFAULT '',
  stance TEXT NOT NULL DEFAULT '',
  why TEXT NOT NULL DEFAULT '',
  quote TEXT NOT NULL DEFAULT '',
  text TEXT NOT NULL DEFAULT '',
  PRIMARY KEY(hn_comment_id, vid),
  FOREIGN KEY(vid) REFERENCES videos(vid) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_mentions_video ON mentions(vid);
CREATE INDEX IF NOT EXISTS idx_mentions_stance ON mentions(stance);

CREATE TABLE IF NOT EXISTS related_videos (
  vid TEXT NOT NULL,
  related_vid TEXT NOT NULL,
  shared_recommenders INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY(vid, related_vid),
  FOREIGN KEY(vid) REFERENCES videos(vid) ON DELETE CASCADE,
  FOREIGN KEY(related_vid) REFERENCES videos(vid) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_related_source ON related_videos(vid);

CREATE VIRTUAL TABLE IF NOT EXISTS video_search USING fts5(
  vid UNINDEXED, title, channel, summary, why_hn, tags, categories,
  tokenize = 'unicode61'
);
CREATE VIRTUAL TABLE IF NOT EXISTS mention_search USING fts5(
  vid UNINDEXED, text, quote, why, story_title,
  tokenize = 'unicode61'
);

CREATE TABLE IF NOT EXISTS catalogue_meta (
  key TEXT PRIMARY KEY,
  value TEXT NOT NULL
);
