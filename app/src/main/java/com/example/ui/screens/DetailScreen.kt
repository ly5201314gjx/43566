package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SkipConfigEntity
import com.example.data.local.UserPreferences
import com.example.data.model.VodDetail
import com.example.ui.components.CinemaPosterArtwork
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
    var selectedLineIndex by remember(detailState.detail?.vodKey) {
        mutableIntStateOf(detailState.watchHistory?.lineIndex ?: 0)
    }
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
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 48.dp)
                ) {
                    // Backdrop Hero Banner
                    item(key = "backdrop") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                        ) {
                            CinemaPosterArtwork(
                                posterUrl = detail.posterUrl,
                                localDrawableName = detail.localDrawableName,
                                contentDescription = detail.title,
                                fallbackSeed = detail.vodId.hashCode(),
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.45f),
                                            0.55f to Color.Black.copy(alpha = 0.25f),
                                            1.0f to MaterialTheme.colorScheme.background
                                        )
                                    )
                            )

                            // Top navigation buttons
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    onClick = onBack,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("detail_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                                    }
                                }
                                Surface(
                                    onClick = onToggleFavorite,
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier
                                        .size(44.dp)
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
                        }
                    }

                    // Metadata & Primary Actions
                    item(key = "info_block") {
                        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                            Text(
                                text = detail.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = cineColors.textPrimary
                            )
                            if (detail.subTitle.isNotBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = detail.subTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cineColors.textSecondary
                                )
                            }
                            Spacer(Modifier.height(10.dp))

                            // Metadata Pills
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (detail.score.isNotBlank()) {
                                    MetaPill(text = "★ ${detail.score}", accent = cineColors.scoreGold)
                                }
                                if (detail.year.isNotBlank()) MetaPill(text = detail.year)
                                if (detail.typeName.isNotBlank()) MetaPill(text = detail.typeName)
                                if (detail.area.isNotBlank()) MetaPill(text = detail.area)
                                if (detail.remarks.isNotBlank()) MetaPill(text = detail.remarks, accent = cineColors.accentSecondary)
                                MetaPill(text = detail.sourceName)
                            }

                            Spacer(Modifier.height(16.dp))

                            // Play CTA + External Player CTA
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (detail.playLines.isNotEmpty()) {
                                            val epIdx = historyEpIdx.coerceIn(0, (activeLine?.episodes?.size ?: 1) - 1)
                                            onPlayEpisode(detail, safeLineIdx, epIdx, resumePos)
                                        }
                                    },
                                    enabled = detail.playLines.isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_play_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (resumePos > 3000L) "继续观看 (${formatDurationMs(resumePos)})" else "立即播放",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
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
                                    enabled = activeLine != null && activeLine.episodes.isNotEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("detail_external_play_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("外部APP")
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Skip Intro / Outro Quick Card + Download Episode 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    onClick = { showSkipSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = cineColors.cardSurface,
                                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_skip_config_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.FastForward, contentDescription = null, tint = cineColors.accentPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("本片片头/片尾", style = MaterialTheme.typography.labelLarge, color = cineColors.textPrimary)
                                            Text("跳过 ${effectiveIntro}s / ${effectiveOutro}s", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                                        }
                                    }
                                }

                                Surface(
                                    onClick = {
                                        val ep = activeLine?.episodes?.firstOrNull()
                                        if (ep != null) {
                                            onDownloadEpisode(detail, 0, ep.name, ep.url)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = cineColors.cardSurface,
                                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_download_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, tint = cineColors.accentSecondary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text("离线缓存", style = MaterialTheme.typography.labelLarge, color = cineColors.textPrimary)
                                            Text("保存至本地目录", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Play Lines & Episodes Grid
                    if (detail.playLines.isNotEmpty()) {
                        item(key = "lines_section") {
                            Column(modifier = Modifier.padding(top = 20.dp)) {
                                Text(
                                    text = "播放线路与选集",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cineColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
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
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeLine?.episodes?.forEachIndexed { epIdx, ep ->
                                        val isWatched = detailState.watchHistory?.episodeIndex == epIdx
                                        Surface(
                                            onClick = { onPlayEpisode(detail, safeLineIdx, epIdx, 0L) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isWatched) cineColors.accentPrimary.copy(alpha = 0.2f) else cineColors.cardSurface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isWatched) cineColors.accentPrimary else cineColors.hairlineBorder
                                            ),
                                            modifier = Modifier.testTag("episode_chip_$epIdx")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = ep.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isWatched) cineColors.accentPrimary else cineColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cast & Synopsis
                    item(key = "synopsis") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cineColors.cardSurface,
                            border = BorderStroke(1.dp, cineColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("影片简介", style = MaterialTheme.typography.titleMedium, color = cineColors.textPrimary)
                                if (detail.director.isNotBlank()) {
                                    Text("导演：${detail.director}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                if (detail.actor.isNotBlank()) {
                                    Text("主演：${detail.actor}", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                }
                                Text(
                                    text = detail.content.ifBlank { "暂无剧情简介" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cineColors.textPrimary
                                )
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
                            onSaveSkipConfig(
                                SkipConfigEntity(
                                    vodKey = detail.vodKey,
                                    introSeconds = i,
                                    outroSeconds = o,
                                    autoSkipIntro = ai,
                                    autoSkipOutro = ao
                                )
                            )
                        },
                        onDismiss = { showSkipSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaPill(text: String, accent: Color? = null) {
    val cineColors = LocalCineColors.current
    Surface(
        color = cineColors.cardSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent?.copy(alpha = 0.45f) ?: cineColors.hairlineBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accent ?: cineColors.textSecondary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
