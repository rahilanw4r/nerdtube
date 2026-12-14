package com.bootscreen.nerdtube.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class VideoQuote(
    val text: String? = null,
    val hnCommentId: Long? = null,
    val year: String? = null
)

data class VideoItem(
    val vid: String,
    val url: String = "https://www.youtube.com/watch?v=$vid",
    val title: String = "",
    val channel: String = "",
    val published: String = "",
    val views: Long = 0L,
    val summary: String = "",
    val whyHn: String = "",
    val contentType: String = "",
    val level: String = "",
    val shelfLife: String = "",
    val primaryTopic: String = "",
    val tags: List<String> = emptyList(),
    val quote: VideoQuote? = null,
    val hnMentions: Int = 0,
    val hnRecommenders: Int = 0,
    val hnFirstYear: Int? = null,
    val hnLastYear: Int? = null,
    val durationSeconds: Int = 0,
    val score: Double = 0.0
)

data class MentionItem(
    val hnCommentId: Long = 0L,
    val hnUrl: String = "",
    val author: String = "",
    val month: String = "",
    val storyTitle: String = "",
    val stance: String = "",
    val why: String = "",
    val quote: String = "",
    val text: String = ""
)

data class TopicCount(
    val id: String,
    val name: String,
    val videoCount: Int = 0
)

data class CategoriesResponse(
    val contentTypes: List<String> = emptyList(),
    val topics: List<TopicCount> = emptyList()
)

data class VideoPageResponse(
    val items: List<VideoItem> = emptyList(),
    val hasMore: Boolean = false
)

data class VideoDetailResponse(
    val video: VideoItem,
    val mentions: List<MentionItem> = emptyList()
)

data class CatalogueMetaResponse(
    val videoCount: Int = 0,
    val mentionCount: Int = 0,
    val recommendersCount: Int = 0
)

@Serializable
internal data class WorkerQuoteDto(
    val text: String? = null,
    val id: Long? = null,
    @SerialName("hn_comment_id") val hnCommentId: Long? = null,
    val year: String? = null
)

@Serializable
internal data class WorkerHnDto(
    val mentions: Int = 0,
    val recommenders: Int = 0,
    val first: String? = null,
    val last: String? = null
)

@Serializable
internal data class WorkerVideoDto(
    val vid: String,
    val url: String = "",
    val title: String = "",
    val channel: String = "",
    val summary: String = "",
    @SerialName("why_hn") val whyHn: String = "",
    @SerialName("content_type") val contentType: String = "",
    val level: String = "",
    @SerialName("shelf_life") val shelfLife: String = "",
    @SerialName("primary_topic") val primaryTopic: String = "",
    val tags: List<String> = emptyList(),
    val quote: WorkerQuoteDto? = null,
    val hn: WorkerHnDto? = null,
    @SerialName("duration_s") val durationSeconds: Int = 0,
    val score: Double = 0.0
) {
    fun toVideoItem(): VideoItem = VideoItem(
        vid = vid,
        url = url.ifBlank { "https://www.youtube.com/watch?v=$vid" },
        title = title,
        channel = channel,
        summary = summary,
        whyHn = whyHn,
        contentType = contentType,
        level = level,
        shelfLife = shelfLife,
        primaryTopic = primaryTopic,
        tags = tags,
        quote = quote?.let { VideoQuote(text = it.text, hnCommentId = it.id ?: it.hnCommentId, year = it.year) },
        hnMentions = hn?.mentions ?: 0,
        hnRecommenders = hn?.recommenders ?: 0,
        hnFirstYear = hn?.first?.toIntOrNull(),
        hnLastYear = hn?.last?.toIntOrNull(),
        durationSeconds = durationSeconds,
        score = score
    )
}

@Serializable
internal data class WorkerMentionDto(
    val id: Long = 0L,
    @SerialName("hn_url") val hnUrl: String = "",
    val author: String = "",
    val ym: String = "",
    val story: String = "",
    val stance: String = "",
    val why: String = "",
    val quote: String = "",
    val text: String = ""
) {
    fun toMentionItem(): MentionItem = MentionItem(
        hnCommentId = id,
        hnUrl = hnUrl.ifBlank { if (id > 0L) "https://news.ycombinator.com/item?id=$id" else "" },
        author = author,
        month = ym,
        storyTitle = story,
        stance = stance,
        why = why,
        quote = quote,
        text = text
    )
}

@Serializable
internal data class WorkerHomeDto(
    val feed: List<WorkerVideoDto> = emptyList(),
    val picks: List<WorkerVideoDto> = emptyList(),
    @SerialName("hidden_gems") val hiddenGems: List<WorkerVideoDto> = emptyList(),
    @SerialName("most_discussed") val mostDiscussed: List<WorkerVideoDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false
)

@Serializable
internal data class WorkerVideoPageDto(
    val items: List<WorkerVideoDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false
)

@Serializable
internal data class WorkerVideoDetailDto(
    val video: WorkerVideoDto,
    val mentions: List<WorkerMentionDto> = emptyList()
)

@Serializable
internal data class WorkerRelatedDto(
    val items: List<WorkerVideoDto> = emptyList()
)

@Serializable
internal data class WorkerTopicDto(
    val id: String,
    val name: String,
    @SerialName("video_count") val videoCount: Int = 0
)

@Serializable
internal data class WorkerCategoriesDto(
    @SerialName("content_types") val contentTypes: List<String> = emptyList(),
    val topics: List<WorkerTopicDto> = emptyList()
)

@Serializable
internal data class WorkerMetaDto(
    @SerialName("video_count") val videoCount: Int = 0,
    @SerialName("mention_count") val mentionCount: Int = 0,
    @SerialName("recommenders_count") val recommendersCount: Int = 0
)

fun formatDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return ""
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatViews(views: Long): String {
    if (views <= 0L) return ""
    return when {
        views >= 1_000_000L -> "%.1fM views".format(views / 1_000_000.0).replace(".0M", "M")
        views >= 1_000L -> "${views / 1_000L}K views"
        else -> "$views views"
    }
}

fun formatPublishedYear(published: String): String {
    if (published.length < 4) return ""
    val year = published.take(4)
    return if (year.all { it.isDigit() }) year else ""
}
