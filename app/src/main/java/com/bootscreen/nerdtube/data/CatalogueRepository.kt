package com.bootscreen.nerdtube.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Single online entry point for reading the HackerTube / NerdTube catalogue API. */
class CatalogueRepository(private val api: NerdTubeApiClient) {

    suspend fun meta(): CatalogueMetaResponse = api.meta()

    suspend fun homeShelves(): HomeShelves = coroutineScope {
        val picks = async { api.list(sort = "", limit = 12, offset = 0).items }
        val mostRecommended = async { api.list(sort = "hn", limit = 10, offset = 0).items }
        val recent = async { api.list(sort = "recent", limit = 10, offset = 0).items }
        HomeShelves(
            picks = picks.await(),
            mostRecommended = mostRecommended.await(),
            recent = recent.await()
        )
    }

    suspend fun categories(): CategoriesResponse = api.categories()

    suspend fun browse(
        type: String,
        area: String,
        sort: String,
        limit: Int,
        offset: Int
    ): VideoPageResponse = api.list(type = type, area = area, sort = sort, limit = limit, offset = offset)

    suspend fun search(query: String): List<VideoItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return api.search(trimmed)
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse = api.videoDetail(vid)

    suspend fun relatedVideos(vid: String, limit: Int = 8): List<VideoItem> =
        api.relatedVideos(vid, limit = limit)
}
