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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Minimalist iOS-inspired Liquid Glass floating bottom navigation pill.
 * Per design requirement, ONLY this bottom navigation bar uses dynamic liquid glass visuals
 * (translucent refractive capsule, specular rim highlight, and spring-gliding liquid lens pill).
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
    val capsuleShape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (cineColors.isMinimal) 16.dp else 22.dp,
                    shape = capsuleShape,
                    ambientColor = if (cineColors.isMinimal) Color(0x2A000000) else Color(0x99000000),
                    spotColor = if (cineColors.isAnime) cineColors.accentPrimary.copy(alpha = 0.35f) else Color(0x88000000)
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            cineColors.glassBaseColor.copy(alpha = 0.88f),
                            cineColors.glassBaseColor.copy(alpha = 0.74f)
                        )
                    )
                )
                .drawBehind {
                    // Subtle internal liquid glass top sheen refraction
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isMinimal) 0.55f else 0.14f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.52f
                        ),
                        cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx())
                    )
                }
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            cineColors.glassRimTopLeft,
                            Color.White.copy(alpha = if (cineColors.isMinimal) 0.45f else 0.12f),
                            cineColors.glassRimBottomRight
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 240f)
                    ),
                    shape = capsuleShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val lensOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "liquid_glass_lens_offset"
            )

            // Gliding refractive liquid glass lens capsule behind active tab
            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cineColors.glassLensFill.copy(alpha = 0.95f),
                                cineColors.glassLensFill.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (cineColors.isMinimal) 0.85f else 0.36f),
                                cineColors.glassLensBorder
                            )
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == currentTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = 0.65f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "tab_icon_scale"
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
                            .clip(RoundedCornerShape(26.dp))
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
                                .size(22.dp)
                                .scale(iconScale)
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
