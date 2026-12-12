package com.bootscreen.nerdtube.data

import androidx.sqlite.db.SimpleSQLiteQuery

data class HomeShelves(
    val personal: List<VideoEntity> = emptyList(),
    val picks: List<VideoEntity> = emptyList(),
    val hidden: List<VideoEntity> = emptyList(),
    val discussed: List<VideoEntity> = emptyList()
)

/** Single entry point for reading the catalogue, so screens never write SQL. */
class CatalogueRepository(private val dao: NerdTubeDao) {

    suspend fun homeShelves(): HomeShelves = HomeShelves(
        personal = runCatching { dao.personalizedVideos(8) }.getOrDefault(emptyList()),
        picks = runCatching { dao.homePicks(12) }.getOrDefault(emptyList()),
        hidden = runCatching {
            dao.browseVideos("", "", "score", 50, 0).filter { it.hnRecommenders in 1..5 }.take(6)
        }.getOrDefault(emptyList()),
        discussed = runCatching { dao.browseVideos("", "", "discussed", 6, 0) }.getOrDefault(emptyList())
    )

    suspend fun contentTypes(): List<String> = runCatching { dao.contentTypes() }.getOrDefault(emptyList())

    suspend fun popularTopics(limit: Int = 40): List<String> =
        runCatching { dao.popularTopics(limit) }.getOrDefault(emptyList())

    suspend fun browse(type: String, topic: String, sort: String, limit: Int, offset: Int): List<VideoEntity> =
        dao.browseVideos(type, topic, sort, limit, offset)

    /** Ranked full-text search over video metadata and Hacker News recommendation comments. */
    suspend fun search(query: String, limit: Int = 60, offset: Int = 0): List<VideoEntity> {
        val match = SearchQueryBuilder.build(query)
        if (match.isBlank()) return emptyList()
        val statement = SearchSql.build(match, limit, offset)
        return dao.searchVideos(SimpleSQLiteQuery(statement.sql, statement.args))
    }
}
