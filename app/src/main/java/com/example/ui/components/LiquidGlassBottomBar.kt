package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCineColors
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "影院", Icons.Filled.Movie, Icons.Outlined.Movie, "nav_tab_home"),
    EXPLORE("explore", "发现", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_tab_explore"),
    SOURCES("sources", "片源", Icons.Filled.CloudQueue, Icons.Outlined.CloudQueue, "nav_tab_sources"),
    HUB("hub", "我的", Icons.Filled.Person, Icons.Outlined.Person, "nav_tab_hub")
}

/**
 * True Interactive Draggable Elastic Liquid Glass Bottom Navigation Bar (120Hz GPU-accelerated).
 *
 * Interaction physics:
 * 1. Press & HOLD any tab and DRAG left or right smoothly across the entire bar.
 * 2. The refractive Liquid Glass droplet tracks your finger 1:1 in real time, physically
 *    stretching along motion velocity & squishing elastically like real liquid jelly!
 * 3. Crossing each tab fires native Android haptic feedback & elevates the hovered icon.
 * 4. Releasing snaps the droplet into the target tab with an underdamped jelly spring rebound.
 * 5. Single tapping any tab also triggers an instant elastic liquid glide.
 */
@Composable
fun LiquidGlassBottomBar(
    currentTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tabs = MainNavTab.entries
    val count = tabs.size
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)

    var innerWidthPx by remember { mutableIntStateOf(1) }
    var isTouching by remember { mutableStateOf(false) }
    var velocityStretch by remember { mutableFloatStateOf(0f) }
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }

    // Sync droplet when tab changes externally (e.g., Search button -> Explore)
    LaunchedEffect(selectedIndex, isTouching) {
        if (!isTouching) {
            lensPosition.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.54f, stiffness = 380f)
            )
        }
    }

    // Whole-bar subtle elastic breathing when held/dragged
    val barScale by animateFloatAsState(
        targetValue = if (isTouching) 1.022f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 440f),
        label = "liquid_bar_scale"
    )

    // Elastic jelly droplet squash & stretch (stretches horizontally with drag velocity)
    val lensScaleX by animateFloatAsState(
        targetValue = if (isTouching) 1.09f + velocityStretch else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 420f),
        label = "liquid_lens_scale_x"
    )
    val lensScaleY by animateFloatAsState(
        targetValue = if (isTouching) 1.07f - velocityStretch * 0.42f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 420f),
        label = "liquid_lens_scale_y"
    )

    val capsuleShape = RoundedCornerShape(34.dp)
    val dropletShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .graphicsLayer {
                    scaleX = barScale
                    scaleY = barScale
                }
                .shadow(
                    elevation = if (cineColors.isDark) 28.dp else 18.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (cineColors.isDark) 0.72f else 0.18f),
                    spotColor = cineColors.accentPrimary.copy(alpha = if (cineColors.isAnime) 0.36f else 0.20f)
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(cineColors.glassFillTop, cineColors.glassFillBottom)
                    )
                )
                .drawBehind {
                    // Optical refractive top curve caustic highlight
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isDark) 0.22f else 0.76f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.50f
                        ),
                        cornerRadius = CornerRadius(34.dp.toPx(), 34.dp.toPx())
                    )
                }
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            cineColors.glassSpecularRimStart,
                            Color.White.copy(alpha = if (cineColors.isDark) 0.18f else 0.55f),
                            cineColors.glassSpecularRimEnd
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(920f, 240f)
                    ),
                    shape = capsuleShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .onSizeChanged { innerWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(count) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isTouching = true
                        val tabPx = innerWidthPx.toFloat() / count
                        val downIdx = (down.position.x / tabPx).toInt().coerceIn(0, count - 1)
                        var targetIdx = downIdx
                        lastHapticTab = downIdx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        // Immediately glide droplet under finger with elastic stretch
                        scope.launch {
                            lensPosition.animateTo(
                                targetValue = downIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f)
                            )
                        }

                        var dragged = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            val dx = change.positionChange().x
                            if (abs(dx) > 1.2f) {
                                dragged = true
                                change.consume()
                                // Elastic over-drag resistance at left/right capsule walls
                                val rawIndex = (change.position.x / tabPx) - 0.5f
                                val clamped = when {
                                    rawIndex < 0f -> rawIndex * 0.18f
                                    rawIndex > (count - 1).toFloat() -> (count - 1) + (rawIndex - (count - 1)) * 0.18f
                                    else -> rawIndex
                                }
                                velocityStretch = (abs(dx) * 0.0085f).coerceIn(0f, 0.24f)
                                scope.launch { lensPosition.snapTo(clamped) }

                                val hovered = rawIndex.roundToInt().coerceIn(0, count - 1)
                                if (hovered != lastHapticTab) {
                                    lastHapticTab = hovered
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tabs[hovered])
                                }
                                targetIdx = hovered
                            }
                        }

                        // Release -> elastic jelly spring settle!
                        isTouching = false
                        velocityStretch = 0f
                        if (!dragged) {
                            onSelectTab(tabs[downIdx])
                            targetIdx = downIdx
                        } else {
                            onSelectTab(tabs[targetIdx])
                        }
                        scope.launch {
                            lensPosition.animateTo(
                                targetValue = targetIdx.toFloat(),
                                animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f)
                            )
                        }
                    }
                }
        ) {
            val tabWidthDp = maxWidth / count
            val tabWidthPx = with(LocalDensity.current) { tabWidthDp.toPx() }

            // Interactive Elastic Liquid Glass Droplet Lens (Pure GPU Transform = 120Hz!)
            Box(
                modifier = Modifier
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = lensPosition.value * tabWidthPx
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                    }
                    .clip(dropletShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cineColors.glassLensTop.copy(alpha = if (isTouching) 1f else 0.92f),
                                cineColors.glassLensBottom.copy(alpha = if (isTouching) 0.9f else 0.72f)
                            )
                        )
                    )
                    .drawBehind {
                        // Internal curved glass refraction crescent inside the movable droplet
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isTouching) 0.48f else 0.30f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.46f
                            ),
                            cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                        )
                    }
                    .border(
                        width = if (isTouching) 1.35.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isDark) 0.56f else 0.96f),
                                cineColors.glassLensRim
                            )
                        ),
                        shape = dropletShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, tab ->
                    // Continuous optical proximity to the gliding liquid droplet!
                    val proximity = (1f - abs(lensPosition.value - idx)).coerceIn(0f, 1f)
                    val isUnderLens = proximity > 0.5f
                    val iconScale = 0.94f + (proximity * 0.20f)
                    val iconLiftPx = -proximity * 4.5f
                    val tint = if (isUnderLens) cineColors.glassActiveTint else cineColors.glassInactiveTint

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isUnderLens) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    translationY = iconLiftPx
                                }
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isUnderLens) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
