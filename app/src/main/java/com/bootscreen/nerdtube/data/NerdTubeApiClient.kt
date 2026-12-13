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
 * Lightweight HTTP client for the public read-only NerdTube catalogue API.
 * Uses HttpURLConnection + kotlinx.serialization with no third-party telemetry.
 */
class NerdTubeApiClient(private val baseUrlProvider: () -> String) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun health(): HealthResponse =
        getJson("/health")

    suspend fun meta(): CatalogueMetaResponse =
        getJson("/v1/meta")

    suspend fun home(limit: Int = 12): HomeResponse =
        getJson("/v1/home?limit=$limit")

    suspend fun categories(): CategoriesResponse =
        getJson("/v1/categories")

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
            append("&sort=").append(encode(sort))
            append("&limit=").append(limit)
            append("&offset=").append(offset)
        }
        return getJson("/v1/videos$qs")
    }

    suspend fun search(
        query: String,
        limit: Int = 30,
        offset: Int = 0
    ): VideoPageResponse {
        val qs = "?q=${encode(query)}&limit=$limit&offset=$offset"
        return getJson("/v1/search$qs")
    }

    suspend fun videoDetail(vid: String): VideoDetailResponse =
        getJson("/v1/videos/${encode(vid)}")

    suspend fun relatedVideos(vid: String, limit: Int = 8): RelatedVideosResponse =
        getJson("/v1/videos/${encode(vid)}/related?limit=$limit")

    private suspend inline fun <reified T> getJson(path: String): T = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(baseUrlProvider())
        val url = URL("$base$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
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
