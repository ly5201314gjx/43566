package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoSourceDao {
    @Query("SELECT * FROM video_sources ORDER BY isDefault DESC, isEnabled DESC, id ASC")
    fun observeAllSources(): Flow<List<VideoSourceEntity>>

    @Query("SELECT * FROM video_sources ORDER BY isDefault DESC, id ASC")
    suspend fun getAllSources(): List<VideoSourceEntity>

    @Query("SELECT * FROM video_sources WHERE id = :id LIMIT 1")
    suspend fun getSourceById(id: Long): VideoSourceEntity?

    @Query("SELECT COUNT(*) FROM video_sources")
    suspend fun countSources(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: VideoSourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sources: List<VideoSourceEntity>)

    @Update
    suspend fun updateSource(source: VideoSourceEntity)

    @Query("UPDATE video_sources SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE video_sources SET isDefault = 1, isEnabled = 1 WHERE id = :id")
    suspend fun setDefaultSource(id: Long)

    @Query("UPDATE video_sources SET latencyMs = :latencyMs WHERE id = :id")
    suspend fun updateLatency(id: Long, latencyMs: Long)

    @Query("DELETE FROM video_sources WHERE id = :id")
    suspend fun deleteSourceById(id: Long)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY updatedAt DESC LIMIT 50")
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE vodKey = :vodKey LIMIT 1")
    suspend fun getByVodKey(vodKey: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE vodKey = :vodKey")
    suspend fun deleteByVodKey(vodKey: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE vodKey = :vodKey)")
    fun observeIsFavorite(vodKey: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE vodKey = :vodKey)")
    suspend fun isFavorite(vodKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE vodKey = :vodKey")
    suspend fun deleteByVodKey(vodKey: String)
}

@Dao
interface SkipConfigDao {
    @Query("SELECT * FROM skip_configs WHERE vodKey = :vodKey LIMIT 1")
    fun observeConfig(vodKey: String): Flow<SkipConfigEntity?>

    @Query("SELECT * FROM skip_configs WHERE vodKey = :vodKey LIMIT 1")
    suspend fun getConfig(vodKey: String): SkipConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: SkipConfigEntity)
}

@Dao
interface DownloadTaskDao {
    @Query("SELECT * FROM download_tasks ORDER BY createdAt DESC")
    fun observeAllTasks(): Flow<List<DownloadTaskEntity>>

    @Query("SELECT * FROM download_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTask(taskId: String): DownloadTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: DownloadTaskEntity)

    @Query("UPDATE download_tasks SET status = :status, progress = :progress, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, localFilePath = :localFilePath, errorMessage = :errorMessage WHERE taskId = :taskId")
    suspend fun updateProgress(
        taskId: String,
        status: String,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long,
        localFilePath: String,
        errorMessage: String
    )

    @Query("DELETE FROM download_tasks WHERE taskId = :taskId")
    suspend fun deleteById(taskId: String)

    @Query("DELETE FROM download_tasks")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 20")
    fun observeHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun delete(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}
