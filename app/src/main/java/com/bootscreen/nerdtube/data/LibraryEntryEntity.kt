package com.bootscreen.nerdtube.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** On-device personal library entry (likes, watch later, watch history). Never sent to the server. */
@Entity(tableName = "library_entries")
data class LibraryEntryEntity(
    @PrimaryKey val vid: String,
    val title: String = "",
    val channel: String = "",
    val primaryTopic: String = "",
    val contentType: String = "",
    val hnRecommenders: Int = 0,
    val hnMentions: Int = 0,
    val likedAt: Long? = null,
    val watchLaterAt: Long? = null,
    val lastWatchedAt: Long? = null
) {
    fun toVideoItem(): VideoItem = VideoItem(
        vid = vid,
        title = title.ifBlank { vid },
        channel = channel,
        primaryTopic = primaryTopic,
        contentType = contentType,
        hnRecommenders = hnRecommenders,
        hnMentions = hnMentions
    )
}
