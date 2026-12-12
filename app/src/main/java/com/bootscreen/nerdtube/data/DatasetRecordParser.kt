package com.bootscreen.nerdtube.data

import kotlinx.serialization.json.*

internal object DatasetRecordParser {
    fun video(o: JsonObject) = VideoEntity(
        vid = o.requiredString("vid"), url = o.requiredString("url"),
        title = o.requiredString("title"), channel = o.string("channel"),
        summary = o.string("summary"), whyHn = o.string("why_hn"),
        contentType = o.string("content_type"), level = o.string("level"),
        shelfLife = o.string("shelf_life"), primaryTopic = o.string("primary_topic"),
        tagsJson = o["tags"]?.toString() ?: "[]", categoriesJson = o["categories"]?.toString() ?: "[]",
        quoteText = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull,
        quoteHnCommentId = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("hn_comment_id")?.jsonPrimitive?.longOrNull,
        quoteYear = o["quote"]?.takeUnless { it is JsonNull }?.jsonObject?.get("year")?.jsonPrimitive?.contentOrNull,
        hnMentions = o["hn"].objInt("mentions"), hnRecommenders = o["hn"].objInt("recommenders"),
        hnRecMonths = o["hn"].objInt("rec_months"), hnStrongRecs = o["hn"].objInt("strong_recs"),
        hnStancesJson = o["hn"]?.jsonObject?.get("stances")?.toString() ?: "{}",
        hnFirstYear = o["hn"].objIntOrNull("first_year"), hnLastYear = o["hn"].objIntOrNull("last_year"),
        score = o["score"]?.jsonPrimitive?.doubleOrNull ?: 0.0
    )

    fun mention(o: JsonObject) = MentionEntity(
        hnCommentId = o.requiredLong("hn_comment_id"), hnUrl = o.string("hn_url"),
        vid = o.requiredString("vid"), author = o.string("author"), month = o.string("month"),
        storyTitle = o.string("story_title"), stance = o.string("stance"),
        why = o.string("why"), quote = o.string("quote"), text = o.string("text")
    )

    fun related(o: JsonObject): List<RelatedVideoEntity> =
        o["related"]?.jsonArray.orEmpty().map { item ->
            val r = item.jsonObject
            RelatedVideoEntity(o.requiredString("vid"), r.requiredString("vid"),
                r["shared_recommenders"]?.jsonPrimitive?.intOrNull ?: 0)
        }

    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()
    private fun JsonObject.requiredString(key: String) = string(key).also {
        require(it.isNotBlank()) { "Missing required '$key'" }
    }
    private fun JsonObject.requiredLong(key: String) =
        this[key]?.jsonPrimitive?.longOrNull ?: error("Missing required '$key'")
    private fun JsonElement?.objInt(key: String) =
        this?.jsonObject?.get(key)?.jsonPrimitive?.intOrNull ?: 0
    private fun JsonElement?.objIntOrNull(key: String) =
        this?.jsonObject?.get(key)?.jsonPrimitive?.intOrNull
}
