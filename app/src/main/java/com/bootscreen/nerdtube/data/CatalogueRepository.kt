package com.bootscreen.nerdtube.data

import java.util.concurrent.ConcurrentHashMap

/** Single online entry point for reading the HackerTube catalogue API with in-memory caching for instant navigation. */
class CatalogueRepository(private val api: NerdTubeApiClient) {

    private var cachedCategories: CategoriesResponse? = null
    private var cachedMeta: CatalogueMetaResponse? = null
    private val listCache = ConcurrentHashMap<String, VideoPageResponse>()
    private val detailCache = ConcurrentHashMap<String, VideoDetailResponse>()
    private val relatedCache = ConcurrentHashMap<String, List<VideoItem>>()

    suspend fun meta(): CatalogueMetaResponse =
        cachedMeta ?: api.meta().also { cachedMeta = it }

    suspend fun categories(): CategoriesResponse =
        cachedCategories ?: api.categories().also { cachedCategories = it }

    suspend fun home(limit: Int = 20, offset: Int = 0): VideoPageResponse =
        api.home(limit = limit, offset = offset)

    suspend fun browse(
        type: String = "",
        area: String = "",
        sort: String = "",
        limit: Int = 20,
        offset: Int = 0
    ): VideoPageResponse {
        val key = "$type|$area|$sort|$limit|$offset"
        if (offset == 0) {
            listCache[key]?.let { return it }
        }
        return api.list(type = type, area = area, sort = sort, limit = limit, offset = offset).also {
            if (offset == 0) listCache[key] = it
        }
    }

    suspend fun search(query: String): List<VideoItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return api.search(trimmed)
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse =
        detailCache[vid] ?: api.videoDetail(vid).also { detailCache[vid] = it }

    suspend fun relatedVideos(vid: String, limit: Int = 10): List<VideoItem> =
        relatedCache[vid] ?: api.relatedVideos(vid, limit = limit).also { relatedCache[vid] = it }

    fun clearCache() {
        cachedCategories = null
        cachedMeta = null
        listCache.clear()
        detailCache.clear()
        relatedCache.clear()
    }
}
