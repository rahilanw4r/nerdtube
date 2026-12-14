package com.bootscreen.nerdtube.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** On-device personal library entry (likes, watch later, history, progress, hidden state). */
@Entity(tableName = "library_entries")
data class LibraryEntryEntity(
    @PrimaryKey val vid: String,
    val title: String = "",
    val channel: String = "",
    val primaryTopic: String = "",
    val contentType: String = "",
    val durationSeconds: Int = 0,
    val views: Long = 0L,
    val published: String = "",
    val hnRecommenders: Int = 0,
    val hnMentions: Int = 0,
    val likedAt: Long? = null,
    val watchLaterAt: Long? = null,
    val lastWatchedAt: Long? = null,
    val positionSeconds: Int = 0,
    val hiddenAt: Long? = null
) {
    fun toVideoItem(): VideoItem = VideoItem(
        vid = vid,
        title = title.ifBlank { vid },
        channel = channel,
        published = published,
        views = views,
        primaryTopic = primaryTopic,
        contentType = contentType,
        durationSeconds = durationSeconds,
        hnRecommenders = hnRecommenders,
        hnMentions = hnMentions
    )

    val progressFraction: Float
        get() = if (durationSeconds > 0 && positionSeconds > 0) {
            (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

/** Local learning playlist. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val subject: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** Item inside a local learning playlist. */
@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "vid"],
    indices = [Index("playlistId")]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val vid: String,
    val position: Int,
    val title: String = "",
    val channel: String = "",
    val primaryTopic: String = "",
    val contentType: String = "",
    val durationSeconds: Int = 0,
    val views: Long = 0L,
    val published: String = "",
    val addedAt: Long = System.currentTimeMillis()
) {
    fun toVideoItem(): VideoItem = VideoItem(
        vid = vid,
        title = title.ifBlank { vid },
        channel = channel,
        published = published,
        views = views,
        primaryTopic = primaryTopic,
        contentType = contentType,
        durationSeconds = durationSeconds
    )
}

/** Local search query history. */
@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)
