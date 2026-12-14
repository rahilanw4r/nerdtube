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
 * HTTP client for the production NerdTube Cloudflare Workers catalogue API.
 */
class NerdTubeApiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun meta(): CatalogueMetaResponse {
        val dto: WorkerMetaDto = getJson("/v1/meta")
        return CatalogueMetaResponse(
            videoCount = dto.videoCount,
            mentionCount = dto.mentionCount,
            recommendersCount = dto.recommendersCount
        )
    }

    suspend fun home(limit: Int = 20, offset: Int = 0): VideoPageResponse {
        val dto: WorkerHomeDto = getJson("/v1/home?limit=$limit&offset=$offset")
        val list = if (dto.feed.isNotEmpty()) dto.feed else dto.picks
        return VideoPageResponse(
            items = list.map { it.toVideoItem() },
            hasMore = dto.hasMore
        )
    }

    suspend fun browse(
        type: String = "",
        topic: String = "",
        sort: String = "recommended",
        limit: Int = 30,
        offset: Int = 0
    ): VideoPageResponse {
        val qs = buildString {
            append("?type=").append(encode(type))
            append("&topic=").append(encode(topic))
            append("&sort=").append(encode(sort.ifBlank { "recommended" }))
            append("&limit=").append(limit)
            append("&offset=").append(offset)
        }
        val dto: WorkerVideoPageDto = getJson("/v1/videos$qs")
        return VideoPageResponse(
            items = dto.items.map { it.toVideoItem() },
            hasMore = dto.hasMore
        )
    }

    suspend fun categories(): CategoriesResponse {
        val dto: WorkerCategoriesDto = getJson("/v1/categories")
        return CategoriesResponse(
            contentTypes = dto.contentTypes.filter { it.isNotBlank() },
            topics = dto.topics.take(40).map {
                TopicCount(id = it.id, name = it.name, videoCount = it.videoCount)
            }
        )
    }

    suspend fun search(query: String, limit: Int = 30, offset: Int = 0): VideoPageResponse {
        val dto: WorkerVideoPageDto = getJson("/v1/search?q=${encode(query)}&limit=$limit&offset=$offset")
        return VideoPageResponse(
            items = dto.items.map { it.toVideoItem() },
            hasMore = dto.hasMore
        )
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse {
        val dto: WorkerVideoDetailDto = getJson("/v1/videos/${encode(vid)}")
        return VideoDetailResponse(
            video = dto.video.toVideoItem(),
            mentions = dto.mentions.map { it.toMentionItem() }
        )
    }

    suspend fun relatedVideos(vid: String, limit: Int = 10): List<VideoItem> {
        val dto: WorkerRelatedDto = getJson("/v1/videos/${encode(vid)}/related?limit=$limit")
        return dto.items.map { it.toVideoItem() }
    }

    private suspend inline fun <reified T> getJson(path: String): T = withContext(Dispatchers.IO) {
        val url = URL("$API_ORIGIN$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 12_000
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

    private companion object {
        const val API_ORIGIN = "https://nerdtube-api.rahilanw4r.workers.dev"
    }
}
