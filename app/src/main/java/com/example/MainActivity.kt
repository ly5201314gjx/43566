package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.viewmodel.CineViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CineGlassApp
        setContent {
            val viewModel: CineViewModel = viewModel(
                factory = CineViewModel.Factory(app.repository)
            )
            CineGlassRootApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun CineGlassRootApp(viewModel: CineViewModel) {
    val context = LocalContext.current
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
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var isDetailOpen by rememberSaveable { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        if (!toastMessage.isNullOrBlank()) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            viewModel.consumeToast()
        }
    }

    // Stacked depth push-overlap scale & dim on base tab layer when Detail/Player overlays
    val hasOverlay = isDetailOpen || activePlayerSession != null
    val baseLayerScale by animateFloatAsState(
        targetValue = if (hasOverlay) 0.935f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "base_layer_depth_scale"
    )
    val baseLayerScrim by animateFloatAsState(
        targetValue = if (hasOverlay) 0.34f else 0f,
        animationSpec = tween(220),
        label = "base_layer_scrim"
    )

    CineGlassTheme(themeStyle = preferences.themeStyle) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // LAYER 1: Main 4-Tab Content + Exclusive Liquid Glass Bottom Bar
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = baseLayerScale
                        scaleY = baseLayerScale
                    }
            ) {
                // Directional Push-Slide + Subtle Scale between the 4 main tabs
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enterSlide = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                            initialOffsetX = { full -> if (forward) full / 4 else -full / 4 }
                        ) + fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(180))
                        val exitSlide = slideOutHorizontally(
                            animationSpec = tween(160),
                            targetOffsetX = { full -> if (forward) -full / 6 else full / 6 }
                        ) + fadeOut(tween(140))
                        enterSlide togetherWith exitSlide
                    },
                    label = "directional_main_tab_transition",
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
                            onResumeHistory = { hist ->
                                viewModel.openVodDetail(hist.sourceId, hist.vodId)
                                isDetailOpen = true
                            },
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
                            onResumeHistory = { hist ->
                                viewModel.openVodDetail(hist.sourceId, hist.vodId)
                                isDetailOpen = true
                            },
                            onClearHistory = { viewModel.clearWatchHistory() },
                            onOpenFavorite = { fav ->
                                viewModel.openVodDetail(fav.sourceId, fav.vodId)
                                isDetailOpen = true
                            },
                            onRemoveFavorite = { viewModel.removeFavorite(it) },
                            onPlayLocalDownload = { viewModel.playLocalDownload(it) },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownload(it) }
                        )
                    }
                }

                // Exclusive Liquid Glass Floating Bottom Bar
                LiquidGlassBottomBar(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Depth dim overlay when Detail/Player pushes over the base tabs
                if (baseLayerScrim > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = baseLayerScrim))
                    )
                }
            }

            // LAYER 2: Stacked iOS Depth Push-Overlap Detail Screen (推出重叠滑入)
            AnimatedVisibility(
                visible = isDetailOpen,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(140)),
                exit = slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(220)
                ) + fadeOut(tween(180)),
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(24.dp)
            ) {
                DetailScreen(
                    detailState = detailState,
                    preferences = preferences,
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
                    }
                )
            }

            // LAYER 3: Cinema Depth Rise-Zoom Multi-Carrier Video Player Overlay
            AnimatedVisibility(
                visible = activePlayerSession != null,
                enter = slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ) + scaleIn(initialScale = 0.93f, animationSpec = tween(220)) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 4 },
                    animationSpec = tween(200)
                ) + scaleOut(targetScale = 0.94f, animationSpec = tween(180)) + fadeOut(tween(160)),
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(30.dp)
            ) {
                activePlayerSession?.let { session ->
                    CinePlayerScreen(
                        session = session,
                        preferences = preferences,
                        savedSkipConfig = detailState.skipConfig?.takeIf { it.vodKey == session.vodDetail.vodKey },
                        onBack = { viewModel.closePlayer() },
                        onSaveProgress = { viewModel.saveWatchProgress(it) },
                        onSaveSkipConfig = { viewModel.saveSkipConfig(it) },
                        onDownloadEpisode = { epIdx, epName, url ->
                            viewModel.enqueueDownload(session.vodDetail, epIdx, epName, url)
                        },
                        onCarrierSelected = { viewModel.setPlayerCarrier(it) }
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
