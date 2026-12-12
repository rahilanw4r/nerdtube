package com.bootscreen.nerdtube.data

/** A parameterised full-text search statement. User text only ever travels in [args]. */
class SearchSql(val sql: String, val args: Array<Any>) {
    companion object {
        private const val TEMPLATE = """
            SELECT videos.* FROM videos
            INNER JOIN (
                SELECT vid, MIN(relevance) AS relevance
                FROM (
                    SELECT vid, bm25(video_search) AS relevance
                    FROM video_search WHERE video_search MATCH ?
                    UNION ALL
                    SELECT vid, bm25(mention_search) AS relevance
                    FROM mention_search WHERE mention_search MATCH ?
                )
                GROUP BY vid
            ) matches ON matches.vid = videos.vid
            WHERE videos.shelfLife != 'news'
            ORDER BY matches.relevance ASC, videos.score DESC, videos.vid
            LIMIT ? OFFSET ?
        """

        fun build(match: String, limit: Int, offset: Int): SearchSql =
            SearchSql(TEMPLATE.trimIndent(), arrayOf<Any>(match, match, limit, offset))
    }
}
