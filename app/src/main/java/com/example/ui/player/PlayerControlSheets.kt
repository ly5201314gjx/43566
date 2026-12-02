package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerCarrierType
import com.example.data.model.CrossSourceMatch
import com.example.data.model.ExternalPlayerApp
import com.example.data.model.PlayLine
import com.example.ui.theme.LocalCineColors
import kotlin.math.roundToInt

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkipIntroOutroSheet(
    initialIntroSec: Int,
    initialOutroSec: Int,
    initialAutoIntro: Boolean,
    initialAutoOutro: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    onSave: (introSec: Int, outroSec: Int, autoIntro: Boolean, autoOutro: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var introSec by remember { mutableIntStateOf(initialIntroSec) }
    var outroSec by remember { mutableIntStateOf(initialOutroSec) }
    var autoIntro by remember { mutableStateOf(initialAutoIntro) }
    var autoOutro by remember { mutableStateOf(initialAutoOutro) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FastForward, contentDescription = null, tint = cineColors.accentPrimary)
                Spacer(Modifier.width(8.dp))
                Text("本片片头 / 片尾精准跳过", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "独立保存至本地数据库，追剧连播每集自动生效",
                style = MaterialTheme.typography.bodySmall,
                color = cineColors.textSecondary
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("自动跳过片头 (${formatDurationMs(introSec * 1000L)})", style = MaterialTheme.typography.titleSmall)
                Switch(checked = autoIntro, onCheckedChange = { autoIntro = it })
            }
            Slider(
                value = introSec.toFloat(),
                onValueChange = { introSec = it.roundToInt() },
                valueRange = 0f..300f,
                colors = SliderDefaults.colors(
                    thumbColor = cineColors.accentPrimary,
                    activeTrackColor = cineColors.accentPrimary
                )
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 45, 90, 120, 150).forEach { sec ->
                    FilterChip(
                        selected = introSec == sec,
                        onClick = { introSec = sec },
                        label = { Text(if (sec == 0) "关闭" else "${sec}秒") }
                    )
                }
                val curSec = (currentPositionMs / 1000L).toInt().coerceIn(0, 300)
                OutlinedButton(
                    onClick = { introSec = curSec; autoIntro = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("设为当前位置 (${curSec}s)", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = cineColors.hairlineBorder)
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("自动跳过片尾 (${formatDurationMs(outroSec * 1000L)})", style = MaterialTheme.typography.titleSmall)
                Switch(checked = autoOutro, onCheckedChange = { autoOutro = it })
            }
            Slider(
                value = outroSec.toFloat(),
                onValueChange = { outroSec = it.roundToInt() },
                valueRange = 0f..300f,
                colors = SliderDefaults.colors(
                    thumbColor = cineColors.accentSecondary,
                    activeTrackColor = cineColors.accentSecondary
                )
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 30, 60, 90, 120).forEach { sec ->
                    FilterChip(
                        selected = outroSec == sec,
                        onClick = { outroSec = sec },
                        label = { Text(if (sec == 0) "关闭" else "剩余${sec}秒") }
                    )
                }
                if (durationMs > currentPositionMs && durationMs > 0L) {
                    val remSec = ((durationMs - currentPositionMs) / 1000L).toInt().coerceIn(5, 300)
                    OutlinedButton(
                        onClick = { outroSec = remSec; autoOutro = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("以当前剩余设为片尾 (${remSec}s)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(introSec, outroSec, autoIntro, autoOutro)
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_skip_config_button")
            ) {
                Text("保存本片片头片尾配置", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerAdvancedSettingsSheet(
    speed: Float,
    aspectRatio: AspectRatioMode,
    picturePreset: CinemaPicturePreset,
    audioBoostPercent: Int,
    loopSingle: Boolean,
    autoPlayNext: Boolean,
    sleepTimerMinutes: Int,
    showStatsHud: Boolean,
    onSpeedChange: (Float) -> Unit,
    onAspectChange: (AspectRatioMode) -> Unit,
    onPicturePresetChange: (CinemaPicturePreset) -> Unit,
    onAudioBoostChange: (Int) -> Unit,
    onLoopChange: (Boolean) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onShowStatsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("播放器专业音画控制", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(14.dp))

            Text("播放倍速", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { s ->
                    FilterChip(
                        selected = speed == s,
                        onClick = { onSpeedChange(s) },
                        label = { Text("${s}x") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("画面比例模式", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AspectRatioMode.entries.forEach { mode ->
                    FilterChip(
                        selected = aspectRatio == mode,
                        onClick = { onAspectChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("电影色彩滤镜", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CinemaPicturePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = picturePreset == preset,
                        onClick = { onPicturePresetChange(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentSecondary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = cineColors.accentPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("声音响度增益", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
                }
                Text(
                    text = "${audioBoostPercent}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (audioBoostPercent > 100) cineColors.accentPrimary else cineColors.textSecondary
                )
            }
            Slider(
                value = audioBoostPercent.toFloat(),
                onValueChange = { onAudioBoostChange((it / 10f).roundToInt() * 10) },
                valueRange = 100f..200f,
                colors = SliderDefaults.colors(
                    thumbColor = cineColors.accentPrimary,
                    activeTrackColor = cineColors.accentPrimary
                )
            )

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = cineColors.accentSecondary)
                Spacer(Modifier.width(6.dp))
                Text("定时停止播放", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "关闭", 15 to "15分钟", 30 to "30分钟", 60 to "60分钟").forEach { (mins, label) ->
                    FilterChip(
                        selected = sleepTimerMinutes == mins,
                        onClick = { onSleepTimerChange(mins) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = cineColors.hairlineBorder)
            Spacer(Modifier.height(8.dp))

            SettingToggleRow("自动连播下一集", autoPlayNext, onAutoNextChange)
            SettingToggleRow("单集循环播放", loopSingle, onLoopChange)
            SettingToggleRow("显示实时解码 / 码率参数面板", showStatsHud, onShowStatsChange)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrackAndSubtitleSheet(
    tracks: PlayerTracksSnapshot,
    externalSubtitleName: String?,
    onSelectVideoTrack: (TrackOption) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onPickLocalSubtitle: () -> Unit,
    onLoadSubtitleUrl: (String) -> Unit,
    onClearExternalSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var subtitleUrlInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = cineColors.accentPrimary)
                Spacer(Modifier.width(8.dp))
                Text("画质轨道 · 音轨 · 外挂字幕", style = MaterialTheme.typography.titleLarge)
            }

            Text("清晰度 / 视频轨道", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tracks.videoQualities.forEach { opt ->
                    FilterChip(
                        selected = opt.isSelected,
                        onClick = { onSelectVideoTrack(opt) },
                        label = { Text(opt.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (tracks.audioTracks.isNotEmpty()) {
                Text("音轨切换", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tracks.audioTracks.forEach { opt ->
                        FilterChip(
                            selected = opt.isSelected,
                            onClick = { onSelectAudioTrack(opt) },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cineColors.accentSecondary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = cineColors.hairlineBorder)

            Text("字幕轨道", style = MaterialTheme.typography.titleSmall, color = cineColors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tracks.subtitleTracks.forEach { opt ->
                    FilterChip(
                        selected = opt.isSelected,
                        onClick = { onSelectSubtitleTrack(opt) },
                        label = { Text(opt.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (!externalSubtitleName.isNullOrBlank()) {
                Surface(
                    color = cineColors.accentPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已挂载外挂字幕：$externalSubtitleName",
                            style = MaterialTheme.typography.labelMedium,
                            color = cineColors.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = onClearExternalSubtitle, shape = RoundedCornerShape(8.dp)) {
                            Text("卸载", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPickLocalSubtitle,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("导入本地字幕文件 (.srt / .vtt / .ass)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = subtitleUrlInput,
                    onValueChange = { subtitleUrlInput = it },
                    placeholder = { Text("粘贴网络字幕地址 (.srt / .vtt)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (subtitleUrlInput.isNotBlank()) {
                            onLoadSubtitleUrl(subtitleUrlInput.trim())
                            subtitleUrlInput = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("加载")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrossSourceRescueSheet(
    title: String,
    isSearching: Boolean,
    matches: List<CrossSourceMatch>,
    onRetrySearch: () -> Unit,
    onSelectMatch: (CrossSourceMatch) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "rescue_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = cineColors.accentPrimary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("全网同片智能换源", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "自动并发匹配「$title」的备用高速片源，保留当前集数与进度",
                                style = MaterialTheme.typography.bodySmall,
                                color = cineColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(onClick = onRetrySearch, shape = RoundedCornerShape(10.dp)) {
                        Text("重搜")
                    }
                }
            }

            if (isSearching) {
                item(key = "rescue_loading") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = cineColors.accentPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("正在并发检索全站片源并计算匹配度...", color = cineColors.textSecondary)
                    }
                }
            } else if (matches.isEmpty()) {
                item(key = "rescue_empty") {
                    Surface(
                        color = cineColors.cardElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "暂未在其他启用片源中匹配到同名影片，可前往「片源」页启用更多 API 或恢复内置片源。",
                            style = MaterialTheme.typography.bodySmall,
                            color = cineColors.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(matches, key = { idx, m -> "alt_${idx}_${m.item.vodKey}" }) { _, match ->
                    Surface(
                        onClick = {
                            onSelectMatch(match)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = cineColors.cardElevated,
                        border = BorderStroke(1.dp, cineColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = match.item.sourceName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cineColors.accentPrimary
                                    )
                                    Surface(
                                        color = cineColors.speedGreen.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${(match.similarity * 100).roundToInt()}% 匹配 · ${match.latencyMs}ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cineColors.speedGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = match.item.title + if (match.item.remarks.isNotBlank()) " · ${match.item.remarks}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cineColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onSelectMatch(match)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary)
                            ) {
                                Text("切换")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarrierAndExternalPlayerSheet(
    activeCarrier: PlayerCarrierType,
    externalPlayers: List<ExternalPlayerApp>,
    onSelectCarrier: (PlayerCarrierType) -> Unit,
    onLaunchExternal: (ExternalPlayerApp?) -> Unit,
    onDownloadExternalApp: (ExternalPlayerApp) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("切换播放器内核 / 外部 APP", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "自由切换内置载体引擎，或一键投送当前片源至第三方专业播放器 APP",
                    style = MaterialTheme.typography.bodySmall,
                    color = cineColors.textSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text("内置载体类引擎", style = MaterialTheme.typography.labelLarge, color = cineColors.accentPrimary)
            }

            val builtInCarriers = listOf(
                PlayerCarrierType.EXO_HARDWARE,
                PlayerCarrierType.EXO_SOFTWARE,
                PlayerCarrierType.SYSTEM_NATIVE,
                PlayerCarrierType.WEBVIEW_CARRIER
            )
            itemsIndexed(builtInCarriers, key = { idx, c -> "c_${idx}_${c.name}" }) { _, carrier ->
                val selected = carrier == activeCarrier
                Surface(
                    onClick = {
                        onSelectCarrier(carrier)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = cineColors.cardElevated,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) cineColors.accentPrimary else cineColors.hairlineBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(carrier.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(carrier.subtitle, style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                        }
                        if (selected) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "当前内核", tint = cineColors.accentPrimary)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("外部 APP 类播放器", style = MaterialTheme.typography.labelLarge, color = cineColors.accentSecondary)
                    OutlinedButton(
                        onClick = {
                            onLaunchExternal(null)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("系统选择器")
                    }
                }
            }

            itemsIndexed(externalPlayers, key = { idx, app -> "ext_${idx}_${app.packageName}" }) { _, app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cineColors.cardElevated,
                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(app.name, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = if (app.isInstalled) cineColors.speedGreen.copy(alpha = 0.2f) else cineColors.hairlineBorder,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (app.isInstalled) "已安装" else "未安装",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (app.isInstalled) cineColors.speedGreen else cineColors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(app.supportedFormats, style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        if (app.isInstalled) {
                            Button(
                                onClick = {
                                    onLaunchExternal(app)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary)
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("播放")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onDownloadExternalApp(app) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("获取")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EpisodeAndLineSheet(
    playLines: List<PlayLine>,
    currentLineIndex: Int,
    currentEpisodeIndex: Int,
    onSelectLineAndEpisode: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var selectedLine by remember(currentLineIndex, playLines.size) {
        mutableIntStateOf(currentLineIndex.coerceIn(0, (playLines.size - 1).coerceAtLeast(0)))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("选集与切换线路", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))

            if (playLines.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(playLines, key = { idx, l -> "el_${idx}_${l.name}" }) { idx, line ->
                        FilterChip(
                            selected = idx == selectedLine,
                            onClick = { selectedLine = idx },
                            label = {
                                val tag = if (line.isDirectStream) "直链" else "嗅探"
                                Text("${line.name} [$tag·${line.episodes.size}]")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cineColors.accentPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            val episodes = playLines.getOrNull(selectedLine)?.episodes.orEmpty()
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    episodes.forEachIndexed { epIdx, ep ->
                        val isCurrent = selectedLine == currentLineIndex && epIdx == currentEpisodeIndex
                        Surface(
                            onClick = {
                                onSelectLineAndEpisode(selectedLine, epIdx)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) cineColors.accentPrimary else cineColors.cardElevated,
                            border = BorderStroke(1.dp, if (isCurrent) cineColors.accentPrimary else cineColors.hairlineBorder)
                        ) {
                            Text(
                                text = ep.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCurrent) Color.White else cineColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
