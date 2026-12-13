package com.bootscreen.nerdtube.data

/** Single online entry point for reading the NerdTube public catalogue API. */
class CatalogueRepository(private val api: NerdTubeApiClient) {

    suspend fun health(): HealthResponse = api.health()

    suspend fun meta(): CatalogueMetaResponse = api.meta()

    suspend fun homeShelves(): HomeShelves {
        val response = api.home(limit = 12)
        return HomeShelves(
            picks = response.picks,
            hidden = response.hiddenGems,
            discussed = response.mostDiscussed
        )
    }

    suspend fun categories(): CategoriesResponse = api.categories()

    suspend fun browse(
        type: String,
        topic: String,
        sort: String,
        limit: Int,
        offset: Int
    ): VideoPageResponse = api.browse(type = type, topic = topic, sort = sort, limit = limit, offset = offset)

    suspend fun search(query: String, limit: Int = 30, offset: Int = 0): List<VideoItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return api.search(trimmed, limit = limit, offset = offset).items
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse = api.videoDetail(vid)

    suspend fun relatedVideos(vid: String, limit: Int = 8): List<VideoItem> =
        api.relatedVideos(vid, limit = limit).items
}
