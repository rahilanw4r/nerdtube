package com.bootscreen.nerdtube.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Dao
interface NerdTubeDao {
    @Query("SELECT * FROM library_entries WHERE vid = :vid LIMIT 1")
    suspend fun libraryEntry(vid: String): LibraryEntryEntity?

    @Query(
        """INSERT INTO library_entries(vid, title, channel, primaryTopic, contentType, hnRecommenders, hnMentions, likedAt, watchLaterAt, lastWatchedAt)
        VALUES(:vid, :title, :channel, :primaryTopic, :contentType, :hnRecommenders, :hnMentions, :timestamp, NULL, NULL)
        ON CONFLICT(vid) DO UPDATE SET
            title = CASE WHEN :title != '' THEN :title ELSE library_entries.title END,
            channel = CASE WHEN :channel != '' THEN :channel ELSE library_entries.channel END,
            primaryTopic = CASE WHEN :primaryTopic != '' THEN :primaryTopic ELSE library_entries.primaryTopic END,
            contentType = CASE WHEN :contentType != '' THEN :contentType ELSE library_entries.contentType END,
            hnRecommenders = CASE WHEN :hnRecommenders > 0 THEN :hnRecommenders ELSE library_entries.hnRecommenders END,
            hnMentions = CASE WHEN :hnMentions > 0 THEN :hnMentions ELSE library_entries.hnMentions END,
            likedAt = :timestamp"""
    )
    suspend fun addLike(
        vid: String,
        title: String,
        channel: String,
        primaryTopic: String,
        contentType: String,
        hnRecommenders: Int,
        hnMentions: Int,
        timestamp: Long
    )

    @Query("UPDATE library_entries SET likedAt = NULL WHERE vid = :vid")
    suspend fun removeLike(vid: String)

    @Query(
        """INSERT INTO library_entries(vid, title, channel, primaryTopic, contentType, hnRecommenders, hnMentions, likedAt, watchLaterAt, lastWatchedAt)
        VALUES(:vid, :title, :channel, :primaryTopic, :contentType, :hnRecommenders, :hnMentions, NULL, :timestamp, NULL)
        ON CONFLICT(vid) DO UPDATE SET
            title = CASE WHEN :title != '' THEN :title ELSE library_entries.title END,
            channel = CASE WHEN :channel != '' THEN :channel ELSE library_entries.channel END,
            primaryTopic = CASE WHEN :primaryTopic != '' THEN :primaryTopic ELSE library_entries.primaryTopic END,
            contentType = CASE WHEN :contentType != '' THEN :contentType ELSE library_entries.contentType END,
            hnRecommenders = CASE WHEN :hnRecommenders > 0 THEN :hnRecommenders ELSE library_entries.hnRecommenders END,
            hnMentions = CASE WHEN :hnMentions > 0 THEN :hnMentions ELSE library_entries.hnMentions END,
            watchLaterAt = :timestamp"""
    )
    suspend fun addWatchLater(
        vid: String,
        title: String,
        channel: String,
        primaryTopic: String,
        contentType: String,
        hnRecommenders: Int,
        hnMentions: Int,
        timestamp: Long
    )

    @Query("UPDATE library_entries SET watchLaterAt = NULL WHERE vid = :vid")
    suspend fun removeWatchLater(vid: String)

    @Query(
        """INSERT INTO library_entries(vid, title, channel, primaryTopic, contentType, hnRecommenders, hnMentions, likedAt, watchLaterAt, lastWatchedAt)
        VALUES(:vid, :title, :channel, :primaryTopic, :contentType, :hnRecommenders, :hnMentions, NULL, NULL, :timestamp)
        ON CONFLICT(vid) DO UPDATE SET
            title = CASE WHEN :title != '' THEN :title ELSE library_entries.title END,
            channel = CASE WHEN :channel != '' THEN :channel ELSE library_entries.channel END,
            primaryTopic = CASE WHEN :primaryTopic != '' THEN :primaryTopic ELSE library_entries.primaryTopic END,
            contentType = CASE WHEN :contentType != '' THEN :contentType ELSE library_entries.contentType END,
            hnRecommenders = CASE WHEN :hnRecommenders > 0 THEN :hnRecommenders ELSE library_entries.hnRecommenders END,
            hnMentions = CASE WHEN :hnMentions > 0 THEN :hnMentions ELSE library_entries.hnMentions END,
            lastWatchedAt = :timestamp"""
    )
    suspend fun recordWatch(
        vid: String,
        title: String,
        channel: String,
        primaryTopic: String,
        contentType: String,
        hnRecommenders: Int,
        hnMentions: Int,
        timestamp: Long
    )

    @Query("UPDATE library_entries SET lastWatchedAt = NULL WHERE lastWatchedAt IS NOT NULL")
    suspend fun clearHistory()

    @Query("UPDATE library_entries SET likedAt = NULL WHERE likedAt IS NOT NULL")
    suspend fun clearLikes()

    @Query("UPDATE library_entries SET watchLaterAt = NULL WHERE watchLaterAt IS NOT NULL")
    suspend fun clearWatchLater()

    @Query("UPDATE library_entries SET lastWatchedAt = NULL WHERE vid = :vid")
    suspend fun clearHistoryFor(vid: String)

    @Query("SELECT COUNT(*) FROM library_entries WHERE lastWatchedAt IS NOT NULL")
    suspend fun historyCount(): Int

    @Query("SELECT * FROM library_entries WHERE likedAt IS NOT NULL ORDER BY likedAt DESC")
    suspend fun likedVideos(): List<LibraryEntryEntity>

    @Query("SELECT * FROM library_entries WHERE watchLaterAt IS NOT NULL ORDER BY watchLaterAt DESC")
    suspend fun watchLaterVideos(): List<LibraryEntryEntity>

    @Query("SELECT * FROM library_entries WHERE lastWatchedAt IS NOT NULL ORDER BY lastWatchedAt DESC LIMIT :limit")
    suspend fun watchHistory(limit: Int = 100): List<LibraryEntryEntity>
}

@Database(entities = [LibraryEntryEntity::class], version = 4, exportSchema = false)
abstract class NerdTubeDatabase : RoomDatabase() {
    abstract fun dao(): NerdTubeDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("CREATE TABLE IF NOT EXISTS library_entries (vid TEXT NOT NULL PRIMARY KEY, likedAt INTEGER, watchLaterAt INTEGER, lastWatchedAt INTEGER)")
            }
        }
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
    }
}
