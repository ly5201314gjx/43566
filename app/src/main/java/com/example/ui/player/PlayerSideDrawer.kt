package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerCarrierType
import com.example.data.model.CrossSourceMatch
import com.example.data.model.ExternalPlayerApp
import com.example.data.model.PlayLine
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassOrb
import com.example.ui.components.jellyPressPhysics
import kotlin.math.roundToInt

enum class PlayerDrawerTab(val title: String) {
    EPISODES("选集"),
    SKIP_AB("片头尾"),
    PRO_SETTINGS("音画"),
    SOURCES("换源"),
    CARRIER("内核")
}

/**
 * Fullscreen Landscape Refractive Liquid Glass Side Drawer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenCinemaSideDrawer(
    initialTab: PlayerDrawerTab,
    accentColor: Color,
    playLines: List<PlayLine>,
    currentLineIndex: Int,
    currentEpisodeIndex: Int,
    introSec: Int,
    outroSec: Int,
    autoSkipIntro: Boolean,
    autoSkipOutro: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    abStartMs: Long?,
    abEndMs: Long?,
    speed: Float,
    aspectRatio: AspectRatioMode,
    picturePreset: CinemaPicturePreset,
    audioBoostPercent: Int,
    isMirrored: Boolean,
    loopSingle: Boolean,
    autoPlayNext: Boolean,
    sleepTimerMinutes: Int,
    showStatsHud: Boolean,
    activeCarrier: PlayerCarrierType,
    externalPlayers: List<ExternalPlayerApp>,
    trackSummary: String,
    tracksSnapshot: PlayerTracksSnapshot,
    isSearchingAlternatives: Boolean,
    crossSourceMatches: List<CrossSourceMatch>,
    onSelectLineEpisode: (Int, Int) -> Unit,
    onSaveSkip: (Int, Int, Boolean, Boolean) -> Unit,
    onSetAbStart: () -> Unit,
    onSetAbEnd: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAspectChange: (AspectRatioMode) -> Unit,
    onPicturePresetChange: (CinemaPicturePreset) -> Unit,
    onAudioBoostChange: (Int) -> Unit,
    onSelectVideoTrack: (TrackOption) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onMirrorToggle: (Boolean) -> Unit,
    onLoopToggle: (Boolean) -> Unit,
    onAutoNextToggle: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onShowStatsToggle: (Boolean) -> Unit,
    onSearchAlternatives: () -> Unit,
    onSelectAlternativeSource: (CrossSourceMatch) -> Unit,
    onSelectCarrier: (PlayerCarrierType) -> Unit,
    onLaunchExternal: (ExternalPlayerApp?) -> Unit,
    onDownloadExternalApp: (ExternalPlayerApp) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var reverseOrder by remember { mutableStateOf(false) }
    var selectedLine by remember(currentLineIndex, playLines.size) {
        mutableIntStateOf(currentLineIndex.coerceIn(0, (playLines.size - 1).coerceAtLeast(0)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val drawerShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(376.dp)
                .clip(drawerShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xEE14151D), Color(0xF50A0B0F))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                    ),
                    shape = drawerShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayerDrawerTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            LiquidGlassCapsule(
                                onClick = {
                                    activeTab = tab
                                    if (tab == PlayerDrawerTab.SOURCES && crossSourceMatches.isEmpty() && !isSearchingAlternatives) {
                                        onSearchAlternatives()
                                    }
                                },
                                shape = CircleShape,
                                darkGlassOverride = !selected,
                                highlighted = selected,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            ) {
                                Text(
                                    text = tab.title,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    LiquidGlassOrb(
                        onClick = onDismiss,
                        size = 34.dp,
                        darkGlassOverride = true
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "关闭",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        PlayerDrawerTab.EPISODES -> {
                            if (playLines.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(playLines, key = { idx, l -> "dl_${idx}_${l.name}" }) { idx, line ->
                                        FilterChip(
                                            selected = idx == selectedLine,
                                            onClick = { selectedLine = idx },
                                            label = { Text("${line.name}${if (line.isDirectStream) "·直链" else "·嗅探"}", color = Color.White) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                selectedContainerColor = accentColor
                                            )
                                        )
                                    }
                                }
                            }

                            val eps = playLines.getOrNull(selectedLine)?.episodes.orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${eps.size} 集", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                LiquidGlassCapsule(
                                    onClick = { reverseOrder = !reverseOrder },
                                    shape = CircleShape,
                                    darkGlassOverride = true
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(Icons.Filled.SwapVert, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(if (reverseOrder) "倒序" else "正序", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }

                            val indexed = eps.mapIndexed { i, ep -> i to ep }.let { if (reverseOrder) it.reversed() else it }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                indexed.forEach { (epIdx, ep) ->
                                    val isCurrent = selectedLine == currentLineIndex && epIdx == currentEpisodeIndex
                                    LiquidGlassCapsule(
                                        onClick = {
                                            onSelectLineEpisode(selectedLine, epIdx)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        cornerRadiusDp = 10.dp,
                                        darkGlassOverride = !isCurrent,
                                        highlighted = isCurrent
                                    ) {
                                        Text(
                                            text = ep.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        PlayerDrawerTab.SKIP_AB -> {
                            var localIntro by remember(introSec) { mutableIntStateOf(introSec) }
                            var localOutro by remember(outroSec) { mutableIntStateOf(outroSec) }
                            var localAutoIntro by remember(autoSkipIntro) { mutableStateOf(autoSkipIntro) }
                            var localAutoOutro by remember(autoSkipOutro) { mutableStateOf(autoSkipOutro) }

                            DrawerToggleRow("跳过片头 ${formatDurationMs(localIntro * 1000L)}", localAutoIntro) {
                                localAutoIntro = it
                                onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                            }
                            Slider(
                                value = localIntro.toFloat(),
                                onValueChange = { localIntro = it.roundToInt() },
                                onValueChangeFinished = { onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro) },
                                valueRange = 0f..300f,
                                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 60, 90, 120).forEach { s ->
                                    DrawerPill(if (s == 0) "关闭" else "${s}s", localIntro == s, accentColor) {
                                        localIntro = s
                                        onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                                    }
                                }
                                val curSec = (currentPositionMs / 1000L).toInt().coerceIn(0, 300)
                                DrawerPill("当前 ${curSec}s", false, accentColor) {
                                    localIntro = curSec
                                    localAutoIntro = true
                                    onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            DrawerToggleRow("跳过片尾 ${formatDurationMs(localOutro * 1000L)}", localAutoOutro) {
                                localAutoOutro = it
                                onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                            }
                            Slider(
                                value = localOutro.toFloat(),
                                onValueChange = { localOutro = it.roundToInt() },
                                onValueChangeFinished = { onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro) },
                                valueRange = 0f..300f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF38BDF8), activeTrackColor = Color(0xFF38BDF8))
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0, 30, 60, 90).forEach { s ->
                                    DrawerPill(if (s == 0) "关闭" else "剩${s}s", localOutro == s, Color(0xFF38BDF8)) {
                                        localOutro = s
                                        onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Repeat, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("A-B 区间循环", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            if (abStartMs != null || abEndMs != null) {
                                Text(
                                    text = "${abStartMs?.let { formatDurationMs(it) } ?: "--:--"} → ${abEndMs?.let { formatDurationMs(it) } ?: "--:--"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DrawerPill("起点 A", abStartMs != null, Color(0xFF38BDF8), onSetAbStart)
                                DrawerPill("终点 B", abEndMs != null, Color(0xFF38BDF8), onSetAbEnd)
                                if (abStartMs != null || abEndMs != null) {
                                    DrawerPill("清除", false, Color(0xFFEF4444), onClearAbLoop)
                                }
                            }
                        }

                        PlayerDrawerTab.PRO_SETTINGS -> {
                            Text("倍速", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { s ->
                                    DrawerPill("${s}x", speed == s, accentColor) { onSpeedChange(s) }
                                }
                            }

                            Text("画面比例", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AspectRatioMode.entries.forEach { m ->
                                    DrawerPill(m.label, aspectRatio == m, accentColor) { onAspectChange(m) }
                                }
                            }

                            Text("电影色彩滤镜", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CinemaPicturePreset.entries.forEach { p ->
                                    DrawerPill(p.label, picturePreset == p, Color(0xFF38BDF8)) { onPicturePresetChange(p) }
                                }
                            }

                            if (tracksSnapshot.videoQualities.size > 1) {
                                Text("画质轨道", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tracksSnapshot.videoQualities.forEach { q ->
                                        DrawerPill(q.label, q.isSelected, accentColor) { onSelectVideoTrack(q) }
                                    }
                                }
                            }

                            if (tracksSnapshot.audioTracks.size > 1) {
                                Text("音轨", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tracksSnapshot.audioTracks.forEach { a ->
                                        DrawerPill(a.label, a.isSelected, Color(0xFF38BDF8)) { onSelectAudioTrack(a) }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("字幕轨道", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                                DrawerPill("导入本地字幕", false, accentColor) {
                                    onPickLocalSubtitle()
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tracksSnapshot.subtitleTracks.forEach { s ->
                                    DrawerPill(s.label, s.isSelected, accentColor) { onSelectSubtitleTrack(s) }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("响度增强", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                                Text("${audioBoostPercent}%", style = MaterialTheme.typography.labelMedium, color = accentColor)
                            }
                            Slider(
                                value = audioBoostPercent.toFloat(),
                                onValueChange = { onAudioBoostChange((it / 10f).roundToInt() * 10) },
                                valueRange = 100f..200f,
                                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor)
                            )

                            Text("定时停止", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "关闭", 15 to "15分", 30 to "30分", 60 to "60分").forEach { (m, label) ->
                                    DrawerPill(label, sleepTimerMinutes == m, Color(0xFF38BDF8)) { onSleepTimerChange(m) }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            DrawerToggleRow("水平镜像翻转", isMirrored, onMirrorToggle)
                            DrawerToggleRow("自动连播下一集", autoPlayNext, onAutoNextToggle)
                            DrawerToggleRow("单集循环", loopSingle, onLoopToggle)
                            DrawerToggleRow("解码参数 HUD", showStatsHud, onShowStatsToggle)

                            if (trackSummary.isNotBlank()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = trackSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF4ADE80),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        PlayerDrawerTab.SOURCES -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("全网同片换源", style = MaterialTheme.typography.labelLarge, color = accentColor)
                                DrawerPill("重新检索", false, accentColor, onSearchAlternatives)
                            }
                            if (isSearchingAlternatives) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(color = accentColor, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("并发检索备用高速源...", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
                                }
                            } else if (crossSourceMatches.isEmpty()) {
                                Text(
                                    text = "点击右上角「重新检索」，将在全站已启用片源中匹配同名高速节点，保留当前进度无缝切换。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            } else {
                                crossSourceMatches.forEach { match ->
                                    Surface(
                                        onClick = {
                                            onSelectAlternativeSource(match)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.08f),
                                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(match.item.sourceName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                                Text(
                                                    "${match.item.title} · ${(match.similarity * 100).roundToInt()}% · ${match.latencyMs}ms",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF4ADE80),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            DrawerPill("切源", true, accentColor) {
                                                onSelectAlternativeSource(match)
                                                onDismiss()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PlayerDrawerTab.CARRIER -> {
                            Text("内置内核", style = MaterialTheme.typography.labelLarge, color = accentColor)
                            listOf(
                                PlayerCarrierType.EXO_HARDWARE,
                                PlayerCarrierType.EXO_SOFTWARE,
                                PlayerCarrierType.SYSTEM_NATIVE,
                                PlayerCarrierType.WEBVIEW_CARRIER
                            ).forEach { carrier ->
                                val selected = carrier == activeCarrier
                                Surface(
                                    onClick = {
                                        onSelectCarrier(carrier)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(0.9.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .jellyPressPhysics(1.02f, 0.96f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(carrier.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        Text(carrier.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("外部播放器", style = MaterialTheme.typography.labelLarge, color = Color(0xFF38BDF8))
                                DrawerPill("系统选择器", false, Color(0xFF38BDF8)) {
                                    onLaunchExternal(null)
                                    onDismiss()
                                }
                            }

                            externalPlayers.forEach { app ->
                                Surface(
                                    color = Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(app.name, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                            Text(app.supportedFormats, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                        }
                                        if (app.isInstalled) {
                                            LiquidGlassCapsule(
                                                onClick = {
                                                    onLaunchExternal(app)
                                                    onDismiss()
                                                },
                                                shape = CircleShape,
                                                highlighted = true
                                            ) {
                                                Text(
                                                    "投播",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        } else {
                                            LiquidGlassCapsule(
                                                onClick = { onDownloadExternalApp(app) },
                                                shape = CircleShape,
                                                darkGlassOverride = true
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(13.dp), tint = Color.White)
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("获取", style = MaterialTheme.typography.labelSmall, color = Color.White)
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
private fun DrawerPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    LiquidGlassCapsule(
        onClick = onClick,
        shape = CircleShape,
        darkGlassOverride = !selected,
        highlighted = selected
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DrawerToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
