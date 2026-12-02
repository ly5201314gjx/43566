package com.example.data.repository

import com.example.data.download.VideoDownloadEngine
import com.example.data.local.AppDatabase
import com.example.data.local.AppThemeStyle
import com.example.data.local.AspectRatioMode
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.PlayerCarrierType
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SkipConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.local.VideoSourceEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.CrossSourceMatch
import com.example.data.model.SourceFeedResult
import com.example.data.model.VodDetail
import com.example.data.model.VodItem
import com.example.data.remote.MacCmsApiClient
import com.example.data.remote.OpenCinemaCatalog
import com.example.data.remote.StreamResolverEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

class CineRepository(
    private val db: AppDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val apiClient: MacCmsApiClient,
    private val downloadEngine: VideoDownloadEngine
) {
    private val sourceDao = db.videoSourceDao()
    private val historyDao = db.watchHistoryDao()
    private val favoriteDao = db.favoriteDao()
    private val skipConfigDao = db.skipConfigDao()
    private val downloadDao = db.downloadTaskDao()
    private val searchHistoryDao = db.searchHistoryDao()

    val sourcesFlow: Flow<List<VideoSourceEntity>> = sourceDao.observeAllSources()
    val watchHistoryFlow: Flow<List<WatchHistoryEntity>> = historyDao.observeHistory()
    val favoritesFlow: Flow<List<FavoriteEntity>> = favoriteDao.observeFavorites()
    val downloadsFlow: Flow<List<DownloadTaskEntity>> = downloadDao.observeAllTasks()
    val searchHistoryFlow: Flow<List<SearchHistoryEntity>> = searchHistoryDao.observeHistory()
    val preferencesFlow: Flow<UserPreferences> = settingsDataStore.preferencesFlow

    suspend fun ensureBuiltInSourcesSeeded() = withContext(Dispatchers.IO) {
        val existing = sourceDao.getAllSources()
        if (existing.isEmpty()) {
            sourceDao.insertAll(defaultBuiltInSources())
        } else {
            // Upgrade-safe sync: add any newly added built-in sources without touching user's custom sources
            val existingUrls = existing.map { it.apiUrl.trim().lowercase() }.toSet()
            val missing = defaultBuiltInSources().filter {
                it.apiUrl.trim().lowercase() !in existingUrls
            }.map { it.copy(isDefault = false) }
            if (missing.isNotEmpty()) {
                sourceDao.insertAll(missing)
            }
        }
    }

    suspend fun restoreMissingBuiltInSources(): Int = withContext(Dispatchers.IO) {
        val existing = sourceDao.getAllSources()
        val existingUrls = existing.map { it.apiUrl.trim().lowercase() }.toSet()
        val hasDefault = existing.any { it.isDefault }
        val missing = defaultBuiltInSources().filter {
            it.apiUrl.trim().lowercase() !in existingUrls
        }.mapIndexed { idx, src ->
            src.copy(isDefault = !hasDefault && idx == 0)
        }
        if (missing.isNotEmpty()) {
            sourceDao.insertAll(missing)
        }
        missing.size
    }

    private fun defaultBuiltInSources(): List<VideoSourceEntity> = listOf(
        VideoSourceEntity(
            name = "开放4K直连影库",
            apiUrl = OpenCinemaCatalog.BUILTIN_URL,
            sourceType = "OPEN_CURATED",
            groupTag = "内置精选",
            isEnabled = true,
            isDefault = true,
            isBuiltIn = true,
            latencyMs = 12L
        ),
        VideoSourceEntity(
            name = "非凡影视 API",
            apiUrl = "https://cj.ffzyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "影视大全",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "量子资源 API",
            apiUrl = "https://cj.lziapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "影视大全",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "暴风资源 API",
            apiUrl = "https://bfzyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "极速蓝光",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "索尼资源 API",
            apiUrl = "https://suoniapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "剧集动漫",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "卧龙资源 API",
            apiUrl = "https://collect.wolongzyw.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "高清综合",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "极速资源 API",
            apiUrl = "https://jszyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "极速蓝光",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "如意资源 API",
            apiUrl = "https://cj.rycjapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "影视大全",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "魔都资源 API",
            apiUrl = "https://www.mdzyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "动漫番剧",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "金鹰资源 API",
            apiUrl = "https://jyzyapi.com/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "高清综合",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "豪华资源 API",
            apiUrl = "https://hhzyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "影视大全",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        ),
        VideoSourceEntity(
            name = "爱坤资源 API",
            apiUrl = "https://ikunzyapi.com/api.php/provide/vod/",
            sourceType = "MACCMS_JSON",
            groupTag = "剧集动漫",
            isEnabled = true,
            isDefault = false,
            isBuiltIn = true
        )
    )

    suspend fun getAllSources(): List<VideoSourceEntity> = sourceDao.getAllSources()

    suspend fun getSourceById(id: Long): VideoSourceEntity? = sourceDao.getSourceById(id)

    suspend fun setDefaultSource(id: Long) {
        sourceDao.clearDefaultFlags()
        sourceDao.setDefaultSource(id)
    }

    suspend fun addOrUpdateSource(source: VideoSourceEntity): Result<Long> = withContext(Dispatchers.IO) {
        val cleanUrl = source.apiUrl.trim()
        val cleanName = source.name.trim()
        if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("请输入影视源名称"))
        if (!MacCmsApiClient.isValidSourceUrl(cleanUrl)) {
            return@withContext Result.failure(IllegalArgumentException("地址必须以 http:// 或 https:// 开头"))
        }
        val id = if (source.id == 0L) {
            sourceDao.insertSource(source.copy(name = cleanName, apiUrl = cleanUrl))
        } else {
            sourceDao.updateSource(source.copy(name = cleanName, apiUrl = cleanUrl))
            source.id
        }
        Result.success(id)
    }

    suspend fun toggleSourceEnabled(source: VideoSourceEntity, enabled: Boolean) {
        sourceDao.updateSource(source.copy(isEnabled = enabled))
    }

    suspend fun deleteSource(id: Long) {
        sourceDao.deleteSourceById(id)
    }

    suspend fun speedTestSource(source: VideoSourceEntity): Long {
        val latency = withTimeoutOrNull(5000L) { apiClient.pingSource(source) } ?: -2L
        sourceDao.updateLatency(source.id, latency)
        return latency
    }

    suspend fun speedTestAllSources() = coroutineScope {
        val sources = sourceDao.getAllSources()
        sources.map { src ->
            async(Dispatchers.IO) {
                val ms = withTimeoutOrNull(5000L) { apiClient.pingSource(src) } ?: -2L
                sourceDao.updateLatency(src.id, ms)
            }
        }.awaitAll()
    }

    /**
     * Pings all enabled sources in parallel (4.5s cap) and selects the fastest reachable online API source
     * (falling back to built-in Open 4K Direct Cinema if offline).
     */
    suspend fun findFastestLiveSource(preferRemote: Boolean = true): VideoSourceEntity? = coroutineScope {
        val enabled = sourceDao.getAllSources().filter { it.isEnabled }
        if (enabled.isEmpty()) return@coroutineScope null
        val measured = enabled.map { src ->
            async(Dispatchers.IO) {
                val ms = withTimeoutOrNull(4500L) { apiClient.pingSource(src) } ?: -2L
                sourceDao.updateLatency(src.id, ms)
                src.copy(latencyMs = ms)
            }
        }.awaitAll()

        val reachableRemote = measured
            .filter { it.latencyMs >= 0 && it.sourceType != "OPEN_CURATED" }
            .minByOrNull { it.latencyMs }
        if (preferRemote && reachableRemote != null) return@coroutineScope reachableRemote

        measured.filter { it.latencyMs >= 0 }.minByOrNull { it.latencyMs }
            ?: measured.firstOrNull { it.sourceType == "OPEN_CURATED" }
            ?: measured.firstOrNull()
    }

    suspend fun importSourcesFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val trimmed = rawJson.trim().removePrefix("\uFEFF")
            val arr = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("sites") ?: obj.optJSONArray("sources") ?: JSONArray().put(obj)
                }
                else -> throw IllegalArgumentException("请粘贴标准 JSON 数组或 TVBox 风格站点配置")
            }
            var imported = 0
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val name = item.optString("name").ifBlank { item.optString("key") }.trim()
                val url = item.optString("apiUrl")
                    .ifBlank { item.optString("api") }
                    .ifBlank { item.optString("url") }
                    .trim()
                val type = item.optString("sourceType").ifBlank {
                    when {
                        url.endsWith(".m3u", true) || url.endsWith(".m3u8", true) -> "M3U_PLAYLIST"
                        url.contains("xml", true) -> "MACCMS_XML"
                        else -> "MACCMS_JSON"
                    }
                }
                val group = item.optString("groupTag").ifBlank { "自定义导入" }
                if (name.isNotBlank() && MacCmsApiClient.isValidSourceUrl(url)) {
                    sourceDao.insertSource(
                        VideoSourceEntity(
                            name = name,
                            apiUrl = url,
                            sourceType = type,
                            groupTag = group,
                            isEnabled = true,
                            isBuiltIn = false
                        )
                    )
                    imported++
                }
            }
            if (imported == 0) {
                Result.failure(IllegalArgumentException("未在 JSON 中找到有效的 http/https 影视源"))
            } else {
                Result.success(imported)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportSourcesToJson(): String = withContext(Dispatchers.IO) {
        val list = sourceDao.getAllSources()
        val arr = JSONArray()
        list.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("name", src.name)
                    put("apiUrl", src.apiUrl)
                    put("sourceType", src.sourceType)
                    put("groupTag", src.groupTag)
                }
            )
        }
        arr.toString(2)
    }

    suspend fun fetchFeed(source: VideoSourceEntity, categoryId: String? = null, page: Int = 1): Result<SourceFeedResult> {
        return try {
            val result = apiClient.fetchFeed(source, categoryId, page)
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchDetail(source: VideoSourceEntity, vodId: String): Result<VodDetail> {
        return try {
            Result.success(apiClient.fetchDetail(source, vodId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Multi-source parallel aggregate search with per-source timeout cap (6.5s) and intelligent
     * relevance + poster + latency ranking algorithm.
     */
    suspend fun aggregateSearch(keyword: String): List<VodItem> = coroutineScope {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return@coroutineScope emptyList()
        searchHistoryDao.insert(SearchHistoryEntity(query = trimmed))
        val enabledSources = sourceDao.getAllSources().filter { it.isEnabled }
        val latencyMap = enabledSources.associate { it.id to it.latencyMs }

        val rawResults = enabledSources.map { src ->
            async(Dispatchers.IO) {
                withTimeoutOrNull(6500L) {
                    runCatching { apiClient.searchSource(src, trimmed, 1) }.getOrDefault(emptyList())
                }.orEmpty()
            }
        }.awaitAll().flatten()

        rankSearchResults(rawResults, trimmed, latencyMap)
    }

    /**
     * Cross-Source Rescue ("全网一键换源"): searches all other enabled sources in parallel for the
     * same movie/series title and ranks candidate sources by title similarity and network latency.
     */
    suspend fun findAlternativeSourcesForTitle(
        title: String,
        excludeSourceId: Long
    ): List<CrossSourceMatch> = coroutineScope {
        val cleanQuery = title.trim()
        if (cleanQuery.isEmpty()) return@coroutineScope emptyList()
        val searchKeyword = StreamResolverEngine.normalizeTitle(cleanQuery).ifBlank { cleanQuery }.take(18)

        val candidates = sourceDao.getAllSources()
            .filter { it.isEnabled && it.id != excludeSourceId }

        candidates.map { src ->
            async(Dispatchers.IO) {
                val start = System.currentTimeMillis()
                val items = withTimeoutOrNull(5500L) {
                    runCatching { apiClient.searchSource(src, searchKeyword, 1) }.getOrDefault(emptyList())
                }.orEmpty()
                val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                items.mapNotNull { item ->
                    val sim = StreamResolverEngine.computeTitleSimilarity(cleanQuery, item.title)
                    if (sim >= 0.42f) {
                        CrossSourceMatch(item = item, similarity = sim, latencyMs = elapsed)
                    } else {
                        null
                    }
                }.maxByOrNull { it.similarity }
            }
        }.awaitAll()
            .filterNotNull()
            .sortedWith(
                compareByDescending<CrossSourceMatch> { it.similarity }
                    .thenBy { it.latencyMs }
            )
    }

    suspend fun deleteSearchKeyword(query: String) = searchHistoryDao.delete(query)
    suspend fun clearSearchHistory() = searchHistoryDao.clearAll()

    // Watch History
    suspend fun saveWatchProgress(entry: WatchHistoryEntity) = historyDao.upsert(entry)
    suspend fun getWatchProgress(vodKey: String): WatchHistoryEntity? = historyDao.getByVodKey(vodKey)
    suspend fun removeWatchHistory(vodKey: String) = historyDao.deleteByVodKey(vodKey)
    suspend fun clearWatchHistory() = historyDao.clearAll()

    // Favorites
    fun observeIsFavorite(vodKey: String): Flow<Boolean> = favoriteDao.observeIsFavorite(vodKey)
    suspend fun toggleFavorite(detail: VodDetail): Boolean {
        val isFav = favoriteDao.isFavorite(detail.vodKey)
        return if (isFav) {
            favoriteDao.deleteByVodKey(detail.vodKey)
            false
        } else {
            favoriteDao.insert(
                FavoriteEntity(
                    vodKey = detail.vodKey,
                    sourceId = detail.sourceId,
                    sourceName = detail.sourceName,
                    vodId = detail.vodId,
                    title = detail.title,
                    posterUrl = detail.posterUrl,
                    localDrawableName = detail.localDrawableName,
                    typeName = detail.typeName,
                    remarks = detail.remarks,
                    year = detail.year,
                    score = detail.score
                )
            )
            true
        }
    }

    suspend fun removeFavorite(vodKey: String) = favoriteDao.deleteByVodKey(vodKey)

    // Skip Intro / Outro per video
    fun observeSkipConfig(vodKey: String): Flow<SkipConfigEntity?> = skipConfigDao.observeConfig(vodKey)
    suspend fun getSkipConfig(vodKey: String): SkipConfigEntity? = skipConfigDao.getConfig(vodKey)
    suspend fun saveSkipConfig(config: SkipConfigEntity) = skipConfigDao.upsert(config)

    // Local Downloads
    suspend fun enqueueDownload(
        detail: VodDetail,
        episodeIndex: Int,
        episodeName: String,
        streamUrl: String
    ) {
        val source = sourceDao.getSourceById(detail.sourceId)
        val taskId = "${detail.vodKey}_ep_${episodeIndex}"
        val entity = DownloadTaskEntity(
            taskId = taskId,
            vodKey = detail.vodKey,
            sourceId = detail.sourceId,
            vodId = detail.vodId,
            title = detail.title,
            episodeName = episodeName,
            posterUrl = detail.posterUrl,
            localDrawableName = detail.localDrawableName,
            streamUrl = streamUrl,
            status = "QUEUED"
        )
        downloadEngine.startDownload(
            task = entity,
            customReferer = source?.customReferer.orEmpty(),
            customUserAgent = source?.customUserAgent.orEmpty()
        )
    }

    suspend fun retryDownload(task: DownloadTaskEntity) {
        val source = sourceDao.getSourceById(task.sourceId)
        downloadEngine.startDownload(
            task = task.copy(status = "QUEUED", progress = 0f, errorMessage = ""),
            customReferer = source?.customReferer.orEmpty(),
            customUserAgent = source?.customUserAgent.orEmpty()
        )
    }

    fun cancelDownload(taskId: String) = downloadEngine.cancelDownload(taskId)
    suspend fun deleteDownload(task: DownloadTaskEntity) = downloadEngine.deleteDownload(task)

    // Preferences
    suspend fun setThemeStyle(style: AppThemeStyle) = settingsDataStore.setThemeStyle(style)
    suspend fun setPlayerCarrier(carrier: PlayerCarrierType) = settingsDataStore.setPlayerCarrier(carrier)
    suspend fun setPreferredExternalPackage(pkg: String) = settingsDataStore.setPreferredExternalPackage(pkg)
    suspend fun setGlobalSkipConfig(intro: Int, outro: Int, autoIntro: Boolean, autoOutro: Boolean) =
        settingsDataStore.setGlobalSkipConfig(intro, outro, autoIntro, autoOutro)

    suspend fun setPlaybackDefaults(
        defaultSpeed: Float? = null,
        longPressSpeed: Float? = null,
        aspectRatio: AspectRatioMode? = null,
        autoPlayNext: Boolean? = null,
        gesturesEnabled: Boolean? = null,
        showDebugStats: Boolean? = null
    ) = settingsDataStore.setPlaybackDefaults(
        defaultSpeed, longPressSpeed, aspectRatio, autoPlayNext, gesturesEnabled, showDebugStats
    )

    companion object {
        fun rankSearchResults(
            items: List<VodItem>,
            keyword: String,
            latencyBySourceId: Map<Long, Long> = emptyMap()
        ): List<VodItem> {
            return items
                .distinctBy { it.vodKey }
                .sortedByDescending { item ->
                    val sim = StreamResolverEngine.computeTitleSimilarity(keyword, item.title)
                    val posterBonus = if (item.posterUrl.isNotBlank() || item.localDrawableName.isNotBlank()) 0.08f else 0f
                    val latency = latencyBySourceId[item.sourceId] ?: 500L
                    val speedBonus = when {
                        latency in 1..250 -> 0.06f
                        latency in 251..800 -> 0.03f
                        else -> 0f
                    }
                    sim + posterBonus + speedBonus
                }
        }
    }
}
