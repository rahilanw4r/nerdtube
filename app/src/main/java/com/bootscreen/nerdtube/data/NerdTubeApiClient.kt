package com.bootscreen.nerdtube.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiException(val statusCode: Int, message: String) : IOException(message)

/**
 * Lightweight HTTP client for the public read-only HackerTube / NerdTube catalogue API.
 */
class NerdTubeApiClient(private val baseUrlProvider: () -> String) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun meta(): CatalogueMetaResponse {
        val stats: HackerTubeStatsDto = getJson("/api/stats")
        return CatalogueMetaResponse(
            videoCount = stats.videos,
            mentionCount = stats.comments,
            recommendersCount = stats.recommenders
        )
    }

    suspend fun list(
        type: String = "",
        area: String = "",
        sort: String = "",
        limit: Int = 30,
        offset: Int = 0
    ): VideoPageResponse {
        val qs = buildString {
            append("?offset=").append(offset)
            append("&n=").append(limit)
            if (sort.isNotBlank()) append("&sort=").append(encode(sort))
            if (area.isNotBlank()) append("&area=").append(encode(area))
            if (type.isNotBlank()) append("&type=").append(encode(type))
        }
        val rows: List<HackerTubeVideoDto> = getJson("/api/list$qs")
        return VideoPageResponse(
            items = rows.map { it.toVideoItem() },
            hasMore = rows.size >= limit
        )
    }

    suspend fun categories(): CategoriesResponse {
        val areas: List<HackerTubeAreaDto> = getJson("/api/browse")
        return CategoriesResponse(
            contentTypes = DEFAULT_CONTENT_TYPES,
            topics = areas.map { TopicCount(id = it.id, name = it.name, videoCount = it.count) }
        )
    }

    suspend fun search(query: String): List<VideoItem> {
        val response: HackerTubeSearchDto = getJson("/api/search?q=${encode(query)}")
        return response.results.map { it.toVideoItem() }
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse {
        val dto: HackerTubeVideoDetailDto = getJson("/api/video?vid=${encode(vid)}")
        return VideoDetailResponse(
            video = dto.video.toVideoItem(),
            mentions = dto.comments.map { it.toMentionItem() }
        )
    }

    suspend fun relatedVideos(vid: String, limit: Int = 8): List<VideoItem> {
        val rows: List<HackerTubeVideoDto> = getJson("/api/related?vid=${encode(vid)}&n=$limit")
        return rows.map { it.toVideoItem() }
    }

    private suspend inline fun <reified T> getJson(path: String): T = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(baseUrlProvider())
        val url = URL("$base$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NerdTube-Android")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw ApiException(code, "Server returned HTTP $code")
            }
            json.decodeFromString<T>(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

    companion object {
        private val DEFAULT_CONTENT_TYPES = listOf(
            "talk", "lecture", "documentary", "course", "tutorial", "explainer", "demo", "interview"
        )

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
