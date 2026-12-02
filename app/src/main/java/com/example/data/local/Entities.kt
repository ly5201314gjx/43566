package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_sources")
data class VideoSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val apiUrl: String,
    val sourceType: String, // "MACCMS_JSON", "MACCMS_XML", "M3U_PLAYLIST", "OPEN_CURATED"
    val groupTag: String = "综合",
    val isEnabled: Boolean = true,
    val isDefault: Boolean = false,
    val isBuiltIn: Boolean = false,
    val latencyMs: Long = -1L, // -1 untested, -2 failed, >=0 ms
    val customUserAgent: String = "",
    val customReferer: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val vodKey: String, // "$sourceId:$vodId"
    val sourceId: Long,
    val sourceName: String,
    val vodId: String,
    val title: String,
    val posterUrl: String,
    val localDrawableName: String = "",
    val episodeIndex: Int = 0,
    val episodeName: String = "",
    val lineIndex: Int = 0,
    val playUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val vodKey: String, // "$sourceId:$vodId"
    val sourceId: Long,
    val sourceName: String,
    val vodId: String,
    val title: String,
    val posterUrl: String,
    val localDrawableName: String = "",
    val typeName: String = "",
    val remarks: String = "",
    val year: String = "",
    val score: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skip_configs")
data class SkipConfigEntity(
    @PrimaryKey val vodKey: String,
    val introSeconds: Int = 0,
    val outroSeconds: Int = 0,
    val autoSkipIntro: Boolean = true,
    val autoSkipOutro: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val taskId: String, // "${vodKey}_ep_${episodeIndex}"
    val vodKey: String,
    val sourceId: Long,
    val vodId: String,
    val title: String,
    val episodeName: String,
    val posterUrl: String,
    val localDrawableName: String = "",
    val streamUrl: String,
    val localFilePath: String = "",
    val status: String = "QUEUED", // QUEUED, DOWNLOADING, COMPLETED, FAILED, CANCELLED
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)
