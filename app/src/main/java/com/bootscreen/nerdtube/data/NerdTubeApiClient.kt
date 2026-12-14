package com.bootscreen.nerdtube.data

import com.bootscreen.nerdtube.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiException(val statusCode: Int, message: String) : IOException(message)

/** Read-only client for the NerdTube Cloudflare catalogue API. */
class NerdTubeApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun meta(): CatalogueMetaResponse {
        val stats: NerdTubeMetaDto = getJson("/v1/meta")
        return CatalogueMetaResponse(
            videoCount = stats.videoCount,
            mentionCount = stats.mentionCount,
            recommendersCount = stats.recommendersCount
        )
    }

    suspend fun home(limit: Int = 20, offset: Int = 0): VideoPageResponse {
        val page: NerdTubeHomeDto = getJson(
            "/v1/home?limit=${limit.coerceIn(1, 50)}&offset=${offset.coerceAtLeast(0)}"
        )
        return VideoPageResponse(
            items = page.feed.map { it.toVideoItem() },
            hasMore = page.hasMore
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
            append("&limit=").append(limit.coerceIn(1, 50))
            if (sort.isNotBlank()) append("&sort=").append(encode(sort))
            if (area.isNotBlank()) append("&topic=").append(encode(area))
            if (type.isNotBlank()) append("&type=").append(encode(type))
        }
        val page: NerdTubeVideoPageDto = getJson("/v1/videos$qs")
        return VideoPageResponse(
            items = page.items.map { it.toVideoItem() },
            hasMore = page.hasMore
        )
    }

    suspend fun categories(): CategoriesResponse {
        val response: NerdTubeCategoriesDto = getJson("/v1/categories")
        return CategoriesResponse(
            contentTypes = response.contentTypes,
            topics = response.topics.map {
                TopicCount(id = it.id, name = it.name, videoCount = it.videoCount)
            }
        )
    }

    suspend fun search(query: String): List<VideoItem> {
        val response: NerdTubeVideoPageDto =
            getJson("/v1/search?q=${encode(query)}&limit=30&offset=0")
        return response.items.map { it.toVideoItem() }
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse {
        val dto: NerdTubeVideoDetailDto = getJson("/v1/videos/${encode(vid)}")
        return VideoDetailResponse(
            video = dto.video.toVideoItem(),
            mentions = dto.mentions.map { it.toMentionItem() }
        )
    }

    suspend fun relatedVideos(vid: String, limit: Int = 10): List<VideoItem> {
        val response: NerdTubeRelatedDto =
            getJson("/v1/videos/${encode(vid)}/related?limit=${limit.coerceIn(1, 20)}")
        return response.items.map { it.toVideoItem() }
    }

    private suspend inline fun <reified T> getJson(path: String): T = withContext(Dispatchers.IO) {
        val origin = BuildConfig.NERDTUBE_API_BASE_URL.trimEnd('/')
        if (origin.contains("YOUR-SUBDOMAIN") || !origin.startsWith("https://")) {
            throw IOException("NerdTube API URL is not configured for this build.")
        }
        val url = URL("$origin$path")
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
                val message = runCatching {
                    json.decodeFromString<NerdTubeErrorDto>(body).error
                }.getOrNull() ?: "Server returned HTTP $code"
                throw ApiException(code, message)
            }
            json.decodeFromString<T>(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())

}
