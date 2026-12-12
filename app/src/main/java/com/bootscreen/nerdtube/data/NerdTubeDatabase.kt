package com.bootscreen.nerdtube.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Dao
interface NerdTubeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertVideos(items: List<VideoEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMentions(items: List<MentionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRelated(items: List<RelatedVideoEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAreas(items: List<TaxonomyAreaEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCategories(items: List<TaxonomyCategoryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setDatasetState(state: DatasetStateEntity)
    @Query("SELECT * FROM dataset_state WHERE id = 1") suspend fun datasetState(): DatasetStateEntity?
    @Query("SELECT COUNT(*) FROM videos") suspend fun videoCount(): Int
    @Query("SELECT COUNT(*) FROM mentions") suspend fun mentionCount(): Int
    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND hnRecommenders > 0 ORDER BY score DESC LIMIT :limit") suspend fun recommendedVideos(limit: Int): List<VideoEntity>
    @Query("SELECT * FROM videos WHERE vid = :vid LIMIT 1") suspend fun video(vid: String): VideoEntity?\n    @Query("SELECT * FROM videos WHERE vid IN (:ids)") suspend fun videosByIds(ids: List<String>): List<VideoEntity>
    @Query("SELECT DISTINCT contentType FROM videos WHERE contentType != '' ORDER BY contentType") suspend fun contentTypes(): List<String>
    @Query("SELECT DISTINCT primaryTopic FROM videos WHERE primaryTopic != '' ORDER BY primaryTopic") suspend fun topics(): List<String>
    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND hnRecommenders > 0 ORDER BY score DESC LIMIT :limit") suspend fun homePicks(limit: Int): List<VideoEntity>

    @androidx.room.RawQuery
    suspend fun searchVideos(query: androidx.sqlite.db.SupportSQLiteQuery): List<VideoEntity>

    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND (:type = '' OR contentType = :type) AND (:topic = '' OR primaryTopic = :topic) ORDER BY CASE WHEN :sort = 'discussed' THEN hnMentions END DESC, CASE WHEN :sort = 'recommenders' THEN hnRecommenders END DESC, CASE WHEN :sort = 'recent' THEN hnLastYear END DESC, CASE WHEN :sort = 'score' THEN score END DESC, score DESC LIMIT :limit OFFSET :offset")
    suspend fun browseVideos(type: String, topic: String, sort: String, limit: Int, offset: Int): List<VideoEntity>
    @Query("SELECT * FROM mentions WHERE vid = :vid AND stance IN ('rec', 'strong_rec') ORDER BY month DESC") suspend fun recommendationsFor(vid: String): List<MentionEntity>

    @Query("""
        WITH seed_edges(candidateVid, affinity) AS (
            SELECT rv.relatedVid,
                rv.sharedRecommenders * (
                    CASE WHEN le.likedAt IS NOT NULL THEN 3
                         WHEN le.watchLaterAt IS NOT NULL THEN 2
                         ELSE 1 END
                )
            FROM related_videos rv
            INNER JOIN library_entries le ON le.vid = rv.vid
            WHERE le.likedAt IS NOT NULL OR le.watchLaterAt IS NOT NULL OR le.lastWatchedAt IS NOT NULL

            UNION ALL

            SELECT rv.vid,
                rv.sharedRecommenders * (
                    CASE WHEN le.likedAt IS NOT NULL THEN 3
                         WHEN le.watchLaterAt IS NOT NULL THEN 2
                         ELSE 1 END
                )
            FROM related_videos rv
            INNER JOIN library_entries le ON le.vid = rv.relatedVid
            WHERE le.likedAt IS NOT NULL OR le.watchLaterAt IS NOT NULL OR le.lastWatchedAt IS NOT NULL
        ),
        ranked AS (
            SELECT candidateVid, SUM(affinity) AS affinity
            FROM seed_edges
            GROUP BY candidateVid
        )
        SELECT videos.*
        FROM videos
        INNER JOIN ranked ON ranked.candidateVid = videos.vid
        WHERE videos.shelfLife != 'news'
          AND NOT EXISTS (
              SELECT 1 FROM library_entries seen
              WHERE seen.vid = videos.vid
                AND (seen.likedAt IS NOT NULL OR seen.watchLaterAt IS NOT NULL OR seen.lastWatchedAt IS NOT NULL)
          )
        ORDER BY ranked.affinity DESC, videos.score DESC
        LIMIT :limit
    """)
    suspend fun personalizedVideos(limit: Int): List<VideoEntity>

    @Query("SELECT * FROM library_entries WHERE vid = :vid LIMIT 1")
    suspend fun libraryEntry(vid: String): LibraryEntryEntity?

    @Query("""INSERT INTO library_entries(vid, likedAt, watchLaterAt, lastWatchedAt) VALUES(:vid, :timestamp, NULL, NULL)
        ON CONFLICT(vid) DO UPDATE SET likedAt = :timestamp""")
    suspend fun addLike(vid: String, timestamp: Long)

    @Query("UPDATE library_entries SET likedAt = NULL WHERE vid = :vid")
    suspend fun removeLike(vid: String)

    @Query("""INSERT INTO library_entries(vid, likedAt, watchLaterAt, lastWatchedAt) VALUES(:vid, NULL, :timestamp, NULL)
        ON CONFLICT(vid) DO UPDATE SET watchLaterAt = :timestamp""")
    suspend fun addWatchLater(vid: String, timestamp: Long)

    @Query("UPDATE library_entries SET watchLaterAt = NULL WHERE vid = :vid")
    suspend fun removeWatchLater(vid: String)

    @Query("""INSERT INTO library_entries(vid, likedAt, watchLaterAt, lastWatchedAt) VALUES(:vid, NULL, NULL, :timestamp)
        ON CONFLICT(vid) DO UPDATE SET lastWatchedAt = :timestamp""")
    suspend fun recordWatch(vid: String, timestamp: Long)

    @Query("UPDATE library_entries SET lastWatchedAt = NULL WHERE lastWatchedAt IS NOT NULL")
    suspend fun clearHistory()

    @Query("UPDATE library_entries SET lastWatchedAt = NULL WHERE vid = :vid")
    suspend fun clearHistoryFor(vid: String)

    @Query("""SELECT videos.* FROM videos INNER JOIN library_entries ON videos.vid = library_entries.vid
        WHERE library_entries.likedAt IS NOT NULL ORDER BY library_entries.likedAt DESC""")
    suspend fun likedVideos(): List<VideoEntity>

    @Query("""SELECT videos.* FROM videos INNER JOIN library_entries ON videos.vid = library_entries.vid
        WHERE library_entries.watchLaterAt IS NOT NULL ORDER BY library_entries.watchLaterAt DESC""")
    suspend fun watchLaterVideos(): List<VideoEntity>

    @Query("""SELECT videos.* FROM videos INNER JOIN library_entries ON videos.vid = library_entries.vid
        WHERE library_entries.lastWatchedAt IS NOT NULL ORDER BY library_entries.lastWatchedAt DESC LIMIT :limit""")
    suspend fun watchHistory(limit: Int = 100): List<VideoEntity>
}

@Database(entities = [VideoEntity::class, MentionEntity::class, RelatedVideoEntity::class, TaxonomyAreaEntity::class, TaxonomyCategoryEntity::class, DatasetStateEntity::class, LibraryEntryEntity::class], version = 3, exportSchema = false)
abstract class NerdTubeDatabase : RoomDatabase() {
    abstract fun dao(): NerdTubeDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) = FtsSchema.install(db)
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS library_entries (vid TEXT NOT NULL PRIMARY KEY, likedAt INTEGER, watchLaterAt INTEGER, lastWatchedAt INTEGER)")
            }
        }
    }
}
