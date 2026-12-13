package com.bootscreen.nerdtube.data

import androidx.room.RoomRawQuery
import kotlinx.coroutines.CancellationException

data class HomeShelves(
    val personal: List<VideoEntity> = emptyList(),
    val picks: List<VideoEntity> = emptyList(),
    val hidden: List<VideoEntity> = emptyList(),
    val discussed: List<VideoEntity> = emptyList()
)

/** Single entry point for reading the catalogue, so screens never write SQL. */
class CatalogueRepository(private val dao: NerdTubeDao) {

    suspend fun homeShelves(): HomeShelves = HomeShelves(
        personal = queryOrDefault(emptyList()) { dao.personalizedVideos(8) },
        picks = queryOrDefault(emptyList()) { dao.homePicks(12) },
        hidden = queryOrDefault(emptyList()) {
            dao.browseVideos("", "", "score", 50, 0).filter { it.hnRecommenders in 1..5 }.take(6)
        },
        discussed = queryOrDefault(emptyList()) { dao.browseVideos("", "", "discussed", 6, 0) }
    )

    suspend fun contentTypes(): List<String> =
        queryOrDefault(emptyList()) { dao.contentTypes() }

    suspend fun popularTopics(limit: Int = 40): List<String> =
        queryOrDefault(emptyList()) { dao.popularTopics(limit) }

    suspend fun browse(type: String, topic: String, sort: String, limit: Int, offset: Int): List<VideoEntity> =
        dao.browseVideos(type, topic, sort, limit, offset)

    /** Ranked full-text search over video metadata and Hacker News recommendation comments. */
    suspend fun search(query: String, limit: Int = 60, offset: Int = 0): List<VideoEntity> {
        val match = SearchQueryBuilder.build(query)
        if (match.isBlank()) return emptyList()
        val statement = SearchSql.build(match, limit, offset)
        return dao.searchVideos(RoomRawQuery(statement.sql) { bind ->
            bind.bindText(1, match)
            bind.bindText(2, match)
            bind.bindLong(3, limit.toLong())
            bind.bindLong(4, offset.toLong())
        })
    }

    private suspend fun <T> queryOrDefault(default: T, query: suspend () -> T): T =
        try {
            query()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            default
        }
}
