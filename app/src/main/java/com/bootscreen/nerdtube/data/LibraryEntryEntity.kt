package com.bootscreen.nerdtube.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "library_entries")
data class LibraryEntryEntity(
    @PrimaryKey val vid: String,
    val likedAt: Long? = null,
    val watchLaterAt: Long? = null,
    val lastWatchedAt: Long? = null
)
