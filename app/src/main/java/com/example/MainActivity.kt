package com.example

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PlayerCarrierType
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.MainNavTab
import com.example.ui.components.ThemeSwitcherBottomSheet
import com.example.ui.player.CinePlayerScreen
import com.example.ui.player.ExternalPlayerHelper
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileHubScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.theme.CineGlassTheme
import com.example.ui.theme.LocalCineColors
import com.example.ui.viewmodel.CineViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        val app = application as CineGlassApp
        setContent {
            val viewModel: CineViewModel = viewModel(
                factory = CineViewModel.Factory(app.repository)
            )
            CineGlassRootApp(viewModel = viewModel)
        }
    }

    /**
     * Requests the highest native display refresh rate (90Hz / 120Hz / LTPO adaptive)
     * matching the current physical resolution for ultra-fluid iOS spring & Liquid Glass motion.
     */
    private fun enableHighRefreshRate() {
        runCatching {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val activeMode = currentDisplay.mode
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.modeId != activeMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

@Composable
private fun CineGlassRootApp(viewModel: CineViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val activePlayerSession by viewModel.activePlayerSession.collectAsStateWithLifecycle()
    val isSpeedTesting by viewModel.isSpeedTesting.collectAsStateWithLifecycle()
    val crossSourceMatches by viewModel.crossSourceMatches.collectAsStateWithLifecycle()
    val isSearchingAlternatives by viewModel.isSearchingAlternatives.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var isDetailOpen by rememberSaveable { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }

    // Interactive left-edge iOS swipe-back state for Layer 2 (DetailScreen)
    var rootWidthPx by remember { mutableFloatStateOf(1080f) }
    val detailDragOffsetX = remember { Animatable(0f) }
    LaunchedEffect(isDetailOpen) {
        if (isDetailOpen) {
            detailDragOffsetX.snapTo(0f)
        }
    }

    // Return to HOME tab before exiting app when pressing system back on secondary tabs
    BackHandler(enabled = !isDetailOpen && activePlayerSession == null && currentTab != MainNavTab.HOME) {
        currentTab = MainNavTab.HOME
    }

    LaunchedEffect(toastMessage) {
        if (!toastMessage.isNullOrBlank()) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    val playerOpen = activePlayerSession != null
    val hasOverlay = isDetailOpen || playerOpen
    val dragDismissFraction = if (isDetailOpen && !playerOpen && rootWidthPx > 0f) {
        (detailDragOffsetX.value / rootWidthPx).coerceIn(0f, 1f)
    } else 0f

    // Synchronized iOS depth stack curves (CRITICAL: DampingRatioNoBouncy + coerceAtLeast(0.dp)
    // guarantees RoundedCornerShape NEVER receives negative corner radius during return animations!)
    val targetBaseDepth = if (hasOverlay) (1f - dragDismissFraction) else 0f
    val baseDepth by animateFloatAsState(
        targetValue = targetBaseDepth,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "base_depth"
    )
    val baseLayerScale = 1f - 0.055f * baseDepth
    val baseLayerShiftX = with(density) { (-20.dp * baseDepth).toPx() }
    val baseLayerCorner = (22.dp * baseDepth).coerceAtLeast(0.dp)

    // Layer 2 (Detail) subtly recedes when Layer 3 (Player) opens on top of it
    val detailDepth by animateFloatAsState(
        targetValue = if (playerOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "detail_depth"
    )
    val detailCorner by animateDpAsState(
        targetValue = if (playerOpen) 22.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 380f),
        label = "detail_corner"
    )

    CineGlassTheme(themeStyle = preferences.themeStyle) {
        val cineColors = LocalCineColors.current
        val edgeThresholdPx = with(density) { 34.dp.toPx() }
        val maxScrimAlpha = if (cineColors.isDark) 0.42f else 0.14f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (cineColors.isDark) Color(0xFF050508) else cineColors.canvas)
                .onSizeChanged { rootWidthPx = it.width.toFloat().coerceAtLeast(1f) }
        ) {
            // LAYER 1: Main 4-Tab Content + Draggable Elastic Liquid Glass Bottom Bar
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = baseLayerScale
                        scaleY = baseLayerScale
                        translationX = baseLayerShiftX
                    }
                    .clip(RoundedCornerShape(baseLayerCorner))
            ) {
                // Cohesive iOS Directional Tab Motion (matched timing, zero disjointed bounce)
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enter = slideInHorizontally(
                            animationSpec = tween(230, easing = FastOutSlowInEasing),
                            initialOffsetX = { full -> if (forward) (full * 0.14f).toInt() else -(full * 0.14f).toInt() }
                        ) + fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = FastOutSlowInEasing))
                        val exit = slideOutHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffsetX = { full -> if (forward) -(full * 0.10f).toInt() else (full * 0.10f).toInt() }
                        ) + fadeOut(tween(150, easing = FastOutSlowInEasing))
                        enter togetherWith exit
                    },
                    label = "cohesive_main_tab_transition",
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        MainNavTab.HOME -> HomeScreen(
                            homeState = homeState,
                            sources = sources,
                            watchHistory = watchHistory,
                            favorites = favorites,
                            currentTheme = preferences.themeStyle,
                            onSelectSource = { viewModel.selectActiveSource(it) },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onUpdateFilter = { viewModel.updateFilterState(it) },
                            onAutoFastestSource = { viewModel.autoSelectFastestSource() },
                            onRefresh = { viewModel.refreshHomeFeed() },
                            onSwitchToOpenBuiltIn = { viewModel.switchToOpenBuiltInSource() },
                            onOpenSearch = { currentTab = MainNavTab.EXPLORE },
                            onOpenThemeSwitcher = { showThemeSheet = true },
                            onOpenDetail = { item ->
                                viewModel.openVodDetail(item.sourceId, item.vodId)
                                isDetailOpen = true
                            },
                            onPlayDirectly = { item -> viewModel.playItemDirectly(item) },
                            onToggleFavorite = { item -> viewModel.toggleFavoriteForVodItem(item) },
                            onResumeHistory = { hist -> viewModel.resumeWatchHistory(hist) },
                            onLoadMore = { viewModel.loadNextPage() }
                        )

                        MainNavTab.EXPLORE -> ExploreScreen(
                            searchState = searchState,
                            searchHistory = searchHistory,
                            enabledSourceCount = sources.count { it.isEnabled },
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onSearch = { viewModel.executeAggregateSearch(it) },
                            onDeleteHistory = { viewModel.deleteSearchKeyword(it) },
                            onClearHistory = { viewModel.clearSearchHistory() },
                            onOpenDetail = { item ->
                                viewModel.openVodDetail(item.sourceId, item.vodId)
                                isDetailOpen = true
                            },
                            onPlayDirectUrl = { title, url -> viewModel.playDirectUrl(title, url) }
                        )

                        MainNavTab.SOURCES -> SourcesScreen(
                            sources = sources,
                            activeSourceId = homeState.activeSource?.id,
                            isSpeedTesting = isSpeedTesting,
                            onSelectDefault = { src ->
                                viewModel.selectActiveSource(src)
                                currentTab = MainNavTab.HOME
                            },
                            onToggleEnabled = { src, enabled -> viewModel.toggleSourceEnabled(src, enabled) },
                            onSaveSource = { entity, onDone -> viewModel.addOrUpdateSource(entity, onDone) },
                            onDeleteSource = { viewModel.deleteSource(it) },
                            onSpeedTestSingle = { viewModel.speedTestSingle(it) },
                            onSpeedTestAll = { viewModel.speedTestAll() },
                            onAutoFastestSource = {
                                viewModel.autoSelectFastestSource()
                                currentTab = MainNavTab.HOME
                            },
                            onRestoreBuiltInSources = { viewModel.restoreBuiltInSources() },
                            onImportJson = { raw, onDone -> viewModel.importSourcesJson(raw, onDone) },
                            onExportJson = { cb -> viewModel.exportSourcesJson(cb) }
                        )

                        MainNavTab.HUB -> ProfileHubScreen(
                            preferences = preferences,
                            watchHistory = watchHistory,
                            favorites = favorites,
                            downloads = downloads,
                            onSelectTheme = { viewModel.setThemeStyle(it) },
                            onSelectCarrier = { viewModel.setPlayerCarrier(it) },
                            onSelectPreferredExternal = { viewModel.setPreferredExternalPackage(it) },
                            onUpdateGlobalSkip = { i, o, ai, ao ->
                                viewModel.setGlobalSkipConfig(i, o, ai, ao)
                            },
                            onUpdatePlaybackDefaults = { defSpd, lpSpd, autoNext, gestures, stats ->
                                viewModel.setPlaybackDefaults(
                                    defaultSpeed = defSpd,
                                    longPressSpeed = lpSpd,
                                    autoPlayNext = autoNext,
                                    gesturesEnabled = gestures,
                                    showDebugStats = stats
                                )
                            },
                            onResumeHistory = { hist -> viewModel.resumeWatchHistory(hist) },
                            onClearHistory = { viewModel.clearWatchHistory() },
                            onOpenFavorite = { fav ->
                                viewModel.openVodDetail(fav.sourceId, fav.vodId)
                                isDetailOpen = true
                            },
                            onRemoveFavorite = { viewModel.removeFavorite(it) },
                            onPlayLocalDownload = { viewModel.playLocalDownload(it) },
                            onRetryDownload = { viewModel.retryDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownload(it) }
                        )
                    }
                }

                // True Press-and-Drag Elastic Liquid Glass Bottom Bar
                LiquidGlassBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Soft synchronized depth dim scrim when overlays push above Layer 1
                val scrimAlpha = (maxScrimAlpha * baseDepth).coerceIn(0f, 0.5f)
                if (scrimAlpha > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = scrimAlpha))
                    )
                }
            }

            // LAYER 2: Cohesive iOS Stacked Detail Sheet with Interactive Left-Edge Swipe Back
            AnimatedVisibility(
                visible = isDetailOpen,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(durationMillis = 290, easing = FastOutSlowInEasing)
                ),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1f - 0.05f * detailDepth
                        scaleX = s
                        scaleY = s
                        translationX = detailDragOffsetX.value.coerceAtLeast(0f)
                    }
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(detailCorner.coerceAtLeast(0.dp)),
                        clip = false
                    )
                    .clip(RoundedCornerShape(detailCorner.coerceAtLeast(0.dp)))
                    .pointerInput(isDetailOpen, playerOpen) {
                        if (!isDetailOpen || playerOpen) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (down.position.x > edgeThresholdPx) return@awaitEachGesture
                            var isEdgeSwiping = false
                            var totalDx = 0f
                            var totalDy = 0f
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                                val delta = change.positionChange()
                                totalDx += delta.x
                                totalDy += delta.y
                                if (!isEdgeSwiping && totalDx > 16f && abs(totalDx) > abs(totalDy) * 1.25f) {
                                    isEdgeSwiping = true
                                }
                                if (isEdgeSwiping) {
                                    change.consume()
                                    val nextX = (detailDragOffsetX.value + delta.x).coerceIn(0f, rootWidthPx)
                                    scope.launch { detailDragOffsetX.snapTo(nextX) }
                                }
                            }
                            if (isEdgeSwiping) {
                                if (detailDragOffsetX.value > rootWidthPx * 0.28f) {
                                    isDetailOpen = false
                                } else {
                                    scope.launch {
                                        detailDragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = 420f
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DetailScreen(
                        detailState = detailState,
                        preferences = preferences,
                        crossSourceMatches = crossSourceMatches,
                        isSearchingAlternatives = isSearchingAlternatives,
                        onBack = { isDetailOpen = false },
                        onPlayEpisode = { detail, lineIdx, epIdx, posMs ->
                            if (preferences.playerCarrier == PlayerCarrierType.EXTERNAL_APP) {
                                val ep = detail.playLines.getOrNull(lineIdx)?.episodes?.getOrNull(epIdx)
                                if (ep != null) {
                                    ExternalPlayerHelper.launchInExternalPlayer(
                                        context = context,
                                        streamOrFilePath = ep.url,
                                        title = "${detail.title} - ${ep.name}",
                                        positionMs = posMs,
                                        packageName = preferences.preferredExternalPackage.ifBlank { null }
                                    )
                                }
                            } else {
                                viewModel.startPlayback(detail, lineIdx, epIdx, posMs)
                            }
                        },
                        onToggleFavorite = { viewModel.toggleDetailFavorite() },
                        onSaveSkipConfig = { viewModel.saveSkipConfig(it) },
                        onDownloadEpisode = { detail, epIdx, epName, url ->
                            viewModel.enqueueDownload(detail, epIdx, epName, url)
                        },
                        onBatchDownload = { detail, lineIdx, indices ->
                            viewModel.enqueueBatchDownloads(detail, lineIdx, indices)
                        },
                        onSearchAlternatives = { title, excludeId ->
                            viewModel.searchAlternativeSources(title, excludeId)
                        },
                        onSelectAlternativeDetail = { match ->
                            viewModel.openVodDetail(match.item.sourceId, match.item.vodId)
                        }
                    )

                    val detailScrimAlpha = (maxScrimAlpha * detailDepth).coerceIn(0f, 0.45f)
                    if (detailScrimAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = detailScrimAlpha))
                        )
                    }
                }
            }

            // LAYER 3: Smooth Cinema Rise-Scale Multi-Carrier Player Overlay
            AnimatedVisibility(
                visible = activePlayerSession != null,
                enter = slideInVertically(
                    initialOffsetY = { (it * 0.14f).toInt() },
                    animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
                ) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(durationMillis = 200)),
                exit = slideOutVertically(
                    targetOffsetY = { (it * 0.14f).toInt() },
                    animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                ) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(durationMillis = 170)),
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(24.dp)
            ) {
                activePlayerSession?.let { session ->
                    CinePlayerScreen(
                        session = session,
                        preferences = preferences,
                        savedSkipConfig = detailState.skipConfig?.takeIf { it.vodKey == session.vodDetail.vodKey },
                        crossSourceMatches = crossSourceMatches,
                        isSearchingAlternatives = isSearchingAlternatives,
                        onBack = { viewModel.closePlayer() },
                        onSaveProgress = { viewModel.saveWatchProgress(it) },
                        onSaveSkipConfig = { viewModel.saveSkipConfig(it) },
                        onDownloadEpisode = { epIdx, epName, url ->
                            viewModel.enqueueDownload(session.vodDetail, epIdx, epName, url)
                        },
                        onCarrierSelected = { viewModel.setPlayerCarrier(it) },
                        onSearchAlternatives = { title, excludeId ->
                            viewModel.searchAlternativeSources(title, excludeId)
                        },
                        onSwitchToAlternativeSource = { match, epIdx, posMs ->
                            viewModel.switchPlayerToAlternativeSource(match, epIdx, posMs)
                        }
                    )
                }
            }
        }

        if (showThemeSheet) {
            ThemeSwitcherBottomSheet(
                currentTheme = preferences.themeStyle,
                onSelectTheme = { viewModel.setThemeStyle(it) },
                onDismiss = { showThemeSheet = false }
            )
        }
    }
}
