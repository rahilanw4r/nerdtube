package com.bootscreen.nerdtube.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "videos", indices = [Index("score"), Index("primaryTopic"), Index("shelfLife")])
data class VideoEntity(
    @PrimaryKey val vid: String,
    val url: String,
    val title: String,
    val channel: String,
    val summary: String,
    val whyHn: String,
    val contentType: String,
    val level: String,
    val shelfLife: String,
    val primaryTopic: String,
    val tagsJson: String,
    val categoriesJson: String,
    val quoteText: String?,
    val quoteHnCommentId: Long?,
    val quoteYear: String?,
    val hnMentions: Int,
    val hnRecommenders: Int,
    val hnRecMonths: Int,
    val hnStrongRecs: Int,
    val hnStancesJson: String,
    val hnFirstYear: Int?,
    val hnLastYear: Int?,
    val score: Double
)

@Entity(tableName = "mentions", primaryKeys = ["hnCommentId", "vid"], indices = [Index("vid"), Index("stance")])
data class MentionEntity(
    val hnCommentId: Long,
    val hnUrl: String,
    val vid: String,
    val author: String,
    val month: String,
    val storyTitle: String,
    val stance: String,
    val why: String,
    val quote: String,
    val text: String
)

@Entity(tableName = "related_videos", primaryKeys = ["vid", "relatedVid"], indices = [Index("relatedVid")])
data class RelatedVideoEntity(val vid: String, val relatedVid: String, val sharedRecommenders: Int)

@Entity(tableName = "taxonomy_areas")
data class TaxonomyAreaEntity(@PrimaryKey val id: String, val name: String)

@Entity(tableName = "taxonomy_categories", indices = [Index("areaId")])
data class TaxonomyCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val areaId: String,
    val areaName: String
)

@Entity(tableName = "dataset_state")
data class DatasetStateEntity(
    @PrimaryKey val id: Int = 1,
    val exportDate: String,
    val videoCount: Int,
    val mentionCount: Int,
    val relatedCount: Int,
    val importedAtEpochMillis: Long
)
