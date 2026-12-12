package com.bootscreen.nerdtube.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase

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
    @Query("SELECT * FROM videos WHERE shelfLife != 'news' AND hnRecommenders > 0 ORDER BY score DESC LIMIT :limit")
    suspend fun recommendedVideos(limit: Int): List<VideoEntity>
    @Query("SELECT * FROM videos WHERE vid = :vid LIMIT 1") suspend fun video(vid: String): VideoEntity?
    @Query("SELECT * FROM mentions WHERE vid = :vid AND stance IN ('rec', 'strong_rec') ORDER BY month DESC")
    suspend fun recommendationsFor(vid: String): List<MentionEntity>
}

@Database(
    entities = [
        VideoEntity::class, MentionEntity::class, RelatedVideoEntity::class,
        TaxonomyAreaEntity::class, TaxonomyCategoryEntity::class, DatasetStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NerdTubeDatabase : RoomDatabase() {
    abstract fun dao(): NerdTubeDao
}
