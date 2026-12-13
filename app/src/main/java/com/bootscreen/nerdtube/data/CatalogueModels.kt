package com.bootscreen.nerdtube.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VideoQuote(
    val text: String? = null,
    @SerialName("hn_comment_id") val hnCommentId: Long? = null,
    val year: String? = null
)

@Serializable
data class VideoItem(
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
    val quote: VideoQuote? = null,
    @SerialName("hn_mentions") val hnMentions: Int = 0,
    @SerialName("hn_recommenders") val hnRecommenders: Int = 0,
    @SerialName("hn_rec_months") val hnRecMonths: Int = 0,
    @SerialName("hn_strong_recs") val hnStrongRecs: Int = 0,
    @SerialName("hn_first_year") val hnFirstYear: Int? = null,
    @SerialName("hn_last_year") val hnLastYear: Int? = null,
    val score: Double = 0.0
)

@Serializable
data class MentionItem(
    @SerialName("hn_comment_id") val hnCommentId: Long = 0L,
    @SerialName("hn_url") val hnUrl: String = "",
    val author: String = "",
    val month: String = "",
    @SerialName("story_title") val storyTitle: String = "",
    val stance: String = "",
    val why: String = "",
    val quote: String = "",
    val text: String = ""
)

@Serializable
data class HomeResponse(
    val picks: List<VideoItem> = emptyList(),
    @SerialName("hidden_gems") val hiddenGems: List<VideoItem> = emptyList(),
    @SerialName("most_discussed") val mostDiscussed: List<VideoItem> = emptyList()
)

@Serializable
data class TopicCount(
    val id: String,
    val name: String,
    @SerialName("video_count") val videoCount: Int = 0
)

@Serializable
data class CategoriesResponse(
    @SerialName("content_types") val contentTypes: List<String> = emptyList(),
    val topics: List<TopicCount> = emptyList()
)

@Serializable
data class VideoPageResponse(
    val items: List<VideoItem> = emptyList(),
    val limit: Int = 30,
    val offset: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false
)

@Serializable
data class VideoDetailResponse(
    val video: VideoItem,
    val mentions: List<MentionItem> = emptyList()
)

@Serializable
data class RelatedVideosResponse(
    val items: List<VideoItem> = emptyList()
)

@Serializable
data class CatalogueMetaResponse(
    @SerialName("video_count") val videoCount: Int = 0,
    @SerialName("mention_count") val mentionCount: Int = 0,
    @SerialName("api_version") val apiVersion: String = "1"
)

@Serializable
data class HealthResponse(
    val status: String = "not_ready",
    @SerialName("catalogue_ready") val catalogueReady: Boolean = false
)

data class HomeShelves(
    val picks: List<VideoItem> = emptyList(),
    val hidden: List<VideoItem> = emptyList(),
    val discussed: List<VideoItem> = emptyList()
)
