package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.util.zip.ZipInputStream

class DatasetImporter(private val context: Context, private val database: NerdTubeDatabase) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    suspend fun importIfNeeded(): ImportResult = withContext(Dispatchers.IO) {
        val existing = database.dao().datasetState()
        if (existing != null && existing.exportDate == EXPORT_DATE) {
            return@withContext ImportResult.AlreadyImported(existing.videoCount, existing.mentionCount)
        }
        val dao = database.dao()
        var videoCount = 0
        var mentionCount = 0
        var relatedCount = 0
        var areas = emptyList<TaxonomyAreaEntity>()
        var categories = emptyList<TaxonomyCategoryEntity>()

        database.withTransaction {
            context.assets.open(ASSET_NAME).use { asset ->
                ZipInputStream(asset).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        when (entry.name.substringAfterLast('/')) {
                            "videos.jsonl" -> videoCount = readJsonLines(zip) { parseVideo(it) }.also { dao.insertVideos(it) }.size
                            "mentions.jsonl" -> {
                                var batch = ArrayList<MentionEntity>(BATCH_SIZE)
                                readEachLine(zip) { line ->
                                    batch += parseMention(line)
                                    if (batch.size >= BATCH_SIZE) {
                                        mentionCount += batch.size
                                        dao.insertMentions(batch)
                                        batch = ArrayList(BATCH_SIZE)
                                    }
                                }
                                if (batch.isNotEmpty()) {
                                    mentionCount += batch.size
                                    dao.insertMentions(batch)
                                }
                            }
                            "related.jsonl" -> {
                                var batch = ArrayList<RelatedVideoEntity>(BATCH_SIZE)
                                readEachLine(zip) { line ->
                                    batch += parseRelated(line)
                                    if (batch.size >= BATCH_SIZE) {
                                        relatedCount += batch.size
                                        dao.insertRelated(batch)
                                        batch = ArrayList(BATCH_SIZE)
                                    }
                                }
                                if (batch.isNotEmpty()) {
                                    relatedCount += batch.size
                                    dao.insertRelated(batch)
                                }
                            }
                            "taxonomy.json" -> {
                                val root = zip.bufferedReader(Charsets.UTF_8).readText().let(json::parseToJsonElement).jsonObject
                                val areaList = root["areas"]?.jsonArray.orEmpty()
                                areas = areaList.map { area ->
                                    val obj = area.jsonObject
                                    TaxonomyAreaEntity(obj.requiredString("id"), obj.requiredString("name"))
                                }
                                categories = areaList.flatMap { area ->
                                    val areaObj = area.jsonObject
                                    val areaId = areaObj.requiredString("id")
                                    val areaName = areaObj.requiredString("name")
                                    areaObj["categories"]?.jsonArray.orEmpty().map { category ->
                                        val obj = category.jsonObject
                                        TaxonomyCategoryEntity(
                                            id = obj.requiredString("id"),
                                            name = obj.requiredString("name"),
                                            description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                            areaId = areaId,
                                            areaName = areaName
                                        )
                                    }
                                }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            }
            check(videoCount > 0) { "Dataset archive did not contain videos.jsonl" }
            check(areas.isNotEmpty() && categories.isNotEmpty()) { "Dataset archive did not contain a valid taxonomy.json" }
            dao.insertAreas(areas)
            dao.insertCategories(categories)
            dao.setDatasetState(
                DatasetStateEntity(
                    exportDate = EXPORT_DATE,
                    videoCount = videoCount,
                    mentionCount = mentionCount,
                    relatedCount = relatedCount,
                    importedAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
        ImportResult.Imported(videoCount, mentionCount, relatedCount, categories.size)
    }

    private suspend fun <T> readJsonLines(input: java.io.InputStream, parser: (JsonObject) -> T): List<T> {
        val result = ArrayList<T>()
        readEachLine(input) { result += parser(json.parseToJsonElement(it).jsonObject) }
        return result
    }

    private suspend fun readEachLine(input: java.io.InputStream, consume: suspend (String) -> Unit) {
        input.bufferedReader(Charsets.UTF_8).useLines { lines ->
            // JSONL records are independent; blank lines are ignored.
            lines.forEach { line -> if (line.isNotBlank()) kotlinx.coroutines.runBlocking { consume(line) } }
        }
    }

    private fun parseVideo(o: JsonObject) = VideoEntity(
        vid = o.requiredString("vid"),
        url = o.requiredString("url"),
        title = o.requiredString("title"),
        channel = o.string("channel"),
        summary = o.string("summary"),
        whyHn = o.string("why_hn"),
        contentType = o.string("content_type"),
        level = o.string("level"),
        shelfLife = o.string("shelf_life"),
        primaryTopic = o.string("primary_topic"),
        tagsJson = o["tags"]?.toString() ?: "[]",
        categoriesJson = o["categories"]?.toString() ?: "[]",
        quoteText = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull,
        quoteHnCommentId = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("hn_comment_id")?.longOrNull,
        quoteYear = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("year")?.jsonPrimitive?.contentOrNull,
        hnMentions = o["hn"].objInt("mentions"),
        hnRecommenders = o["hn"].objInt("recommenders"),
        hnRecMonths = o["hn"].objInt("rec_months"),
        hnStrongRecs = o["hn"].objInt("strong_recs"),
        hnStancesJson = o["hn"]?.jsonObject?.get("stances")?.toString() ?: "{}",
        hnFirstYear = o["hn"].objIntOrNull("first_year"),
        hnLastYear = o["hn"].objIntOrNull("last_year"),
        score = o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
    )

    private fun parseMention(o: JsonObject) = MentionEntity(
        hnCommentId = o.requiredLong("hn_comment_id"),
        hnUrl = o.string("hn_url"),
        vid = o.requiredString("vid"),
        author = o.string("author"),
        month = o.string("month"),
        storyTitle = o.string("story_title"),
        stance = o.string("stance"),
        why = o.string("why"),
        quote = o.string("quote"),
        text = o.string("text")
    )

    private fun parseRelated(o: JsonObject): List<RelatedVideoEntity> =
        o["related"]?.jsonArray.orEmpty().map { item ->
            val r = item.jsonObject
            RelatedVideoEntity(o.requiredString("vid"), r.requiredString("vid"), r["shared_recommenders"]?.jsonPrimitive?.intOrNull ?: 0)
        }

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()
    private fun JsonObject.requiredString(key: String) = string(key).also { require(it.isNotBlank()) { "Missing required '$key'" } }
    private fun JsonObject.requiredLong(key: String) = this[key]?.jsonPrimitive?.longOrNull ?: error("Missing required '$key'")
    private fun JsonElement?.objInt(key: String) = this?.jsonObject?.get(key)?.jsonPrimitive?.intOrNull ?: 0
    private fun JsonElement?.objIntOrNull(key: String) = this?.jsonObject?.get(key)?.jsonPrimitive?.intOrNull

    companion object {
        const val EXPORT_DATE = "2026-10-31"
        const val ASSET_NAME = "hackertube-data.zip"
        private const val BATCH_SIZE = 500
    }
}

sealed interface ImportResult {
    data class Imported(val videos: Int, val mentions: Int, val related: Int, val categories: Int) : ImportResult
    data class AlreadyImported(val videos: Int, val mentions: Int) : ImportResult
}
