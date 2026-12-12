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
    @Query("SELECT * FROM videos WHERE vid = :vid LIMIT 1") suspend fun video(vid: String): VideoEntity?
    @Query("SELECT DISTINCT contentType FROM videos WHERE contentType != '' ORDER BY contentType") suspend fun contentTypes(): List<String>
    @Query("SELECT DISTINCT primaryTopic FROM videos WHERE primaryTopic != '' ORDER BY primaryTopic") suspend fun topics(): List<String>
    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND hnRecommenders > 0 ORDER BY score DESC LIMIT :limit") suspend fun homePicks(limit: Int): List<VideoEntity>

    @Query("""
        SELECT videos.* FROM videos INNER JOIN (
          SELECT vid, MIN(relevance) relevance FROM (
            SELECT vid, bm25(video_search) relevance FROM video_search WHERE video_search MATCH :matchQuery
            UNION ALL
            SELECT vid, bm25(mention_search) relevance FROM mention_search WHERE mention_search MATCH :matchQuery
          ) GROUP BY vid
        ) matches ON matches.vid=videos.vid
        WHERE videos.shelfLife != 'news' AND (:type='' OR videos.contentType=:type) AND (:topic='' OR videos.primaryTopic=:topic)
        ORDER BY CASE WHEN :sort='discussed' THEN videos.hnMentions END DESC,
          CASE WHEN :sort='recommenders' THEN videos.hnRecommenders END DESC,
          CASE WHEN :sort='recent' THEN videos.hnLastYear END DESC,
          CASE WHEN :sort='score' THEN videos.score END DESC, matches.relevance ASC, videos.score DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun searchVideos(matchQuery: String, type: String = "", topic: String = "", sort: String = "score", limit: Int = 30, offset: Int = 0): List<VideoEntity>

    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND (:type = '' OR contentType = :type) AND (:topic = '' OR primaryTopic = :topic) ORDER BY CASE WHEN :sort = 'discussed' THEN hnMentions END DESC, CASE WHEN :sort = 'recommenders' THEN hnRecommenders END DESC, CASE WHEN :sort = 'recent' THEN hnLastYear END DESC, CASE WHEN :sort = 'score' THEN score END DESC, score DESC LIMIT :limit OFFSET :offset")
    suspend fun browseVideos(type: String, topic: String, sort: String, limit: Int, offset: Int): List<VideoEntity>
    @Query("SELECT * FROM mentions WHERE vid = :vid AND stance IN ('rec', 'strong_rec') ORDER BY month DESC") suspend fun recommendationsFor(vid: String): List<MentionEntity>
}

@Database(entities = [VideoEntity::class, MentionEntity::class, RelatedVideoEntity::class, TaxonomyAreaEntity::class, TaxonomyCategoryEntity::class, DatasetStateEntity::class], version = 2, exportSchema = false)
abstract class NerdTubeDatabase : RoomDatabase() {
    abstract fun dao(): NerdTubeDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) = FtsSchema.install(db)
        }
    }
}
