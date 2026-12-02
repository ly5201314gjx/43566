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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.VodDetail
import com.example.ui.components.CinemaPosterArtwork
import com.example.ui.components.tactilePressScale
import com.example.ui.player.ExternalPlayerHelper
import com.example.ui.player.SkipIntroOutroSheet
import com.example.ui.player.formatDurationMs
import com.example.ui.theme.LocalCineColors
import com.example.ui.viewmodel.DetailUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    detailState: DetailUiState,
    preferences: UserPreferences,
    onBack: () -> Unit,
    onPlayEpisode: (VodDetail, Int, Int, Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveSkipConfig: (SkipConfigEntity) -> Unit,
    onDownloadEpisode: (VodDetail, Int, String, String) -> Unit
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

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            detailState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = cineColors.accentPrimary)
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
                    Button(onClick = onBack) { Text("返回") }
                }
            }
            else -> {
                val detail = detailState.detail
                val safeLineIdx = selectedLineIndex.coerceIn(0, (detail.playLines.size - 1).coerceAtLeast(0))
                val activeLine = detail.playLines.getOrNull(safeLineIdx)
                val historyEpIdx = detailState.watchHistory?.episodeIndex ?: 0
                val resumePos = detailState.watchHistory?.positionMs ?: 0L
                val effectiveIntro = detailState.skipConfig?.introSeconds ?: preferences.globalSkipIntroSec
                val effectiveOutro = detailState.skipConfig?.outroSeconds ?: preferences.globalSkipOutroSec

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 52.dp)
                ) {
                    // Immersive Parallax Collapsing Backdrop + Overlapping Poster Dossier
                    item(key = "parallax_header") {
                        val scrollOffset = if (listState.firstVisibleItemIndex == 0) {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        } else 400f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(352.dp)
                        ) {
                            CinemaPosterArtwork(
                                posterUrl = detail.posterUrl,
                                localDrawableName = detail.localDrawableName,
                                contentDescription = detail.title,
                                fallbackSeed = detail.vodId.hashCode(),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationY = scrollOffset * 0.35f
                                        val s = 1f + (scrollOffset / 2400f).coerceIn(0f, 0.12f)
                                        scaleX = s
                                        scaleY = s
                                    }
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.5f),
                                            0.46f to Color.Black.copy(alpha = 0.28f),
                                            0.84f to MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                                            1.0f to MaterialTheme.colorScheme.background
                                        )
                                    )
                            )

                            // Floating Top Back & Favorite buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    onClick = onBack,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .tactilePressScale(0.92f)
                                        .testTag("detail_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                                    }
                                }
                                Surface(
                                    onClick = onToggleFavorite,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.24f)),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .tactilePressScale(0.92f)
                                        .testTag("detail_favorite_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (detailState.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = "收藏",
                                            tint = if (detailState.isFavorite) cineColors.scoreGold else Color.White
                                        )
                                    }
                                }
                            }

                            // Overlapping Poster + Title + Core Specs
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                CinemaPosterArtwork(
                                    posterUrl = detail.posterUrl,
                                    localDrawableName = detail.localDrawableName,
                                    contentDescription = detail.title,
                                    fallbackSeed = detail.vodId.hashCode(),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(136.dp)
                                        .clip(RoundedCornerShape(cineColors.posterCornerRadius))
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(cineColors.posterCornerRadius))
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    if (detail.remarks.isNotBlank()) {
                                        Surface(
                                            color = cineColors.accentPrimary,
                                            shape = RoundedCornerShape(6.dp)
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
                                        style = MaterialTheme.typography.headlineSmall,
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
                                            MetaTag("★ ${detail.score}", cineColors.scoreGold)
                                        }
                                        if (detail.year.isNotBlank()) MetaTag(detail.year)
                                        if (detail.typeName.isNotBlank()) MetaTag(detail.typeName)
                                        MetaTag(detail.sourceName)
                                    }
                                }
                            }
                        }
                    }

                    // Tactile Primary Play CTA + 4-Button Utility Bar
                    item(key = "action_deck") {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (detail.playLines.isNotEmpty()) {
                                        val epIdx = historyEpIdx.coerceIn(0, (activeLine?.episodes?.size ?: 1) - 1)
                                        onPlayEpisode(detail, safeLineIdx, epIdx, resumePos)
                                    }
                                },
                                enabled = detail.playLines.isNotEmpty(),
                                shape = RoundedCornerShape(cineColors.chipCornerRadius + 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .tactilePressScale(0.96f)
                                    .testTag("detail_play_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (resumePos > 3000L) "继续播放 · ${formatDurationMs(resumePos)}" else "立即沉浸播放",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            // Crisp 4-Column Quick Action Dock
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
                                    title = "离线缓存",
                                    subtitle = "保存本机",
                                    onClick = {
                                        val ep = activeLine?.episodes?.firstOrNull()
                                        if (ep != null) onDownloadEpisode(detail, 0, ep.name, ep.url)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_download_button")
                                )
                                DetailQuickTile(
                                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                                    title = "外部APP",
                                    subtitle = "VLC/MX",
                                    onClick = {
                                        val ep = activeLine?.episodes?.getOrNull(
                                            historyEpIdx.coerceIn(0, (activeLine.episodes.size - 1).coerceAtLeast(0))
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
                                DetailQuickTile(
                                    icon = if (detailState.isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    title = if (detailState.isFavorite) "已收藏" else "收藏",
                                    subtitle = "本地片单",
                                    accentOverride = if (detailState.isFavorite) cineColors.scoreGold else null,
                                    onClick = onToggleFavorite,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Play Lines & Episodes Section with Reverse Sort
                    if (detail.playLines.isNotEmpty()) {
                        item(key = "episodes_section") {
                            Surface(
                                shape = RoundedCornerShape(cineColors.cardCornerRadius),
                                color = cineColors.cardSurface,
                                border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 6.dp)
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
                                            text = "播放线路与选集 (${activeLine?.episodes?.size ?: 0})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cineColors.textPrimary
                                        )
                                        Surface(
                                            onClick = { reverseOrder = !reverseOrder },
                                            shape = RoundedCornerShape(8.dp),
                                            color = cineColors.cardElevated
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Filled.SwapVert, contentDescription = null, tint = cineColors.textSecondary, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(if (reverseOrder) "倒序" else "正序", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                                            }
                                        }
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(detail.playLines) { idx, line ->
                                            val isSelected = idx == safeLineIdx
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedLineIndex = idx },
                                                label = { Text("${line.name} (${line.episodes.size})") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = cineColors.accentPrimary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }

                                    val eps = activeLine?.episodes.orEmpty()
                                    val indexed = eps.mapIndexed { i, ep -> i to ep }.let { if (reverseOrder) it.reversed() else it }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        indexed.forEach { (epIdx, ep) ->
                                            val isWatched = detailState.watchHistory?.episodeIndex == epIdx
                                            Surface(
                                                onClick = { onPlayEpisode(detail, safeLineIdx, epIdx, 0L) },
                                                shape = RoundedCornerShape(cineColors.chipCornerRadius),
                                                color = if (isWatched) cineColors.accentPrimary.copy(alpha = 0.16f) else cineColors.cardElevated,
                                                border = BorderStroke(
                                                    cineColors.borderWidth,
                                                    if (isWatched) cineColors.accentPrimary else cineColors.hairlineBorder
                                                ),
                                                modifier = Modifier
                                                    .tactilePressScale(0.94f)
                                                    .testTag("episode_chip_$epIdx")
                                            ) {
                                                Text(
                                                    text = ep.name,
                                                    style = MaterialTheme.typography.labelLarge.copy(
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

                    // Expandable Editorial Synopsis
                    item(key = "synopsis") {
                        Surface(
                            shape = RoundedCornerShape(cineColors.cardCornerRadius),
                            color = cineColors.cardSurface,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("剧情与演职员", style = MaterialTheme.typography.titleMedium, color = cineColors.textPrimary)
                                if (detail.director.isNotBlank()) {
                                    Text("导演：${detail.director}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                if (detail.actor.isNotBlank()) {
                                    Text("主演：${detail.actor}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                Text(
                                    text = detail.content.ifBlank { "暂无剧情简介" },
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
                                        Text(if (synopsisExpanded) "收起简介" else "展开全文", color = cineColors.accentPrimary)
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
            }
        }
    }
}

@Composable
private fun MetaTag(text: String, accent: Color? = null) {
    val cineColors = LocalCineColors.current
    Surface(
        color = cineColors.cardSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.6.dp, accent?.copy(alpha = 0.45f) ?: cineColors.hairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent ?: cineColors.textSecondary,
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
        shape = RoundedCornerShape(cineColors.cardCornerRadius - 2.dp),
        color = cineColors.cardSurface,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = modifier
            .height(68.dp)
            .tactilePressScale(0.94f)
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
