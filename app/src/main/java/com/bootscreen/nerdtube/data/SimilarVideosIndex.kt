package com.bootscreen.nerdtube.data

import android.content.Context
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the build-generated nearest-neighbour index once and keeps its compact
 * video-ID mapping in memory. The index contains IDs and cosine scores only.
 */
object SimilarVideosIndex {
    @Volatile private var cached: Map<String, List<String>>? = null

    suspend fun relatedVideoIds(context: Context, vid: String): List<String> =
        withContext(Dispatchers.IO) {
            val index = cached ?: synchronized(this@SimilarVideosIndex) {
                cached ?: runCatching {
                    context.applicationContext.assets.open("similar_videos.jsonl").bufferedReader().useLines { lines ->
                        lines.mapNotNull { line ->
                            runCatching {
                                val row = JSONObject(line)
                                val ids = row.optJSONArray("related") ?: return@runCatching null
                                val related = buildList {
                                    for (i in 0 until ids.length()) {
                                        val id = ids.optJSONObject(i)?.optString("vid").orEmpty()
                                        if (id.isNotBlank()) add(id)
                                    }
                                }
                                row.optString("vid").takeIf { it.isNotBlank() }?.let { it to related }
                            }.getOrNull()
                        }.toMap()
                    }
                }.getOrDefault(emptyMap()).also { cached = it }
            }
            index[vid].orEmpty()
        }
}
