package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCineColors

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
 * Refined iOS 26 Minimalist Liquid Glass Floating Bottom Bar.
 * Exclusively uses dynamic translucent refraction & spring-gliding liquid crystal lens;
 * all other screens & cards stay crisp and static without glass bloat.
 */
@Composable
fun LiquidGlassBottomBar(
    currentTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val tabs = MainNavTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(34.dp)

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
                .height(64.dp)
                .shadow(
                    elevation = if (cineColors.isDark) 26.dp else 18.dp,
                    shape = capsuleShape,
                    ambientColor = if (cineColors.isDark) Color(0xAA000000) else Color(0x28000000),
                    spotColor = if (cineColors.isAnime) cineColors.accentPrimary.copy(alpha = 0.25f) else Color(0x44000000)
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(cineColors.glassBaseTop, cineColors.glassBaseBottom)
                    )
                )
                .drawBehind {
                    // Subtle optical caustic specular highlight across top curve of glass pill
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isDark) 0.16f else 0.72f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f
                        ),
                        cornerRadius = CornerRadius(34.dp.toPx(), 34.dp.toPx())
                    )
                }
                .border(
                    width = 1.15.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            cineColors.glassRimTopLeft,
                            Color.White.copy(alpha = if (cineColors.isDark) 0.14f else 0.52f),
                            cineColors.glassRimBottomRight
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 220f)
                    ),
                    shape = capsuleShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val lensOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "liquid_glass_lens_offset"
            )

            // Gliding refractive liquid crystal lens droplet
            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(cineColors.glassLensTop, cineColors.glassLensBottom)
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isDark) 0.34f else 0.92f),
                                cineColors.glassLensBorder
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == currentTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.1f else 0.95f,
                        animationSpec = spring(
                            dampingRatio = 0.6f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "tab_icon_scale"
                    )
                    val iconLift by animateDpAsState(
                        targetValue = if (isSelected) (-1).dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                        label = "tab_icon_lift"
                    )
                    val contentColor = if (isSelected) {
                        cineColors.glassActiveContent
                    } else {
                        cineColors.glassInactiveContent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = cineColors.accentPrimary)
                            ) { onSelectTab(tab) }
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .offset(y = iconLift)
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}
