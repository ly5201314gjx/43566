package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerCarrierType
import com.example.data.model.ExternalPlayerApp
import com.example.data.model.PlayLine
import kotlin.math.roundToInt

enum class PlayerDrawerTab(val title: String) {
    EPISODES("选集线路"),
    SKIP_AB("片头尾/AB"),
    PRO_SETTINGS("倍速/画面"),
    CARRIER("内核/外播")
}

/**
 * Fullscreen Landscape Slide-Over Cinema Side Drawer (Infuse / Bilibili pro standard).
 * Slides smoothly over the right 340dp edge without breaking immersive fullscreen.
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
    isMirrored: Boolean,
    loopSingle: Boolean,
    autoPlayNext: Boolean,
    sleepTimerMinutes: Int,
    showStatsHud: Boolean,
    activeCarrier: PlayerCarrierType,
    externalPlayers: List<ExternalPlayerApp>,
    trackSummary: String,
    onSelectLineEpisode: (Int, Int) -> Unit,
    onSaveSkip: (Int, Int, Boolean, Boolean) -> Unit,
    onSetAbStart: () -> Unit,
    onSetAbEnd: () -> Unit,
    onClearAbLoop: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAspectChange: (AspectRatioMode) -> Unit,
    onMirrorToggle: (Boolean) -> Unit,
    onLoopToggle: (Boolean) -> Unit,
    onAutoNextToggle: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onShowStatsToggle: (Boolean) -> Unit,
    onSelectCarrier: (PlayerCarrierType) -> Unit,
    onLaunchExternal: (ExternalPlayerApp?) -> Unit,
    onDownloadExternalApp: (ExternalPlayerApp) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var reverseOrder by remember { mutableStateOf(false) }
    var selectedLine by remember(currentLineIndex) { mutableIntStateOf(currentLineIndex) }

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
        Surface(
            color = Color(0xF00D0D12),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(346.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Drawer Header + Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "影院专业控制中心",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭面板", tint = Color.White.copy(alpha = 0.8f))
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerDrawerTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) accentColor else Color.White.copy(alpha = 0.1f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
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
                                    itemsIndexed(playLines) { idx, line ->
                                        FilterChip(
                                            selected = idx == selectedLine,
                                            onClick = { selectedLine = idx },
                                            label = { Text(line.name, color = Color.White) },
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
                                Text("共 ${eps.size} 集", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
                                Surface(
                                    onClick = { reverseOrder = !reverseOrder },
                                    color = Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                                    Surface(
                                        onClick = {
                                            onSelectLineEpisode(selectedLine, epIdx)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCurrent) accentColor else Color.White.copy(alpha = 0.1f),
                                        border = BorderStroke(0.8.dp, if (isCurrent) accentColor else Color.White.copy(alpha = 0.15f))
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

                            DrawerToggleRow("自动跳过片头 (${formatDurationMs(localIntro * 1000L)})", localAutoIntro) {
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
                                DrawerPill("标记当前(${curSec}s)", false, accentColor) {
                                    localIntro = curSec
                                    localAutoIntro = true
                                    onSaveSkip(localIntro, localOutro, localAutoIntro, localAutoOutro)
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                            DrawerToggleRow("自动跳过片尾 (${formatDurationMs(localOutro * 1000L)})", localAutoOutro) {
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

                            // A-B Loop Repeat Controls
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Repeat, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("A-B 片段复读循环", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Text(
                                text = when {
                                    abStartMs != null && abEndMs != null ->
                                        "循环区间：${formatDurationMs(abStartMs)} → ${formatDurationMs(abEndMs)}"
                                    abStartMs != null ->
                                        "已定起点 A：${formatDurationMs(abStartMs)}，请设定终点 B"
                                    else -> "未开启 · 适合精彩打斗/外语台词精听复读"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DrawerPill("设起点 A", abStartMs != null, Color(0xFF38BDF8), onSetAbStart)
                                DrawerPill("设终点 B", abEndMs != null, Color(0xFF38BDF8), onSetAbEnd)
                                if (abStartMs != null || abEndMs != null) {
                                    DrawerPill("清除", false, Color(0xFFEF4444), onClearAbLoop)
                                }
                            }
                        }

                        PlayerDrawerTab.PRO_SETTINGS -> {
                            Text("播放倍速", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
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

                            Text("定时停止", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "关闭", 15 to "15分", 30 to "30分", 60 to "60分").forEach { (m, label) ->
                                    DrawerPill(label, sleepTimerMinutes == m, Color(0xFF38BDF8)) { onSleepTimerChange(m) }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            DrawerToggleRow("画面水平镜像翻转", isMirrored, onMirrorToggle)
                            DrawerToggleRow("自动连播下一集", autoPlayNext, onAutoNextToggle)
                            DrawerToggleRow("单集循环播放", loopSingle, onLoopToggle)
                            DrawerToggleRow("实时解码参数 HUD", showStatsHud, onShowStatsToggle)

                            if (trackSummary.isNotBlank()) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.07f),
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

                        PlayerDrawerTab.CARRIER -> {
                            Text("内置播放载体内核", style = MaterialTheme.typography.labelLarge, color = accentColor)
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
                                    color = if (selected) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(0.9.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier.fillMaxWidth()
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
                                Text("外部 APP 播放器", style = MaterialTheme.typography.labelLarge, color = Color(0xFF38BDF8))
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
                                            Button(
                                                onClick = {
                                                    onLaunchExternal(app)
                                                    onDismiss()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text("投播", style = MaterialTheme.typography.labelSmall)
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { onDownloadExternalApp(app) },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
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

@Composable
private fun DrawerPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) accent else Color.White.copy(alpha = 0.1f),
        border = BorderStroke(0.75.dp, if (selected) accent else Color.White.copy(alpha = 0.16f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
