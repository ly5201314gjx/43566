package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppThemeStyle
import com.example.data.local.AspectRatioMode
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.PlayerCarrierType
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SkipConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.local.VideoSourceEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.ActivePlayerSession
import com.example.data.model.CatalogFilterState
import com.example.data.model.CatalogSortOrder
import com.example.data.model.CategoryItem
import com.example.data.model.CrossSourceMatch
import com.example.data.model.PlayEpisode
import com.example.data.model.PlayLine
import com.example.data.model.VodDetail
import com.example.data.model.VodItem
import com.example.data.remote.OpenCinemaCatalog
import com.example.data.repository.CineRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val activeSource: VideoSourceEntity? = null,
    val categories: List<CategoryItem> = emptyList(),
    val selectedCategoryId: String = "all",
    val items: List<VodItem> = emptyList(),
    val filterState: CatalogFilterState = CatalogFilterState(),
    val currentPage: Int = 1,
    val pageCount: Int = 1,
    val errorMessage: String? = null
) {
    val availableYears: List<String>
        get() = listOf("全部") + items.mapNotNull { it.year.trim().takeIf { y -> y.length == 4 } }
            .distinct()
            .sortedDescending()
            .take(8)

    val availableAreas: List<String>
        get() = listOf("全部") + items.mapNotNull { it.area.trim().takeIf { a -> a.isNotBlank() && a.length <= 8 } }
            .distinct()
            .take(8)

    val displayItems: List<VodItem>
        get() {
            val filtered = items.filter { item ->
                val yearOk = filterState.year == "全部" || item.year.contains(filterState.year)
                val areaOk = filterState.area == "全部" || item.area.contains(filterState.area)
                yearOk && areaOk
            }
            return when (filterState.sortBy) {
                CatalogSortOrder.DEFAULT -> filtered
                CatalogSortOrder.SCORE_DESC -> filtered.sortedByDescending { it.score.toFloatOrNull() ?: 0f }
                CatalogSortOrder.YEAR_DESC -> filtered.sortedByDescending { it.year.toIntOrNull() ?: 0 }
            }
        }
}

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<VodItem> = emptyList(),
    val hasSearched: Boolean = false
)

data class DetailUiState(
    val isLoading: Boolean = false,
    val detail: VodDetail? = null,
    val isFavorite: Boolean = false,
    val skipConfig: SkipConfigEntity? = null,
    val watchHistory: WatchHistoryEntity? = null,
    val errorMessage: String? = null
)

class CineViewModel(
    private val repository: CineRepository
) : ViewModel() {

    private val crashGuard = CoroutineExceptionHandler { _, throwable ->
        _toastMessage.value = "操作已保护性拦截：${throwable.message ?: "请重试"}"
    }

    private fun safeLaunch(block: suspend CoroutineScope.() -> Unit): Job {
        return viewModelScope.launch(crashGuard, block = block)
    }

    val sources: StateFlow<List<VideoSourceEntity>> = repository.sourcesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repository.watchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadTaskEntity>> = repository.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _activePlayerSession = MutableStateFlow<ActivePlayerSession?>(null)
    val activePlayerSession: StateFlow<ActivePlayerSession?> = _activePlayerSession.asStateFlow()

    private val _isSpeedTesting = MutableStateFlow(false)
    val isSpeedTesting: StateFlow<Boolean> = _isSpeedTesting.asStateFlow()

    private val _crossSourceMatches = MutableStateFlow<List<CrossSourceMatch>>(emptyList())
    val crossSourceMatches: StateFlow<List<CrossSourceMatch>> = _crossSourceMatches.asStateFlow()

    private val _isSearchingAlternatives = MutableStateFlow(false)
    val isSearchingAlternatives: StateFlow<Boolean> = _isSearchingAlternatives.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var feedLoadJob: Job? = null
    private var altSearchJob: Job? = null

    init {
        safeLaunch {
            repository.ensureBuiltInSourcesSeeded()
            val all = repository.getAllSources()
            val defaultSrc = all.firstOrNull { it.isDefault } ?: all.firstOrNull()
            if (defaultSrc != null) {
                loadSourceFeed(defaultSrc, "all", 1)
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun updateFilterState(filter: CatalogFilterState) {
        _homeState.update { it.copy(filterState = filter) }
    }

    fun resetFilterState() {
        _homeState.update { it.copy(filterState = CatalogFilterState()) }
    }

    fun selectActiveSource(source: VideoSourceEntity) {
        safeLaunch {
            repository.setDefaultSource(source.id)
            _homeState.update { it.copy(filterState = CatalogFilterState()) }
            loadSourceFeed(source.copy(isDefault = true), "all", 1)
        }
    }

    fun selectCategory(categoryId: String) {
        val src = _homeState.value.activeSource ?: return
        _homeState.update { it.copy(filterState = CatalogFilterState()) }
        loadSourceFeed(src, categoryId, 1)
    }

    fun refreshHomeFeed() {
        val src = _homeState.value.activeSource ?: return
        loadSourceFeed(src, _homeState.value.selectedCategoryId, 1)
    }

    fun loadNextPage() {
        val state = _homeState.value
        val src = state.activeSource ?: return
        if (state.isLoading || state.currentPage >= state.pageCount) return
        loadSourceFeed(src, state.selectedCategoryId, state.currentPage + 1, append = true)
    }

    private fun loadSourceFeed(
        source: VideoSourceEntity,
        categoryId: String,
        page: Int,
        append: Boolean = false
    ) {
        feedLoadJob?.cancel()
        feedLoadJob = safeLaunch {
            _homeState.update {
                it.copy(
                    isLoading = true,
                    activeSource = source,
                    selectedCategoryId = categoryId,
                    errorMessage = null
                )
            }
            val result = repository.fetchFeed(source, categoryId, page)
            result.fold(
                onSuccess = { feed ->
                    _homeState.update { prev ->
                        val merged = if (append) {
                            (prev.items + feed.items).distinctBy { it.vodKey }
                        } else {
                            feed.items.distinctBy { it.vodKey }
                        }
                        val mergedCats = if (feed.categories.isNotEmpty()) {
                            feed.categories.distinctBy { it.id }
                        } else {
                            prev.categories
                        }
                        prev.copy(
                            isLoading = false,
                            categories = mergedCats,
                            items = merged,
                            currentPage = feed.page,
                            pageCount = feed.pageCount,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    _homeState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "当前源「${source.name}」连接受限 (${err.message ?: "网络超时"})，可点击「优选最快源」或切换「开放4K直连影库」"
                        )
                    }
                }
            )
        }
    }

    fun switchToOpenBuiltInSource() {
        safeLaunch {
            val openSrc = repository.getAllSources().firstOrNull {
                it.sourceType == "OPEN_CURATED" || it.apiUrl == OpenCinemaCatalog.BUILTIN_URL
            }
            if (openSrc != null) {
                selectActiveSource(openSrc)
            }
        }
    }

    fun autoSelectFastestSource() {
        safeLaunch {
            _isSpeedTesting.value = true
            _toastMessage.value = "正在并发测速全站片源，自动优选最快节点..."
            val best = repository.findFastestLiveSource(preferRemote = true)
            _isSpeedTesting.value = false
            if (best != null) {
                selectActiveSource(best)
                _toastMessage.value = "已自动切至最快源「${best.name}」(${best.latencyMs}ms)"
            } else {
                _toastMessage.value = "暂无可用远程源，已为您保留内置影库"
                switchToOpenBuiltInSource()
            }
        }
    }

    fun restoreBuiltInSources() {
        safeLaunch {
            val added = repository.restoreMissingBuiltInSources()
            _toastMessage.value = if (added > 0) {
                "已补全 $added 个内置精选片源"
            } else {
                "内置片源库已是最新完整状态"
            }
        }
    }

    // Aggregate Multi-Source Search
    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
    }

    fun executeAggregateSearch(keyword: String = _searchState.value.query) {
        val clean = keyword.trim()
        if (clean.isEmpty()) return
        safeLaunch {
            _searchState.update { it.copy(query = clean, isSearching = true, hasSearched = true) }
            val results = repository.aggregateSearch(clean).distinctBy { it.vodKey }
            _searchState.update { it.copy(isSearching = false, results = results) }
        }
    }

    fun deleteSearchKeyword(query: String) {
        safeLaunch { repository.deleteSearchKeyword(query) }
    }

    fun clearSearchHistory() {
        safeLaunch { repository.clearSearchHistory() }
    }

    // Cross-Source Rescue ("全网同片换源")
    fun searchAlternativeSources(title: String, excludeSourceId: Long) {
        altSearchJob?.cancel()
        altSearchJob = safeLaunch {
            _isSearchingAlternatives.value = true
            _crossSourceMatches.value = emptyList()
            val matches = repository.findAlternativeSourcesForTitle(title, excludeSourceId)
            _crossSourceMatches.value = matches
            _isSearchingAlternatives.value = false
        }
    }

    fun clearCrossSourceMatches() {
        altSearchJob?.cancel()
        _crossSourceMatches.value = emptyList()
        _isSearchingAlternatives.value = false
    }

    fun switchPlayerToAlternativeSource(
        match: CrossSourceMatch,
        preserveEpisodeIndex: Int,
        preservePositionMs: Long
    ) {
        safeLaunch {
            _toastMessage.value = "正在切换至「${match.item.sourceName}」..."
            val source = repository.getSourceById(match.item.sourceId) ?: return@safeLaunch
            repository.fetchDetail(source, match.item.vodId).fold(
                onSuccess = { detail ->
                    val playableLines = detail.playLines.filter { it.episodes.isNotEmpty() }
                    if (playableLines.isEmpty()) {
                        _toastMessage.value = "「${match.item.sourceName}」暂无可播线路，请换另一个源"
                        return@fold
                    }
                    val targetLine = playableLines.first()
                    val clampedEp = preserveEpisodeIndex.coerceIn(0, targetLine.episodes.lastIndex)
                    startPlayback(
                        detail = detail.copy(playLines = playableLines),
                        lineIndex = 0,
                        episodeIndex = clampedEp,
                        startPositionMs = preservePositionMs
                    )
                    _toastMessage.value = "已成功切换至「${source.name}」继续播放"
                },
                onFailure = {
                    _toastMessage.value = "换源失败：${it.message ?: "请尝试其他片源"}"
                }
            )
        }
    }

    // Detail Loading
    fun openVodDetail(sourceId: Long, vodId: String) {
        safeLaunch {
            _detailState.value = DetailUiState(isLoading = true)
            clearCrossSourceMatches()
            val source = repository.getSourceById(sourceId)
                ?: repository.getAllSources().firstOrNull()
            if (source == null) {
                _detailState.value = DetailUiState(errorMessage = "未找到对应影视源")
                return@safeLaunch
            }
            val vodKey = "$sourceId:$vodId"
            val result = repository.fetchDetail(source, vodId)
            val skipCfg = repository.getSkipConfig(vodKey)
            val history = repository.getWatchProgress(vodKey)
            val isFav = favorites.value.any { it.vodKey == vodKey }

            result.fold(
                onSuccess = { detail ->
                    _detailState.value = DetailUiState(
                        isLoading = false,
                        detail = detail,
                        isFavorite = isFav,
                        skipConfig = skipCfg,
                        watchHistory = history
                    )
                },
                onFailure = { err ->
                    _detailState.value = DetailUiState(
                        isLoading = false,
                        errorMessage = err.message ?: "加载影片详情失败"
                    )
                }
            )
        }
    }

    fun toggleDetailFavorite() {
        val detail = _detailState.value.detail ?: return
        safeLaunch {
            val nowFav = repository.toggleFavorite(detail)
            _detailState.update { it.copy(isFavorite = nowFav) }
            _toastMessage.value = if (nowFav) "已加入本地收藏夹" else "已移出收藏夹"
        }
    }

    fun toggleFavoriteForVodItem(item: VodItem) {
        safeLaunch {
            val source = repository.getSourceById(item.sourceId) ?: return@safeLaunch
            val detail = repository.fetchDetail(source, item.vodId).getOrElse {
                VodDetail(
                    vodId = item.vodId,
                    sourceId = item.sourceId,
                    sourceName = item.sourceName,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    localDrawableName = item.localDrawableName,
                    typeName = item.typeName,
                    remarks = item.remarks,
                    year = item.year,
                    score = item.score,
                    content = item.blurb
                )
            }
            val nowFav = repository.toggleFavorite(detail)
            _toastMessage.value = if (nowFav) "已收藏「${item.title}」" else "已取消收藏「${item.title}」"
        }
    }

    fun saveSkipConfig(config: SkipConfigEntity) {
        safeLaunch {
            repository.saveSkipConfig(config)
            _detailState.update { it.copy(skipConfig = config) }
            _toastMessage.value = "已保存本片片头(${config.introSeconds}s)/片尾(${config.outroSeconds}s)跳过配置"
        }
    }

    // Launch Player (Hardened with strict bounds clamping & source header lookup)
    fun startPlayback(
        detail: VodDetail,
        lineIndex: Int = 0,
        episodeIndex: Int = 0,
        startPositionMs: Long = 0L,
        localFileOverride: String? = null
    ) {
        val nonEmptyLines = detail.playLines.filter { it.episodes.isNotEmpty() }
        if (localFileOverride.isNullOrBlank() && nonEmptyLines.isEmpty()) {
            _toastMessage.value = "当前影片暂无可播地址，可点击「全网换源」寻找其他片源"
            return
        }
        val safeDetail = if (nonEmptyLines.isNotEmpty()) detail.copy(playLines = nonEmptyLines) else detail
        val safeLineIdx = if (safeDetail.playLines.isNotEmpty()) {
            lineIndex.coerceIn(0, safeDetail.playLines.lastIndex)
        } else 0
        val epList = safeDetail.playLines.getOrNull(safeLineIdx)?.episodes.orEmpty()
        val safeEpIdx = if (epList.isNotEmpty()) {
            episodeIndex.coerceIn(0, epList.lastIndex)
        } else 0

        val matchedSource = sources.value.firstOrNull { it.id == detail.sourceId }
        _activePlayerSession.value = ActivePlayerSession(
            vodDetail = safeDetail,
            lineIndex = safeLineIdx,
            episodeIndex = safeEpIdx,
            startPositionMs = startPositionMs.coerceAtLeast(0L),
            localFileOverride = localFileOverride,
            customUserAgent = matchedSource?.customUserAgent.orEmpty(),
            customReferer = matchedSource?.customReferer.orEmpty()
        )
    }

    fun playItemDirectly(item: VodItem) {
        safeLaunch {
            val source = repository.getSourceById(item.sourceId)
            if (source == null) {
                _toastMessage.value = "对应影视源已移除，请先换源"
                return@safeLaunch
            }
            val history = repository.getWatchProgress(item.vodKey)
            repository.fetchDetail(source, item.vodId).fold(
                onSuccess = { detail ->
                    val playableLines = detail.playLines.filter { it.episodes.isNotEmpty() }
                    if (playableLines.isNotEmpty()) {
                        val safeLine = (history?.lineIndex ?: 0).coerceIn(0, playableLines.lastIndex)
                        val eps = playableLines[safeLine].episodes
                        val safeEp = (history?.episodeIndex ?: 0).coerceIn(0, eps.lastIndex)
                        startPlayback(
                            detail = detail.copy(playLines = playableLines),
                            lineIndex = safeLine,
                            episodeIndex = safeEp,
                            startPositionMs = history?.positionMs ?: 0L
                        )
                    } else {
                        _toastMessage.value = "该影片暂无可用播放线路，建议进入详情页一键换源"
                    }
                },
                onFailure = {
                    _toastMessage.value = "无法获取播放地址：${it.message ?: "请检查网络"}"
                }
            )
        }
    }

    fun resumeWatchHistory(entry: WatchHistoryEntity) {
        safeLaunch {
            val source = repository.getSourceById(entry.sourceId)
            if (source == null) {
                _toastMessage.value = "原片源已被删除，可搜索片名换源继续观看"
                return@safeLaunch
            }
            repository.fetchDetail(source, entry.vodId).fold(
                onSuccess = { detail ->
                    val playableLines = detail.playLines.filter { it.episodes.isNotEmpty() }
                    if (playableLines.isNotEmpty()) {
                        val safeLine = entry.lineIndex.coerceIn(0, playableLines.lastIndex)
                        val safeEp = entry.episodeIndex.coerceIn(0, playableLines[safeLine].episodes.lastIndex)
                        startPlayback(
                            detail = detail.copy(playLines = playableLines),
                            lineIndex = safeLine,
                            episodeIndex = safeEp,
                            startPositionMs = entry.positionMs
                        )
                    } else {
                        _toastMessage.value = "该影片线路暂不可用"
                    }
                },
                onFailure = {
                    _toastMessage.value = "续播加载失败：${it.message ?: "请检查网络"}"
                }
            )
        }
    }

    fun playDirectUrl(title: String, rawUrl: String) {
        val clean = rawUrl.trim()
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            _toastMessage.value = "请输入以 http:// 或 https:// 开头的直链地址"
            return
        }
        val synthetic = VodDetail(
            vodId = "direct_${clean.hashCode()}",
            sourceId = -1L,
            sourceName = "直链极速播",
            title = title.ifBlank { "自定义视频直链" },
            remarks = "直链解析",
            playLines = listOf(
                PlayLine(
                    name = "自定义直连",
                    episodes = listOf(PlayEpisode("正片直链", clean))
                )
            )
        )
        startPlayback(synthetic, 0, 0, 0L)
    }

    fun playLocalDownload(task: DownloadTaskEntity) {
        val synthetic = VodDetail(
            vodId = task.vodId,
            sourceId = task.sourceId,
            sourceName = "本地离线缓存",
            title = task.title,
            posterUrl = task.posterUrl,
            localDrawableName = task.localDrawableName,
            remarks = "离线已缓存",
            playLines = listOf(
                PlayLine(
                    name = "本地存储",
                    episodes = listOf(PlayEpisode(task.episodeName, task.streamUrl))
                )
            )
        )
        startPlayback(synthetic, 0, 0, 0L, localFileOverride = task.localFilePath)
    }

    fun closePlayer() {
        _activePlayerSession.value = null
    }

    fun saveWatchProgress(entry: WatchHistoryEntity) {
        safeLaunch { repository.saveWatchProgress(entry) }
    }

    fun removeWatchHistory(vodKey: String) {
        safeLaunch { repository.removeWatchHistory(vodKey) }
    }

    fun clearWatchHistory() {
        safeLaunch {
            repository.clearWatchHistory()
            _toastMessage.value = "已清空本地观看历史"
        }
    }

    fun removeFavorite(vodKey: String) {
        safeLaunch { repository.removeFavorite(vodKey) }
    }

    // Downloads (single, batch, retry)
    fun enqueueDownload(detail: VodDetail, episodeIndex: Int, episodeName: String, streamUrl: String) {
        safeLaunch {
            repository.enqueueDownload(detail, episodeIndex, episodeName, streamUrl)
            _toastMessage.value = "已开始离线缓存「${detail.title} · $episodeName」"
        }
    }

    fun enqueueBatchDownloads(detail: VodDetail, lineIndex: Int, episodeIndices: List<Int>) {
        val episodes = detail.playLines.getOrNull(lineIndex)?.episodes.orEmpty()
        val validIndices = episodeIndices.filter { it in episodes.indices }.distinct()
        if (validIndices.isEmpty()) return
        safeLaunch {
            validIndices.forEach { idx ->
                val ep = episodes[idx]
                repository.enqueueDownload(detail, idx, ep.name, ep.url)
            }
            _toastMessage.value = "已批量加入 ${validIndices.size} 集至离线缓存队列"
        }
    }

    fun retryDownload(task: DownloadTaskEntity) {
        safeLaunch {
            repository.retryDownload(task)
            _toastMessage.value = "正在重新缓存「${task.title} · ${task.episodeName}」"
        }
    }

    fun cancelDownload(taskId: String) {
        repository.cancelDownload(taskId)
    }

    fun deleteDownload(task: DownloadTaskEntity) {
        safeLaunch {
            repository.deleteDownload(task)
            _toastMessage.value = "已删除本地缓存"
        }
    }

    // Source CRUD & Speed Test
    fun addOrUpdateSource(source: VideoSourceEntity, onSuccess: () -> Unit) {
        safeLaunch {
            repository.addOrUpdateSource(source).fold(
                onSuccess = {
                    _toastMessage.value = "影视源「${source.name}」已保存至本地"
                    onSuccess()
                },
                onFailure = {
                    _toastMessage.value = it.message ?: "保存失败"
                }
            )
        }
    }

    fun toggleSourceEnabled(source: VideoSourceEntity, enabled: Boolean) {
        safeLaunch { repository.toggleSourceEnabled(source, enabled) }
    }

    fun deleteSource(source: VideoSourceEntity) {
        safeLaunch {
            repository.deleteSource(source.id)
            _toastMessage.value = "已移除片源「${source.name}」"
        }
    }

    fun speedTestSingle(source: VideoSourceEntity) {
        safeLaunch {
            val ms = repository.speedTestSource(source)
            _toastMessage.value = if (ms >= 0) "${source.name} 延迟 ${ms}ms" else "${source.name} 连接超时"
        }
    }

    fun speedTestAll() {
        safeLaunch {
            _isSpeedTesting.value = true
            repository.speedTestAllSources()
            _isSpeedTesting.value = false
            _toastMessage.value = "全部片源测速完成"
        }
    }

    fun importSourcesJson(raw: String, onDone: () -> Unit) {
        safeLaunch {
            repository.importSourcesFromJson(raw).fold(
                onSuccess = { count ->
                    _toastMessage.value = "成功导入 $count 个影视源至本地"
                    onDone()
                },
                onFailure = {
                    _toastMessage.value = it.message ?: "JSON 格式解析失败"
                }
            )
        }
    }

    fun exportSourcesJson(onResult: (String) -> Unit) {
        safeLaunch {
            onResult(repository.exportSourcesToJson())
        }
    }

    // Preferences
    fun setThemeStyle(style: AppThemeStyle) {
        safeLaunch { repository.setThemeStyle(style) }
    }

    fun setPlayerCarrier(carrier: PlayerCarrierType) {
        safeLaunch { repository.setPlayerCarrier(carrier) }
    }

    fun setPreferredExternalPackage(pkg: String) {
        safeLaunch { repository.setPreferredExternalPackage(pkg) }
    }

    fun setGlobalSkipConfig(intro: Int, outro: Int, autoIntro: Boolean, autoOutro: Boolean) {
        safeLaunch {
            repository.setGlobalSkipConfig(intro, outro, autoIntro, autoOutro)
            _toastMessage.value = "全局片头片尾配置已更新"
        }
    }

    fun setPlaybackDefaults(
        defaultSpeed: Float? = null,
        longPressSpeed: Float? = null,
        aspectRatio: AspectRatioMode? = null,
        autoPlayNext: Boolean? = null,
        gesturesEnabled: Boolean? = null,
        showDebugStats: Boolean? = null
    ) {
        safeLaunch {
            repository.setPlaybackDefaults(
                defaultSpeed, longPressSpeed, aspectRatio, autoPlayNext, gesturesEnabled, showDebugStats
            )
        }
    }

    class Factory(private val repository: CineRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CineViewModel(repository) as T
        }
    }
}
