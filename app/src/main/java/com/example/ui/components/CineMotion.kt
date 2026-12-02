package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCineColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 120Hz GPU-accelerated Elastic Jelly Press Physics (液态果冻按压弹性形变).
 * Pressing slightly squishes horizontally & compresses vertically, then rebounds elastically.
 */
fun Modifier.jellyPressPhysics(
    squashX: Float = 1.035f,
    squashY: Float = 0.945f
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scaleX by animateFloatAsState(
        targetValue = if (pressed) squashX else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 540f),
        label = "jelly_scale_x"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed) squashY else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 540f),
        label = "jelly_scale_y"
    )
    this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pressed = false
                }
            }
        }
}

/**
 * Tactile spring compression for posters & cards (zero layout pass, pure GPU transform).
 */
fun Modifier.tactilePressScale(pressedScale: Float = 0.965f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f),
        label = "tactile_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pressed = false
                }
            }
        }
}

/**
 * Reusable Elastic Liquid Glass Capsule / Pill Surface usable across headers, player HUD, & controls.
 */
@Composable
fun LiquidGlassCapsule(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    cornerRadiusDp: Dp = 24.dp,
    darkGlassOverride: Boolean = false,
    highlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val cineColors = LocalCineColors.current
    val useDarkGlass = darkGlassOverride || cineColors.isDark
    val fillTop = when {
        highlighted -> cineColors.accentPrimary.copy(alpha = 0.92f)
        darkGlassOverride -> Color(0xBD181822)
        else -> cineColors.glassFillTop
    }
    val fillBottom = when {
        highlighted -> cineColors.accentPrimary.copy(alpha = 0.78f)
        darkGlassOverride -> Color(0x9E0B0B10)
        else -> cineColors.glassFillBottom
    }
    val rimStart = when {
        highlighted -> Color.White.copy(alpha = 0.55f)
        darkGlassOverride -> Color.White.copy(alpha = 0.38f)
        else -> cineColors.glassSpecularRimStart
    }
    val rimEnd = when {
        highlighted -> cineColors.accentPrimary
        darkGlassOverride -> Color.White.copy(alpha = 0.14f)
        else -> cineColors.glassSpecularRimEnd
    }

    val interactiveMod = if (onClick != null) {
        Modifier
            .jellyPressPhysics()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(interactiveMod)
            .shadow(
                elevation = if (useDarkGlass) 10.dp else 5.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (useDarkGlass) 0.30f else 0.08f),
                spotColor = if (highlighted) cineColors.accentPrimary.copy(alpha = 0.28f) else Color.Black.copy(alpha = if (useDarkGlass) 0.26f else 0.10f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
            .drawBehind {
                // Optical curved top specular caustic sheen
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (useDarkGlass) 0.18f else 0.72f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.50f
                    ),
                    cornerRadius = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())
                )
            }
            .border(
                width = if (useDarkGlass) 0.9.dp else 0.8.dp,
                brush = Brush.linearGradient(
                    colors = listOf(rimStart, Color.White.copy(alpha = if (useDarkGlass) 0.16f else 0.45f), rimEnd),
                    start = Offset(0f, 0f),
                    end = Offset(400f, 160f)
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun LiquidGlassOrb(
    onClick: () -> Unit,
    size: Dp = 44.dp,
    darkGlassOverride: Boolean = false,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassCapsule(
        onClick = onClick,
        shape = CircleShape,
        cornerRadiusDp = size / 2,
        darkGlassOverride = darkGlassOverride,
        highlighted = highlighted,
        modifier = modifier.size(size),
        content = content
    )
}

/**
 * 120Hz Hardware-Accelerated 3D Y-Axis Perspective Flip Card.
 */
@Composable
fun FlipCard3D(
    flipped: Boolean,
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
        label = "flip_card_3d_rotation"
    )
    val density = LocalDensity.current.density

    Box(
        modifier = modifier.graphicsLayer {
            rotationY = rotation
            cameraDistance = 15f * density
        }
    ) {
        if (rotation <= 90f) {
            front()
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                back()
            }
        }
    }
}

/**
 * Draggable Elastic Liquid Glass Segmented Control (press & slide smoothly at 120Hz!).
 */
@Composable
fun CineSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val count = items.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }
    val thumbProgress = remember { Animatable(safeIndex.toFloat()) }
    var lastHapticIdx by remember { mutableIntStateOf(safeIndex) }

    LaunchedEffect(safeIndex, isDragging) {
        if (!isDragging) {
            thumbProgress.animateTo(
                targetValue = safeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f)
            )
        }
    }

    val jellyScaleX by animateFloatAsState(
        targetValue = if (isDragging) 1.05f + dragVelocityStretch else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 460f),
        label = "seg_jelly_x"
    )
    val jellyScaleY by animateFloatAsState(
        targetValue = if (isDragging) 0.92f - dragVelocityStretch * 0.25f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 460f),
        label = "seg_jelly_y"
    )

    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(outerShape)
            .background(Brush.verticalGradient(listOf(cineColors.glassFillTop, cineColors.glassFillBottom)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(cineColors.glassSpecularRimStart, cineColors.glassSpecularRimEnd)),
                shape = outerShape
            )
            .padding(4.dp)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(count) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    val segPx = trackWidthPx.toFloat() / count
                    val initialTarget = ((down.position.x / segPx).toInt()).coerceIn(0, count - 1)
                    scope.launch {
                        thumbProgress.animateTo(
                            initialTarget.toFloat(),
                            spring(dampingRatio = 0.65f, stiffness = 500f)
                        )
                    }
                    lastHapticIdx = initialTarget
                    var currentIdx = initialTarget

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        val dx = change.positionChange().x
                        if (abs(dx) > 0.5f) {
                            change.consume()
                            val newProg = (change.position.x / segPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                            dragVelocityStretch = (abs(dx) * 0.006f).coerceIn(0f, 0.14f)
                            scope.launch { thumbProgress.snapTo(newProg) }
                            val hovered = newProg.roundToInt().coerceIn(0, count - 1)
                            if (hovered != lastHapticIdx) {
                                lastHapticIdx = hovered
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            currentIdx = hovered
                        }
                    }

                    isDragging = false
                    dragVelocityStretch = 0f
                    onSelect(currentIdx)
                    scope.launch {
                        thumbProgress.animateTo(
                            currentIdx.toFloat(),
                            spring(dampingRatio = 0.54f, stiffness = 400f)
                        )
                    }
                }
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segWidthDp = maxWidth / count
            val segWidthPx = with(LocalDensity.current) { segWidthDp.toPx() }

            // Elastic Liquid Glass sliding thumb
            Box(
                modifier = Modifier
                    .width(segWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = thumbProgress.value * segWidthPx
                        scaleX = jellyScaleX
                        scaleY = jellyScaleY
                    }
                    .clip(innerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                cineColors.glassLensTop.copy(alpha = 0.95f),
                                cineColors.glassLensBottom.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.65f), cineColors.glassLensRim)
                        ),
                        shape = innerShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                items.forEachIndexed { idx, label ->
                    val distance = abs(thumbProgress.value - idx).coerceIn(0f, 1f)
                    val activeRatio = 1f - distance
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (activeRatio > 0.5f) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (activeRatio > 0.5f) cineColors.glassActiveTint else cineColors.glassInactiveTint
                        )
                    }
                }
            }
        }
    }
}

/**
 * Authentic Theme-Specific Atmospheric Canvas Backdrop:
 * - Anime mode draws subtle cel-shaded halftone micro-dots, diagonal speedline rays & crisp four-point stars
 * - Netflix mode draws deep cinema crimson velvet radial vignette
 * - Minimal mode draws serene warm Nordic travertine ambient light
 */
@Composable
fun ThemeAtmosphereCanvas(modifier: Modifier = Modifier) {
    val cineColors = LocalCineColors.current

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = cineColors.canvas)

        // Upper atmospheric glow
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to cineColors.canvasAmbientTop,
                0.38f to cineColors.canvas,
                1.0f to cineColors.canvas
            )
        )

        if (cineColors.isAnime) {
            // Airy sunlit sky-cyan diagonal rays across top bright canvas
            val beamColor = cineColors.accentSecondary.copy(alpha = 0.08f)
            for (i in 0..4) {
                val startX = size.width * (0.16f * i + 0.05f)
                val path = Path().apply {
                    moveTo(startX, 0f)
                    lineTo(startX + 38.dp.toPx(), 0f)
                    lineTo(startX - 78.dp.toPx(), size.height * 0.28f)
                    lineTo(startX - 116.dp.toPx(), size.height * 0.28f)
                    close()
                }
                drawPath(path, color = beamColor)
            }

            // Delicate sakura-pink manga halftone micro-dot accent in top-right corner
            val dotColor = cineColors.accentPrimary.copy(alpha = 0.12f)
            val step = 14.dp.toPx()
            for (row in 0..6) {
                for (col in 0..6) {
                    val radius = (3.0f - (row + col) * 0.24f).coerceAtLeast(0.5f).dp.toPx() * 0.55f
                    if (radius > 0.7f) {
                        drawCircle(
                            color = dotColor,
                            radius = radius,
                            center = Offset(size.width - col * step - 16.dp.toPx(), row * step + 34.dp.toPx())
                        )
                    }
                }
            }

            // Crisp 4-point starlight sparkles
            drawFourPointStar(
                center = Offset(size.width * 0.87f, 88.dp.toPx()),
                radius = 8.dp.toPx(),
                color = cineColors.scoreAccent.copy(alpha = 0.60f)
            )
            drawFourPointStar(
                center = Offset(size.width * 0.13f, 118.dp.toPx()),
                radius = 5.5.dp.toPx(),
                color = cineColors.accentSecondary.copy(alpha = 0.50f)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.22f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path, color = color)
}
