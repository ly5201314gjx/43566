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
import com.example.data.model.CategoryItem
import com.example.data.model.PlayEpisode
import com.example.data.model.PlayLine
import com.example.data.model.VodDetail
import com.example.data.model.VodItem
import com.example.data.remote.OpenCinemaCatalog
import com.example.data.repository.CineRepository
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
    val currentPage: Int = 1,
    val pageCount: Int = 1,
    val errorMessage: String? = null
)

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

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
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

    fun selectActiveSource(source: VideoSourceEntity) {
        viewModelScope.launch {
            repository.setDefaultSource(source.id)
            loadSourceFeed(source.copy(isDefault = true), "all", 1)
        }
    }

    fun selectCategory(categoryId: String) {
        val src = _homeState.value.activeSource ?: return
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
        viewModelScope.launch {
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
                        val merged = if (append) (prev.items + feed.items).distinctBy { it.vodKey } else feed.items
                        prev.copy(
                            isLoading = false,
                            categories = if (feed.categories.isNotEmpty()) feed.categories else prev.categories,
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
                            errorMessage = "当前源「${source.name}」连接受限 (${err.message ?: "网络超时"})，可点击切换「开放4K直连影库」或测速更换可用片源"
                        )
                    }
                }
            )
        }
    }

    fun switchToOpenBuiltInSource() {
        viewModelScope.launch {
            val openSrc = repository.getAllSources().firstOrNull {
                it.sourceType == "OPEN_CURATED" || it.apiUrl == OpenCinemaCatalog.BUILTIN_URL
            }
            if (openSrc != null) {
                selectActiveSource(openSrc)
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
        viewModelScope.launch {
            _searchState.update { it.copy(query = clean, isSearching = true, hasSearched = true) }
            val results = repository.aggregateSearch(clean)
            _searchState.update { it.copy(isSearching = false, results = results) }
        }
    }

    fun deleteSearchKeyword(query: String) {
        viewModelScope.launch { repository.deleteSearchKeyword(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    // Detail Loading
    fun openVodDetail(sourceId: Long, vodId: String) {
        viewModelScope.launch {
            _detailState.value = DetailUiState(isLoading = true)
            val source = repository.getSourceById(sourceId)
                ?: repository.getAllSources().firstOrNull()
            if (source == null) {
                _detailState.value = DetailUiState(errorMessage = "未找到对应影视源")
                return@launch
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
        viewModelScope.launch {
            val nowFav = repository.toggleFavorite(detail)
            _detailState.update { it.copy(isFavorite = nowFav) }
            _toastMessage.value = if (nowFav) "已加入本地收藏夹" else "已移出收藏夹"
        }
    }

    fun toggleFavoriteForVodItem(item: VodItem) {
        viewModelScope.launch {
            val source = repository.getSourceById(item.sourceId) ?: return@launch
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
        viewModelScope.launch {
            repository.saveSkipConfig(config)
            _detailState.update { it.copy(skipConfig = config) }
            _toastMessage.value = "已保存本片片头(${config.introSeconds}s)/片尾(${config.outroSeconds}s)跳过配置"
        }
    }

    // Launch Player
    fun startPlayback(
        detail: VodDetail,
        lineIndex: Int = 0,
        episodeIndex: Int = 0,
        startPositionMs: Long = 0L,
        localFileOverride: String? = null
    ) {
        _activePlayerSession.value = ActivePlayerSession(
            vodDetail = detail,
            lineIndex = lineIndex,
            episodeIndex = episodeIndex,
            startPositionMs = startPositionMs,
            localFileOverride = localFileOverride
        )
    }

    fun playItemDirectly(item: VodItem) {
        viewModelScope.launch {
            val source = repository.getSourceById(item.sourceId) ?: return@launch
            val history = repository.getWatchProgress(item.vodKey)
            repository.fetchDetail(source, item.vodId).fold(
                onSuccess = { detail ->
                    if (detail.playLines.isNotEmpty()) {
                        startPlayback(
                            detail = detail,
                            lineIndex = (history?.lineIndex ?: 0).coerceIn(0, detail.playLines.lastIndex),
                            episodeIndex = history?.episodeIndex ?: 0,
                            startPositionMs = history?.positionMs ?: 0L
                        )
                    } else {
                        _toastMessage.value = "该影片暂无可用播放线路"
                    }
                },
                onFailure = {
                    _toastMessage.value = "无法获取播放地址：${it.message ?: "请检查网络"}"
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
        viewModelScope.launch { repository.saveWatchProgress(entry) }
    }

    fun removeWatchHistory(vodKey: String) {
        viewModelScope.launch { repository.removeWatchHistory(vodKey) }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            _toastMessage.value = "已清空本地观看历史"
        }
    }

    fun removeFavorite(vodKey: String) {
        viewModelScope.launch { repository.removeFavorite(vodKey) }
    }

    // Downloads
    fun enqueueDownload(detail: VodDetail, episodeIndex: Int, episodeName: String, streamUrl: String) {
        repository.enqueueDownload(detail, episodeIndex, episodeName, streamUrl)
        _toastMessage.value = "已开始离线缓存「${detail.title} · $episodeName」"
    }

    fun cancelDownload(taskId: String) {
        repository.cancelDownload(taskId)
    }

    fun deleteDownload(task: DownloadTaskEntity) {
        viewModelScope.launch {
            repository.deleteDownload(task)
            _toastMessage.value = "已删除本地缓存"
        }
    }

    // Source CRUD & Speed Test
    fun addOrUpdateSource(source: VideoSourceEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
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
        viewModelScope.launch { repository.toggleSourceEnabled(source, enabled) }
    }

    fun deleteSource(source: VideoSourceEntity) {
        viewModelScope.launch {
            repository.deleteSource(source.id)
            _toastMessage.value = "已移除片源「${source.name}」"
        }
    }

    fun speedTestSingle(source: VideoSourceEntity) {
        viewModelScope.launch {
            val ms = repository.speedTestSource(source)
            _toastMessage.value = if (ms >= 0) "${source.name} 延迟 ${ms}ms" else "${source.name} 连接超时"
        }
    }

    fun speedTestAll() {
        viewModelScope.launch {
            _isSpeedTesting.value = true
            repository.speedTestAllSources()
            _isSpeedTesting.value = false
            _toastMessage.value = "全部片源测速完成"
        }
    }

    fun importSourcesJson(raw: String, onDone: () -> Unit) {
        viewModelScope.launch {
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
        viewModelScope.launch {
            onResult(repository.exportSourcesToJson())
        }
    }

    // Preferences
    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch { repository.setThemeStyle(style) }
    }

    fun setPlayerCarrier(carrier: PlayerCarrierType) {
        viewModelScope.launch { repository.setPlayerCarrier(carrier) }
    }

    fun setPreferredExternalPackage(pkg: String) {
        viewModelScope.launch { repository.setPreferredExternalPackage(pkg) }
    }

    fun setGlobalSkipConfig(intro: Int, outro: Int, autoIntro: Boolean, autoOutro: Boolean) {
        viewModelScope.launch {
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
        viewModelScope.launch {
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
