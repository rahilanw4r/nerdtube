package com.bootscreen.nerdtube.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.util.zip.ZipInputStream

class DatasetImporter(private val context: Context, private val database: NerdTubeDatabase) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    suspend fun importIfNeeded(onStep: (String) -> Unit = {}): ImportResult = withContext(Dispatchers.IO) {
        val existing = database.dao().datasetState()
        if (existing != null && existing.exportDate == EXPORT_DATE) {
            return@withContext ImportResult.AlreadyImported(existing.videoCount, existing.mentionCount)
        }
        val dao = database.dao()
        onStep("Opening the catalogue archive")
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
                            "videos.jsonl" -> {
                                onStep("Reading videos")
                                videoCount = readJsonLines(zip) { DatasetRecordParser.video(it) }.also { dao.insertVideos(it) }.size
                            }
                            "mentions.jsonl" -> {
                                onStep("Reading Hacker News comments (the longest step)")
                                var batch = ArrayList<MentionEntity>(BATCH_SIZE)
                                readEachLine(zip) { line ->
                                    batch += DatasetRecordParser.mention(json.parseToJsonElement(line).jsonObject)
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
                                onStep("Linking related videos")
                                var batch = ArrayList<RelatedVideoEntity>(BATCH_SIZE)
                                readEachLine(zip) { line ->
                                    batch += DatasetRecordParser.related(json.parseToJsonElement(line).jsonObject)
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
                                onStep("Reading topics")
                                val root = zip.reader(Charsets.UTF_8).readText().let(json::parseToJsonElement).jsonObject
                                val areaList = root["areas"]?.jsonArray.orEmpty()
                                areas = areaList.map { area ->
                                    val obj = area.jsonObject
                                    TaxonomyAreaEntity(obj["id"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: error("Taxonomy area missing id"), obj["name"]?.jsonPrimitive?.content ?: error("Taxonomy area missing name"))
                                }
                                categories = areaList.flatMap { area ->
                                    val areaObj = area.jsonObject
                                    val areaId = areaObj["id"]?.jsonPrimitive?.content ?: error("Taxonomy area missing id")
                                    val areaName = areaObj["name"]?.jsonPrimitive?.content ?: error("Taxonomy area missing name")
                                    areaObj["categories"]?.jsonArray.orEmpty().map { category ->
                                        val obj = category.jsonObject
                                        TaxonomyCategoryEntity(
                                            id = obj["id"]?.jsonPrimitive?.content ?: error("Taxonomy category missing id"),
                                            name = obj["name"]?.jsonPrimitive?.content ?: error("Taxonomy category missing name"),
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
            onStep("Finishing up")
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
        val reader = input.bufferedReader(Charsets.UTF_8)
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isNotBlank()) consume(line)
        }
    }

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
