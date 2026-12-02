package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeStyle
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.PlayerCarrierType
import com.example.data.local.UserPreferences
import com.example.data.local.WatchHistoryEntity
import com.example.ui.components.CineSegmentedControl
import com.example.ui.components.CinemaPosterArtwork
import com.example.ui.components.ThemeAtmosphereCanvas
import com.example.ui.components.ThemePreviewOptionCard
import com.example.ui.components.jellyPressPhysics
import com.example.ui.player.ExternalPlayerHelper
import com.example.ui.player.formatDurationMs
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileHubScreen(
    preferences: UserPreferences,
    watchHistory: List<WatchHistoryEntity>,
    favorites: List<FavoriteEntity>,
    downloads: List<DownloadTaskEntity>,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onSelectCarrier: (PlayerCarrierType) -> Unit,
    onSelectPreferredExternal: (String) -> Unit,
    onUpdateGlobalSkip: (intro: Int, outro: Int, autoIntro: Boolean, autoOutro: Boolean) -> Unit,
    onUpdatePlaybackDefaults: (
        defaultSpeed: Float?,
        longPressSpeed: Float?,
        autoPlayNext: Boolean?,
        gesturesEnabled: Boolean?,
        showStats: Boolean?
    ) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onClearHistory: () -> Unit,
    onOpenFavorite: (FavoriteEntity) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onPlayLocalDownload: (DownloadTaskEntity) -> Unit,
    onRetryDownload: (DownloadTaskEntity) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (DownloadTaskEntity) -> Unit
) {
    val cineColors = LocalCineColors.current
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) }
    val externalPlayers = remember(selectedSection) {
        ExternalPlayerHelper.getExternalPlayersWithStatus(context)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Immediate Draggable Liquid Glass Segmented Control (no redundant top header text)
            item(key = "hub_segmented") {
                CineSegmentedControl(
                    items = listOf(
                        "外观引擎",
                        "离线 (${downloads.size})",
                        "片单记录"
                    ),
                    selectedIndex = selectedSection,
                    onSelect = { selectedSection = it },
                    modifier = Modifier.testTag("hub_segmented_control")
                )
            }

            when (selectedSection) {
                0 -> {
                    item(key = "theme_section") {
                        SectionCard(
                            icon = Icons.Filled.Palette,
                            title = "视觉主题"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppThemeStyle.entries.forEach { style ->
                                    ThemePreviewOptionCard(
                                        style = style,
                                        isSelected = preferences.themeStyle == style,
                                        onClick = { onSelectTheme(style) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "carrier_section") {
                        SectionCard(
                            icon = Icons.Filled.SettingsInputComponent,
                            title = "播放内核"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PlayerCarrierType.entries.forEach { carrier ->
                                    val selected = preferences.playerCarrier == carrier
                                    Surface(
                                        onClick = { onSelectCarrier(carrier) },
                                        shape = cineColors.cardShape(14.dp),
                                        color = cineColors.cardElevated,
                                        border = BorderStroke(
                                            if (selected) 1.8.dp else cineColors.borderWidth,
                                            if (selected) cineColors.accentPrimary else cineColors.hairlineBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .jellyPressPhysics(1.015f, 0.97f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(carrier.displayName, style = MaterialTheme.typography.titleSmall, color = cineColors.textPrimary)
                                                Text(carrier.subtitle, style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                                            }
                                            if (selected) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = "已选", tint = cineColors.accentPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "external_players_section") {
                        SectionCard(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            title = "外部播放器"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                externalPlayers.forEach { app ->
                                    val isPreferred = preferences.preferredExternalPackage == app.packageName
                                    Surface(
                                        shape = cineColors.cardShape(14.dp),
                                        color = cineColors.cardElevated,
                                        border = BorderStroke(
                                            if (isPreferred) 1.8.dp else cineColors.borderWidth,
                                            if (isPreferred) cineColors.accentSecondary else cineColors.hairlineBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(app.name, style = MaterialTheme.typography.titleSmall, color = cineColors.textPrimary)
                                                    Spacer(Modifier.width(6.dp))
                                                    Surface(
                                                        color = if (app.isInstalled) cineColors.speedGreen.copy(alpha = 0.18f) else cineColors.hairlineBorder,
                                                        shape = cineColors.tagShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = if (app.isInstalled) "已装" else "未装",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (app.isInstalled) cineColors.speedGreen else cineColors.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Text(app.supportedFormats, style = MaterialTheme.typography.labelSmall, color = cineColors.accentSecondary)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            if (app.isInstalled) {
                                                Button(
                                                    onClick = { onSelectPreferredExternal(app.packageName) },
                                                    shape = CircleShape,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isPreferred) cineColors.accentSecondary else cineColors.accentPrimary
                                                    )
                                                ) {
                                                    Text(if (isPreferred) "默认" else "选用", style = MaterialTheme.typography.labelMedium)
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { ExternalPlayerHelper.openPlayerDownloadPage(context, app) },
                                                    shape = CircleShape
                                                ) {
                                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("获取", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "global_skip_section") {
                        SectionCard(
                            icon = Icons.Filled.FastForward,
                            title = "片头尾与播放偏好"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("跳过片头 (${preferences.globalSkipIntroSec}s)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = preferences.autoSkipIntro,
                                        onCheckedChange = {
                                            onUpdateGlobalSkip(
                                                preferences.globalSkipIntroSec,
                                                preferences.globalSkipOutroSec,
                                                it,
                                                preferences.autoSkipOutro
                                            )
                                        }
                                    )
                                }
                                Slider(
                                    value = preferences.globalSkipIntroSec.toFloat(),
                                    onValueChange = {
                                        onUpdateGlobalSkip(
                                            it.roundToInt(),
                                            preferences.globalSkipOutroSec,
                                            preferences.autoSkipIntro,
                                            preferences.autoSkipOutro
                                        )
                                    },
                                    valueRange = 0f..240f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = cineColors.accentPrimary,
                                        activeTrackColor = cineColors.accentPrimary
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("跳过片尾 (${preferences.globalSkipOutroSec}s)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = preferences.autoSkipOutro,
                                        onCheckedChange = {
                                            onUpdateGlobalSkip(
                                                preferences.globalSkipIntroSec,
                                                preferences.globalSkipOutroSec,
                                                preferences.autoSkipIntro,
                                                it
                                            )
                                        }
                                    )
                                }
                                Slider(
                                    value = preferences.globalSkipOutroSec.toFloat(),
                                    onValueChange = {
                                        onUpdateGlobalSkip(
                                            preferences.globalSkipIntroSec,
                                            it.roundToInt(),
                                            preferences.autoSkipIntro,
                                            preferences.autoSkipOutro
                                        )
                                    },
                                    valueRange = 0f..240f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = cineColors.accentSecondary,
                                        activeTrackColor = cineColors.accentSecondary
                                    )
                                )

                                Text("长按倍速", style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1.5f, 2.0f, 2.5f, 3.0f).forEach { spd ->
                                        FilterChip(
                                            selected = preferences.longPressSpeed == spd,
                                            onClick = { onUpdatePlaybackDefaults(null, spd, null, null, null) },
                                            label = { Text("${spd}x") }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("自动连播下一集", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = preferences.autoPlayNext,
                                        onCheckedChange = { onUpdatePlaybackDefaults(null, null, it, null, null) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("手势控制亮度 / 音量 / 进度", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = preferences.gestureControlsEnabled,
                                        onCheckedChange = { onUpdatePlaybackDefaults(null, null, null, it, null) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("实时解码参数 HUD", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = preferences.showDebugStats,
                                        onCheckedChange = { onUpdatePlaybackDefaults(null, null, null, null, it) }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (downloads.isEmpty()) {
                        item(key = "downloads_empty") {
                            EmptyHubCard(
                                icon = Icons.Filled.DownloadDone,
                                title = "暂无离线缓存"
                            )
                        }
                    } else {
                        items(downloads, key = { it.taskId }) { task ->
                            DownloadTaskCard(
                                task = task,
                                onPlay = { onPlayLocalDownload(task) },
                                onRetry = { onRetryDownload(task) },
                                onOpenExternal = {
                                    if (task.localFilePath.isNotBlank()) {
                                        ExternalPlayerHelper.launchInExternalPlayer(
                                            context = context,
                                            streamOrFilePath = task.localFilePath,
                                            title = "${task.title} - ${task.episodeName}",
                                            packageName = preferences.preferredExternalPackage.ifBlank { null }
                                        )
                                    }
                                },
                                onCancel = { onCancelDownload(task.taskId) },
                                onDelete = { onDeleteDownload(task) }
                            )
                        }
                    }
                }

                2 -> {
                    item(key = "favorites_block") {
                        SectionCard(
                            icon = Icons.Filled.Bookmark,
                            title = "收藏 (${favorites.size})"
                        ) {
                            if (favorites.isEmpty()) {
                                Text("暂无收藏", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(favorites, key = { it.vodKey }) { fav ->
                                        Surface(
                                            onClick = { onOpenFavorite(fav) },
                                            shape = cineColors.cardShape(14.dp),
                                            color = cineColors.cardElevated,
                                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                                            modifier = Modifier.width(134.dp)
                                        ) {
                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(150.dp)
                                                ) {
                                                    CinemaPosterArtwork(
                                                        posterUrl = fav.posterUrl,
                                                        localDrawableName = fav.localDrawableName,
                                                        contentDescription = fav.title,
                                                        fallbackSeed = fav.vodKey.hashCode(),
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    IconButton(
                                                        onClick = { onRemoveFavorite(fav.vodKey) },
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "移出收藏", tint = Color.White)
                                                    }
                                                }
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text(fav.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(fav.sourceName, style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "history_block") {
                        SectionCard(
                            icon = Icons.Filled.History,
                            title = "观看记录 (${watchHistory.size})",
                            trailing = {
                                if (watchHistory.isNotEmpty()) {
                                    TextButton(onClick = onClearHistory) { Text("清空") }
                                }
                            }
                        ) {
                            if (watchHistory.isEmpty()) {
                                Text("暂无记录", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    watchHistory.forEach { hist ->
                                        val progressFrac = if (hist.durationMs > 0L) {
                                            (hist.positionMs.toFloat() / hist.durationMs.toFloat()).coerceIn(0f, 1f)
                                        } else 0f
                                        Surface(
                                            onClick = { onResumeHistory(hist) },
                                            shape = cineColors.cardShape(12.dp),
                                            color = cineColors.cardElevated,
                                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(hist.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(
                                                            text = "${hist.episodeName.ifBlank { "正片" }} · ${formatDurationMs(hist.positionMs)} / ${formatDurationMs(hist.durationMs)} · ${hist.sourceName}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = cineColors.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Icon(Icons.Filled.PlayArrow, contentDescription = "续播", tint = cineColors.accentPrimary)
                                                }
                                                if (progressFrac > 0.01f) {
                                                    LinearProgressIndicator(
                                                        progress = { progressFrac },
                                                        color = cineColors.accentPrimary,
                                                        trackColor = cineColors.hairlineBorder,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTaskEntity,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onOpenExternal: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val cineColors = LocalCineColors.current
    val sizeMb = String.format("%.1f MB", task.downloadedBytes / (1024f * 1024f))
    val statusText = when (task.status) {
        "DOWNLOADING" -> "${(task.progress * 100).toInt()}% · $sizeMb"
        "COMPLETED" -> "已完成 · $sizeMb"
        "FAILED" -> "失败" + if (task.errorMessage.isNotBlank()) " (${task.errorMessage})" else ""
        "CANCELLED" -> "已取消"
        else -> "排队中"
    }

    Surface(
        shape = cineColors.cardShape(),
        color = cineColors.cardSurface,
        shadowElevation = if (cineColors.isDark) 0.dp else 3.dp,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${task.episodeName} · $statusText", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "删除缓存", tint = Color(0xFFEF4444))
                }
            }

            if (task.status == "DOWNLOADING") {
                LinearProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    color = cineColors.accentPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = onCancel, shape = CircleShape) {
                    Text("取消")
                }
            } else if (task.status == "FAILED" || task.status == "CANCELLED") {
                OutlinedButton(onClick = onRetry, shape = CircleShape) {
                    Text("重试缓存")
                }
            } else if (task.status == "COMPLETED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPlay,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("离线播放")
                    }
                    OutlinedButton(onClick = onOpenExternal, shape = CircleShape) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("外部播")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cineColors = LocalCineColors.current
    Surface(
        shape = cineColors.cardShape(),
        color = cineColors.cardSurface,
        shadowElevation = if (cineColors.isDark) 0.dp else 3.dp,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = cineColors.accentPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = cineColors.textPrimary)
                }
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun EmptyHubCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    val cineColors = LocalCineColors.current
    Surface(
        shape = cineColors.cardShape(),
        color = cineColors.cardSurface,
        shadowElevation = if (cineColors.isDark) 0.dp else 3.dp,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = cineColors.accentSecondary, modifier = Modifier.size(38.dp))
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = cineColors.textPrimary)
        }
    }
}
