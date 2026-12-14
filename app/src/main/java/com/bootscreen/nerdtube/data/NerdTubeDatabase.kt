package com.bootscreen.nerdtube.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Dao
interface NerdTubeDao {
    @Query("SELECT * FROM library_entries WHERE vid = :vid LIMIT 1")
    suspend fun libraryEntry(vid: String): LibraryEntryEntity?

    @Query("SELECT * FROM library_entries")
    suspend fun allLibraryEntries(): List<LibraryEntryEntity>

    @Query("SELECT vid FROM library_entries WHERE hiddenAt IS NOT NULL")
    suspend fun hiddenVideoIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLibraryEntry(entry: LibraryEntryEntity)

    suspend fun upsertVideoMeta(video: VideoItem, update: (LibraryEntryEntity) -> LibraryEntryEntity) {
        val existing = libraryEntry(video.vid)
        val base = existing?.copy(
            title = video.title.ifBlank { existing.title },
            channel = video.channel.ifBlank { existing.channel },
            primaryTopic = video.primaryTopic.ifBlank { existing.primaryTopic },
            contentType = video.contentType.ifBlank { existing.contentType },
            durationSeconds = if (video.durationSeconds > 0) video.durationSeconds else existing.durationSeconds,
            views = if (video.views > 0L) video.views else existing.views,
            published = video.published.ifBlank { existing.published },
            hnRecommenders = if (video.hnRecommenders > 0) video.hnRecommenders else existing.hnRecommenders,
            hnMentions = if (video.hnMentions > 0) video.hnMentions else existing.hnMentions
        ) ?: LibraryEntryEntity(
            vid = video.vid,
            title = video.title,
            channel = video.channel,
            primaryTopic = video.primaryTopic,
            contentType = video.contentType,
            durationSeconds = video.durationSeconds,
            views = video.views,
            published = video.published,
            hnRecommenders = video.hnRecommenders,
            hnMentions = video.hnMentions
        )
        upsertLibraryEntry(update(base))
    }

    suspend fun addLike(video: VideoItem, timestamp: Long = System.currentTimeMillis()) =
        upsertVideoMeta(video) { it.copy(likedAt = timestamp) }

    @Query("UPDATE library_entries SET likedAt = NULL WHERE vid = :vid")
    suspend fun removeLike(vid: String)

    suspend fun addWatchLater(video: VideoItem, timestamp: Long = System.currentTimeMillis()) =
        upsertVideoMeta(video) { it.copy(watchLaterAt = timestamp) }

    @Query("UPDATE library_entries SET watchLaterAt = NULL WHERE vid = :vid")
    suspend fun removeWatchLater(vid: String)

    suspend fun recordWatch(video: VideoItem, timestamp: Long = System.currentTimeMillis()) =
        upsertVideoMeta(video) { it.copy(lastWatchedAt = timestamp) }

    @Query("UPDATE library_entries SET positionSeconds = :positionSeconds, durationSeconds = CASE WHEN :durationSeconds > 0 THEN :durationSeconds ELSE durationSeconds END WHERE vid = :vid")
    suspend fun updatePlaybackPosition(vid: String, positionSeconds: Int, durationSeconds: Int)

    suspend fun hideRecommendation(video: VideoItem, timestamp: Long = System.currentTimeMillis()) =
        upsertVideoMeta(video) { it.copy(hiddenAt = timestamp) }

    @Query("UPDATE library_entries SET hiddenAt = NULL WHERE hiddenAt IS NOT NULL")
    suspend fun resetHiddenRecommendations()

    @Query("UPDATE library_entries SET lastWatchedAt = NULL, positionSeconds = 0 WHERE lastWatchedAt IS NOT NULL")
    suspend fun clearHistory()

    @Query("UPDATE library_entries SET lastWatchedAt = NULL, positionSeconds = 0 WHERE vid = :vid")
    suspend fun clearHistoryFor(vid: String)

    @Query("UPDATE library_entries SET likedAt = NULL WHERE likedAt IS NOT NULL")
    suspend fun clearLikes()

    @Query("UPDATE library_entries SET watchLaterAt = NULL WHERE watchLaterAt IS NOT NULL")
    suspend fun clearWatchLater()

    @Query("DELETE FROM library_entries")
    suspend fun clearAllLibrary()

    @Query("SELECT COUNT(*) FROM library_entries WHERE lastWatchedAt IS NOT NULL")
    suspend fun historyCount(): Int

    @Query("SELECT * FROM library_entries WHERE likedAt IS NOT NULL ORDER BY likedAt DESC")
    suspend fun likedVideos(): List<LibraryEntryEntity>

    @Query("SELECT * FROM library_entries WHERE watchLaterAt IS NOT NULL ORDER BY watchLaterAt DESC")
    suspend fun watchLaterVideos(): List<LibraryEntryEntity>

    @Query("SELECT * FROM library_entries WHERE lastWatchedAt IS NOT NULL ORDER BY lastWatchedAt DESC LIMIT :limit")
    suspend fun watchHistory(limit: Int = 200): List<LibraryEntryEntity>

    @Query("""SELECT * FROM library_entries
        WHERE lastWatchedAt IS NOT NULL AND positionSeconds > 5 AND (durationSeconds = 0 OR positionSeconds < durationSeconds - 15)
        ORDER BY lastWatchedAt DESC LIMIT :limit""")
    suspend fun continueWatching(limit: Int = 15): List<LibraryEntryEntity>

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun playlists(): List<PlaylistEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, subject = :subject WHERE id = :id")
    suspend fun updatePlaylist(id: Long, name: String, subject: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun deletePlaylistItems(playlistId: Long)

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun playlistItems(playlistId: Long): List<PlaylistItemEntity>

    @Query("SELECT COUNT(*) FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun playlistItemCount(playlistId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND vid = :vid")
    suspend fun removePlaylistItem(playlistId: Long, vid: String)

    @Query("UPDATE playlist_items SET position = :position WHERE playlistId = :playlistId AND vid = :vid")
    suspend fun updatePlaylistItemPosition(playlistId: Long, vid: String, position: Int)

    // Search history
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    suspend fun recentSearches(limit: Int = 15): List<SearchHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSearchQuery(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

@Database(
    entities = [
        LibraryEntryEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        SearchHistoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class NerdTubeDatabase : RoomDatabase() {
    abstract fun dao(): NerdTubeDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN title TEXT NOT NULL DEFAULT ''")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN channel TEXT NOT NULL DEFAULT ''")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN primaryTopic TEXT NOT NULL DEFAULT ''")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN contentType TEXT NOT NULL DEFAULT ''")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN hnRecommenders INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN hnMentions INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("DROP TABLE IF EXISTS videos")
                connection.execSQL("DROP TABLE IF EXISTS mentions")
                connection.execSQL("DROP TABLE IF EXISTS related_videos")
                connection.execSQL("DROP TABLE IF EXISTS taxonomy_areas")
                connection.execSQL("DROP TABLE IF EXISTS taxonomy_categories")
                connection.execSQL("DROP TABLE IF EXISTS dataset_state")
                connection.execSQL("DROP TABLE IF EXISTS video_search")
                connection.execSQL("DROP TABLE IF EXISTS mention_search")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN durationSeconds INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN views INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN published TEXT NOT NULL DEFAULT ''")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN positionSeconds INTEGER NOT NULL DEFAULT 0")
                connection.execSQL("ALTER TABLE library_entries ADD COLUMN hiddenAt INTEGER")
                connection.execSQL("CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, subject TEXT NOT NULL DEFAULT '', createdAt INTEGER NOT NULL)")
                connection.execSQL("CREATE TABLE IF NOT EXISTS playlist_items (playlistId INTEGER NOT NULL, vid TEXT NOT NULL, position INTEGER NOT NULL, title TEXT NOT NULL DEFAULT '', channel TEXT NOT NULL DEFAULT '', primaryTopic TEXT NOT NULL DEFAULT '', contentType TEXT NOT NULL DEFAULT '', durationSeconds INTEGER NOT NULL DEFAULT 0, views INTEGER NOT NULL DEFAULT 0, published TEXT NOT NULL DEFAULT '', addedAt INTEGER NOT NULL, PRIMARY KEY(playlistId, vid))")
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_items_playlistId ON playlist_items(playlistId)")
                connection.execSQL("CREATE TABLE IF NOT EXISTS search_history (query TEXT NOT NULL PRIMARY KEY, searchedAt INTEGER NOT NULL)")
            }
        }
    }
}
