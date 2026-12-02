package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SkipConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.model.CrossSourceMatch
import com.example.data.model.VodDetail
import com.example.ui.components.CinemaPosterArtwork
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassOrb
import com.example.ui.components.ThemeAtmosphereCanvas
import com.example.ui.components.jellyPressPhysics
import com.example.ui.components.tactilePressScale
import com.example.ui.player.CrossSourceRescueSheet
import com.example.ui.player.ExternalPlayerHelper
import com.example.ui.player.SkipIntroOutroSheet
import com.example.ui.player.formatDurationMs
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape
import com.example.ui.viewmodel.DetailUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    detailState: DetailUiState,
    preferences: UserPreferences,
    crossSourceMatches: List<CrossSourceMatch>,
    isSearchingAlternatives: Boolean,
    onBack: () -> Unit,
    onPlayEpisode: (VodDetail, Int, Int, Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveSkipConfig: (SkipConfigEntity) -> Unit,
    onDownloadEpisode: (VodDetail, Int, String, String) -> Unit,
    onBatchDownload: (VodDetail, Int, List<Int>) -> Unit,
    onSearchAlternatives: (title: String, excludeSourceId: Long) -> Unit,
    onSelectAlternativeDetail: (CrossSourceMatch) -> Unit
) {
    val cineColors = LocalCineColors.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var selectedLineIndex by remember(detailState.detail?.vodKey) {
        mutableIntStateOf(detailState.watchHistory?.lineIndex ?: 0)
    }
    var reverseOrder by remember { mutableStateOf(false) }
    var synopsisExpanded by remember { mutableStateOf(false) }
    var showSkipSheet by remember { mutableStateOf(false) }
    var showBatchDownloadSheet by remember { mutableStateOf(false) }
    var showCrossSourceSheet by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        when {
            detailState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassOrb(
                        onClick = onBack,
                        size = 40.dp,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .align(Alignment.TopStart)
                            .testTag("detail_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = cineColors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    CircularProgressIndicator(
                        color = cineColors.accentPrimary,
                        strokeWidth = 2.8.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            detailState.errorMessage != null || detailState.detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(detailState.errorMessage ?: "无法加载影片详情", color = cineColors.textPrimary)
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onBack,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary)
                    ) { Text("返回") }
                }
            }
            else -> {
                val detail = detailState.detail
                val safeLineIdx = selectedLineIndex.coerceIn(0, (detail.playLines.size - 1).coerceAtLeast(0))
                val activeLine = detail.playLines.getOrNull(safeLineIdx)
                val activeEpisodes = activeLine?.episodes.orEmpty()
                val historyEpIdx = detailState.watchHistory?.episodeIndex ?: 0
                val resumePos = detailState.watchHistory?.positionMs ?: 0L
                val effectiveIntro = detailState.skipConfig?.introSeconds ?: preferences.globalSkipIntroSec
                val effectiveOutro = detailState.skipConfig?.outroSeconds ?: preferences.globalSkipOutroSec
                val posterShape = cineColors.cardShape(cineColors.posterCornerRadius)
                val cardElevation = if (cineColors.isDark) 0.dp else 3.dp

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 48.dp)
                ) {
                    // GPU-Phase Parallax Header (zero composition thrashing on scroll!)
                    item(key = "parallax_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(328.dp)
                        ) {
                            CinemaPosterArtwork(
                                posterUrl = detail.posterUrl,
                                localDrawableName = detail.localDrawableName,
                                contentDescription = detail.title,
                                fallbackSeed = detail.vodId.hashCode(),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val scrollOffset = if (listState.firstVisibleItemIndex == 0) {
                                            listState.firstVisibleItemScrollOffset.toFloat()
                                        } else 360f
                                        translationY = scrollOffset * 0.30f
                                        val s = 1f + (scrollOffset / 2600f).coerceIn(0f, 0.10f)
                                        scaleX = s
                                        scaleY = s
                                    }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = if (cineColors.isDark) 0.40f else 0.20f),
                                            0.42f to Color.Transparent,
                                            0.78f to cineColors.canvas.copy(alpha = 0.88f),
                                            1.0f to cineColors.canvas
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                LiquidGlassOrb(
                                    onClick = onBack,
                                    size = 40.dp,
                                    darkGlassOverride = cineColors.isDark,
                                    modifier = Modifier.testTag("detail_back_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "返回",
                                        tint = if (cineColors.isDark) Color.White else cineColors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                LiquidGlassOrb(
                                    onClick = onToggleFavorite,
                                    size = 40.dp,
                                    darkGlassOverride = cineColors.isDark,
                                    modifier = Modifier.testTag("detail_favorite_button")
                                ) {
                                    Icon(
                                        imageVector = if (detailState.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "收藏",
                                        tint = if (detailState.isFavorite) cineColors.scoreAccent
                                        else if (cineColors.isDark) Color.White else cineColors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                CinemaPosterArtwork(
                                    posterUrl = detail.posterUrl,
                                    localDrawableName = detail.localDrawableName,
                                    contentDescription = detail.title,
                                    fallbackSeed = detail.vodId.hashCode(),
                                    modifier = Modifier
                                        .width(92.dp)
                                        .height(130.dp)
                                        .clip(posterShape)
                                        .border(1.dp, cineColors.hairlineBorder, posterShape)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    if (detail.remarks.isNotBlank()) {
                                        Surface(
                                            color = cineColors.accentPrimary,
                                            shape = cineColors.tagShape(6.dp)
                                        ) {
                                            Text(
                                                text = detail.remarks,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    Text(
                                        text = detail.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cineColors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (detail.subTitle.isNotBlank()) {
                                        Text(
                                            text = detail.subTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cineColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (detail.score.isNotBlank()) {
                                            ScoreMetaTag(score = detail.score, accent = cineColors.scoreAccent)
                                        }
                                        if (detail.year.isNotBlank()) MetaTag(detail.year)
                                        if (detail.typeName.isNotBlank()) MetaTag(detail.typeName)
                                        MetaTag(detail.sourceName)
                                    }
                                }
                            }
                        }
                    }

                    // Elastic Liquid Glass Play CTA + 4-Button Utility Bar
                    item(key = "action_deck") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassCapsule(
                                onClick = if (activeEpisodes.isNotEmpty()) {
                                    {
                                        val safeEpIdx = historyEpIdx.coerceIn(0, (activeEpisodes.size - 1).coerceAtLeast(0))
                                        onPlayEpisode(detail, safeLineIdx, safeEpIdx, resumePos)
                                    }
                                } else {
                                    {
                                        showCrossSourceSheet = true
                                        onSearchAlternatives(detail.title, detail.sourceId)
                                    }
                                },
                                shape = if (cineColors.isAnime) cineColors.tagShape(14.dp) else CircleShape,
                                highlighted = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("detail_play_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (activeEpisodes.isNotEmpty()) Icons.Filled.PlayArrow else Icons.Filled.SwapHoriz,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            activeEpisodes.isEmpty() -> "当前源无片源 · 一键全网换源"
                                            resumePos > 3000L -> "继续播放 ${formatDurationMs(resumePos)}"
                                            else -> "立即播放"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailQuickTile(
                                    icon = Icons.Filled.SwapHoriz,
                                    title = "全网换源",
                                    subtitle = "跨站检索",
                                    onClick = {
                                        showCrossSourceSheet = true
                                        onSearchAlternatives(detail.title, detail.sourceId)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_rescue_source_button")
                                )
                                DetailQuickTile(
                                    icon = Icons.Filled.FastForward,
                                    title = "片头尾",
                                    subtitle = "${effectiveIntro}s/${effectiveOutro}s",
                                    onClick = { showSkipSheet = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_skip_config_card")
                                )
                                DetailQuickTile(
                                    icon = Icons.Filled.Download,
                                    title = if (activeEpisodes.size > 1) "批量缓存" else "缓存",
                                    subtitle = "离线",
                                    onClick = {
                                        if (activeEpisodes.size > 1) {
                                            showBatchDownloadSheet = true
                                        } else {
                                            val ep = activeEpisodes.firstOrNull()
                                            if (ep != null) onDownloadEpisode(detail, 0, ep.name, ep.url)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_download_button")
                                )
                                DetailQuickTile(
                                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                                    title = "外部播",
                                    subtitle = "VLC/MX",
                                    onClick = {
                                        val ep = activeEpisodes.getOrNull(
                                            historyEpIdx.coerceIn(0, (activeEpisodes.size - 1).coerceAtLeast(0))
                                        )
                                        if (ep != null) {
                                            ExternalPlayerHelper.launchInExternalPlayer(
                                                context = context,
                                                streamOrFilePath = ep.url,
                                                title = "${detail.title} - ${ep.name}",
                                                positionMs = resumePos,
                                                packageName = preferences.preferredExternalPackage.ifBlank { null }
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_external_play_button")
                                )
                            }
                        }
                    }

                    // Play Lines & Episodes
                    if (detail.playLines.isNotEmpty()) {
                        item(key = "episodes_section") {
                            Surface(
                                shape = cineColors.cardShape(),
                                color = cineColors.cardSurface,
                                shadowElevation = cardElevation,
                                border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "选集 (${activeEpisodes.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cineColors.textPrimary
                                        )
                                        Surface(
                                            onClick = { reverseOrder = !reverseOrder },
                                            shape = CircleShape,
                                            color = cineColors.cardElevated
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            ) {
                                                Icon(Icons.Filled.SwapVert, contentDescription = null, tint = cineColors.textSecondary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (reverseOrder) "倒序" else "正序", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                                            }
                                        }
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(detail.playLines, key = { idx, l -> "dline_${idx}_${l.name}" }) { idx, line ->
                                            val isSelected = idx == safeLineIdx
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedLineIndex = idx },
                                                label = {
                                                    val tag = if (line.isDirectStream) "直链" else "嗅探"
                                                    Text("${line.name} [$tag·${line.episodes.size}]")
                                                },
                                                shape = cineColors.tagShape(),
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = cineColors.cardElevated,
                                                    labelColor = cineColors.textSecondary,
                                                    selectedContainerColor = cineColors.accentPrimary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }

                                    val indexed = activeEpisodes.mapIndexed { i, ep -> i to ep }.let { if (reverseOrder) it.reversed() else it }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        indexed.forEach { (epIdx, ep) ->
                                            val isWatched = detailState.watchHistory?.episodeIndex == epIdx
                                            Surface(
                                                onClick = { onPlayEpisode(detail, safeLineIdx, epIdx, 0L) },
                                                shape = cineColors.tagShape(),
                                                color = if (isWatched) cineColors.accentPrimary.copy(alpha = 0.14f) else cineColors.cardElevated,
                                                border = BorderStroke(
                                                    cineColors.borderWidth,
                                                    if (isWatched) cineColors.accentPrimary else cineColors.hairlineBorder
                                                ),
                                                modifier = Modifier.testTag("episode_chip_$epIdx")
                                            ) {
                                                Text(
                                                    text = ep.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isWatched) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isWatched) cineColors.accentPrimary else cineColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synopsis
                    item(key = "synopsis") {
                        Surface(
                            shape = cineColors.cardShape(),
                            color = cineColors.cardSurface,
                            shadowElevation = cardElevation,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (detail.director.isNotBlank()) {
                                    Text("导演：${detail.director}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                if (detail.actor.isNotBlank()) {
                                    Text("主演：${detail.actor}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                Text(
                                    text = detail.content.ifBlank { "暂无简介" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cineColors.textPrimary,
                                    maxLines = if (synopsisExpanded) 30 else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (detail.content.length > 80) {
                                    TextButton(
                                        onClick = { synopsisExpanded = !synopsisExpanded },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(if (synopsisExpanded) "收起" else "展开", color = cineColors.accentPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showSkipSheet) {
                    SkipIntroOutroSheet(
                        initialIntroSec = effectiveIntro,
                        initialOutroSec = effectiveOutro,
                        initialAutoIntro = detailState.skipConfig?.autoSkipIntro ?: preferences.autoSkipIntro,
                        initialAutoOutro = detailState.skipConfig?.autoSkipOutro ?: preferences.autoSkipOutro,
                        currentPositionMs = 0L,
                        durationMs = 0L,
                        onSave = { i, o, ai, ao ->
                            onSaveSkipConfig(SkipConfigEntity(detail.vodKey, i, o, ai, ao))
                        },
                        onDismiss = { showSkipSheet = false }
                    )
                }

                if (showCrossSourceSheet) {
                    CrossSourceRescueSheet(
                        title = detail.title,
                        isSearching = isSearchingAlternatives,
                        matches = crossSourceMatches,
                        onRetrySearch = { onSearchAlternatives(detail.title, detail.sourceId) },
                        onSelectMatch = { match -> onSelectAlternativeDetail(match) },
                        onDismiss = { showCrossSourceSheet = false }
                    )
                }

                if (showBatchDownloadSheet && activeEpisodes.isNotEmpty()) {
                    val selectedIndices = remember(safeLineIdx, activeEpisodes.size) { mutableStateListOf<Int>() }
                    ModalBottomSheet(
                        onDismissRequest = { showBatchDownloadSheet = false },
                        containerColor = cineColors.cardSurface,
                        contentColor = cineColors.textPrimary
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("批量离线缓存 (${selectedIndices.size}/${activeEpisodes.size})", style = MaterialTheme.typography.titleLarge)
                                TextButton(onClick = {
                                    if (selectedIndices.size == activeEpisodes.size) {
                                        selectedIndices.clear()
                                    } else {
                                        selectedIndices.clear()
                                        selectedIndices.addAll(activeEpisodes.indices)
                                    }
                                }) {
                                    Text(if (selectedIndices.size == activeEpisodes.size) "取消全选" else "全选", color = cineColors.accentPrimary)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeEpisodes.forEachIndexed { idx, ep ->
                                        val picked = idx in selectedIndices
                                        Surface(
                                            onClick = {
                                                if (picked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (picked) cineColors.accentPrimary else cineColors.cardElevated,
                                            border = BorderStroke(1.dp, if (picked) cineColors.accentPrimary else cineColors.hairlineBorder)
                                        ) {
                                            Text(
                                                text = ep.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (picked) Color.White else cineColors.textPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    onBatchDownload(detail, safeLineIdx, selectedIndices.toList())
                                    showBatchDownloadSheet = false
                                },
                                enabled = selectedIndices.isNotEmpty(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("开始缓存已选 ${selectedIndices.size} 集", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreMetaTag(score: String, accent: Color) {
    val cineColors = LocalCineColors.current
    Surface(
        color = cineColors.cardSurface.copy(alpha = 0.88f),
        shape = cineColors.tagShape(6.dp),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.48f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = score,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
private fun MetaTag(text: String) {
    val cineColors = LocalCineColors.current
    Surface(
        color = cineColors.cardSurface.copy(alpha = 0.88f),
        shape = cineColors.tagShape(6.dp),
        border = BorderStroke(0.6.dp, cineColors.hairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = cineColors.textSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun DetailQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentOverride: Color? = null
) {
    val cineColors = LocalCineColors.current
    Surface(
        onClick = onClick,
        shape = cineColors.cardShape(cineColors.cardCornerRadius - 2.dp),
        color = cineColors.cardSurface,
        shadowElevation = if (cineColors.isDark) 0.dp else 2.5.dp,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = modifier
            .height(66.dp)
            .jellyPressPhysics(1.03f, 0.94f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentOverride ?: cineColors.accentPrimary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cineColors.textPrimary, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary, maxLines = 1)
        }
    }
}
