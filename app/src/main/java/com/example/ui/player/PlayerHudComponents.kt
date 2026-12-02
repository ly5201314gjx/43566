package com.example.ui.player

import android.content.Context
import android.os.BatteryManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class GestureHudType { BRIGHTNESS, VOLUME, SEEK, INFO }

data class GestureHudState(
    val type: GestureHudType,
    val label: String,
    val progress: Float? = null // 0f..1f for brightness/volume bar
)

/**
 * Precision Cinema Timeline Scrubber (Infuse / Apple TV style).
 * Renders buffered track, active accent progress, golden Intro/Outro skip markers,
 * A-B loop range highlight, and expands smoothly on drag with a live timestamp bubble.
 */
@Composable
fun CinemaTimelineScrubber(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    introSec: Int,
    outroSec: Int,
    abLoopStartMs: Long?,
    abLoopEndMs: Long?,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var barWidthPx by remember { mutableIntStateOf(1) }

    val activeFraction = if (isDragging) {
        dragFraction.coerceIn(0f, 1f)
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 7.dp else 3.5.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "scrubber_height"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 8.5.dp else 5.5.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "scrubber_thumb"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (isDragging) {
            val previewMs = (dragFraction * safeDuration).toLong()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "${formatDurationMs(previewMs)}  /  ${formatDurationMs(durationMs)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                        onSeekTo((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeekTo((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                val trackPx = trackHeight.toPx()
                val cy = size.height / 2f
                val corner = CornerRadius(trackPx / 2f, trackPx / 2f)

                // Base unplayed track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(0f, cy - trackPx / 2f),
                    size = Size(size.width, trackPx),
                    cornerRadius = corner
                )

                // Buffered track
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.42f),
                    topLeft = Offset(0f, cy - trackPx / 2f),
                    size = Size(size.width * bufferedFraction, trackPx),
                    cornerRadius = corner
                )

                // A-B Loop Range Highlight
                if (abLoopStartMs != null && abLoopEndMs != null && abLoopEndMs > abLoopStartMs && durationMs > 0L) {
                    val startX = (abLoopStartMs.toFloat() / safeDuration) * size.width
                    val endX = (abLoopEndMs.toFloat() / safeDuration) * size.width
                    drawRoundRect(
                        color = Color(0xFF00D4FF).copy(alpha = 0.72f),
                        topLeft = Offset(startX, cy - trackPx / 2f),
                        size = Size((endX - startX).coerceAtLeast(4f), trackPx),
                        cornerRadius = corner
                    )
                }

                // Active played progress
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(0f, cy - trackPx / 2f),
                    size = Size(size.width * activeFraction, trackPx),
                    cornerRadius = corner
                )

                // Golden Intro marker on timeline
                if (introSec > 0 && durationMs > introSec * 1000L) {
                    val introX = ((introSec * 1000f) / safeDuration) * size.width
                    drawCircle(
                        color = Color(0xFFFFC837),
                        radius = (trackPx * 0.72f).coerceAtLeast(3.dp.toPx()),
                        center = Offset(introX, cy)
                    )
                }

                // Cyan Outro marker on timeline
                if (outroSec > 0 && durationMs > outroSec * 1000L) {
                    val outroX = ((durationMs - outroSec * 1000f) / safeDuration) * size.width
                    drawCircle(
                        color = Color(0xFF38BDF8),
                        radius = (trackPx * 0.72f).coerceAtLeast(3.dp.toPx()),
                        center = Offset(outroX, cy)
                    )
                }

                // Glowing thumb indicator
                val thumbX = (size.width * activeFraction).coerceIn(0f, size.width)
                drawCircle(
                    color = accentColor.copy(alpha = 0.34f),
                    radius = thumbRadius.toPx() * 1.55f,
                    center = Offset(thumbX, cy)
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius.toPx(),
                    center = Offset(thumbX, cy)
                )
            }
        }
    }
}

/**
 * Refined iOS-style Brightness / Volume / Seek HUD Meter Capsule.
 */
@Composable
fun GestureMeterOverlay(
    hud: GestureHudState,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xD90E0E13),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.2f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (hud.type) {
                GestureHudType.BRIGHTNESS -> Icon(
                    imageVector = Icons.Filled.BrightnessHigh,
                    contentDescription = "亮度",
                    tint = Color(0xFFFFD166),
                    modifier = Modifier.size(20.dp)
                )
                GestureHudType.VOLUME -> Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "音量",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(20.dp)
                )
                GestureHudType.SEEK -> Icon(
                    imageVector = Icons.Filled.FastForward,
                    contentDescription = "定位",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                GestureHudType.INFO -> Unit
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = hud.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (hud.progress != null) {
                    Box(
                        modifier = Modifier
                            .width(116.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.progress.coerceIn(0f, 1f))
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when (hud.type) {
                                        GestureHudType.BRIGHTNESS -> Color(0xFFFFD166)
                                        GestureHudType.VOLUME -> Color(0xFF38BDF8)
                                        else -> accentColor
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Top-center cinema ribbon while long-pressing for 2.0x / 3.0x speed boost.
 */
@Composable
fun LongPressSpeedRibbon(
    speed: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xDD101016),
        shape = CircleShape,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.78f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Filled.FastForward, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
            Text(
                text = "››› ${speed}x 极速快进中",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

/**
 * Netflix-style manual Skip Intro floating action pill when inside the intro window.
 */
@Composable
fun NetflixSkipIntroPill(
    introSec: Int,
    onSkipNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onSkipNow,
        color = Color(0xE6FFFFFF),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.White),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "跳过片头 (${formatDurationMs(introSec * 1000L)})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF0A0A0E)
            )
            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color(0xFF0A0A0E), modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Sleek Auto-Skip Outro countdown prompt with instant Next Episode or Cancel.
 */
@Composable
fun OutroNextEpisodeCard(
    secondsLeft: Int,
    nextEpisodeName: String,
    accentColor: Color,
    onNextNow: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xE6101016),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "${secondsLeft}s 后跳过片尾连播",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Text(
                    text = nextEpisodeName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            Surface(
                onClick = onNextNow,
                color = accentColor,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "下一集",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            TextButton(onClick = onCancel) {
                Text("取消", color = Color.White.copy(alpha = 0.76f), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/**
 * Fullscreen live Clock + Battery status pill (Infuse / Bilibili cinema standard).
 */
@Composable
fun FullscreenClockBatteryPill(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var timeText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(100) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        while (true) {
            timeText = fmt.format(Date())
            batteryPct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
            delay(15_000L)
        }
    }

    Surface(
        color = Color.Black.copy(alpha = 0.45f),
        shape = CircleShape,
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
            Icon(
                imageVector = Icons.Filled.BatteryStd,
                contentDescription = "电量",
                tint = if (batteryPct <= 20) Color(0xFFEF4444) else Color(0xFF4ADE80),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$batteryPct%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}
