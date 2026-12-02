package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeStyle
import com.example.ui.theme.AnimeCanvas
import com.example.ui.theme.AnimeCard
import com.example.ui.theme.AnimeSakura
import com.example.ui.theme.AnimeSkyCyan
import com.example.ui.theme.AnimeStarGold
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.MinimalBronze
import com.example.ui.theme.MinimalCanvas
import com.example.ui.theme.MinimalCard
import com.example.ui.theme.MinimalSlateTeal
import com.example.ui.theme.NetflixCanvas
import com.example.ui.theme.NetflixCard
import com.example.ui.theme.NetflixChampagne
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.cardShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSwitcherBottomSheet(
    currentTheme: AppThemeStyle,
    onSelectTheme: (AppThemeStyle) -> Unit,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = cineColors.accentPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "视觉主题",
                    style = MaterialTheme.typography.titleLarge,
                    color = cineColors.textPrimary
                )
            }
            Spacer(Modifier.height(16.dp))

            AppThemeStyle.entries.forEach { style ->
                ThemePreviewOptionCard(
                    style = style,
                    isSelected = style == currentTheme,
                    onClick = {
                        onSelectTheme(style)
                        onDismiss()
                    }
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Miniature architecture preview showing each theme's genuine visual geometry & palette.
 */
@Composable
fun ThemePreviewOptionCard(
    style: AppThemeStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val (bg, card, accent1, accent2, accent3) = when (style) {
        AppThemeStyle.NETFLIX_CINEMA -> Quintuple(NetflixCanvas, NetflixCard, NetflixCrimson, NetflixChampagne, NetflixCrimson)
        AppThemeStyle.ANIME_VIBRANT -> Quintuple(AnimeCanvas, AnimeCard, AnimeSakura, AnimeSkyCyan, AnimeStarGold)
        AppThemeStyle.ULTRA_MINIMAL -> Quintuple(MinimalCanvas, MinimalCard, MinimalSlateTeal, MinimalBronze, MinimalSlateTeal)
    }

    val isAnimeOption = style == AppThemeStyle.ANIME_VIBRANT
    val miniCardShape = if (isAnimeOption) {
        CutCornerShape(topStart = 7.dp, bottomEnd = 7.dp, topEnd = 2.dp, bottomStart = 2.dp)
    } else {
        RoundedCornerShape(6.dp)
    }

    Surface(
        onClick = onClick,
        shape = cineColors.cardShape(18.dp),
        color = cineColors.cardElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else cineColors.borderWidth,
            color = if (isSelected) cineColors.accentPrimary else cineColors.hairlineBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .jellyPressPhysics(1.02f, 0.96f)
            .testTag("theme_option_${style.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Miniature live phone UI preview
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .height(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(1.dp, accent1.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(5.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Mini hero banner (soft sky cel-shadow for bright Anime)
                    Box(modifier = Modifier.fillMaxWidth().height(30.dp)) {
                        if (isAnimeOption) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .offset(x = 2.dp, y = 2.dp)
                                    .clip(miniCardShape)
                                    .background(Color(0xFFCBD8FF))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(miniCardShape)
                                .background(accent1)
                        )
                    }
                    // Mini dual cards
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(miniCardShape)
                                .background(card)
                                .border(0.8.dp, accent2.copy(alpha = 0.65f), miniCardShape)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(miniCardShape)
                                .background(if (isAnimeOption) accent2.copy(alpha = 0.22f) else card)
                                .border(0.6.dp, accent1.copy(alpha = 0.35f), miniCardShape)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    // Mini liquid glass pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(card.copy(alpha = 0.92f))
                            .border(0.8.dp, accent1.copy(alpha = 0.6f), CircleShape)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cineColors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cineColors.textSecondary
                )
                Spacer(Modifier.height(7.dp))
                // Pure color swatch dots
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(bg, card, accent1, accent2, accent3).distinct().forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(0.8.dp, cineColors.hairlineBorder, CircleShape)
                        )
                    }
                }
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "已选中",
                    tint = cineColors.accentPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
