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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ui.theme.AnimeMangoGold
import com.example.ui.theme.AnimeSakuraRed
import com.example.ui.theme.AnimeSkyBlue
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.MinimalCanvas
import com.example.ui.theme.MinimalCard
import com.example.ui.theme.MinimalObsidian
import com.example.ui.theme.MinimalPrecisionBlue
import com.example.ui.theme.NetflixCanvas
import com.example.ui.theme.NetflixCard
import com.example.ui.theme.NetflixCrimson
import com.example.ui.theme.NetflixDolbyGold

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
                    text = "切换影院视觉主题",
                    style = MaterialTheme.typography.titleLarge,
                    color = cineColors.textPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "三套独立色相、圆角几何与版面层次，底部栏始终保留液态玻璃胶囊",
                style = MaterialTheme.typography.bodySmall,
                color = cineColors.textSecondary
            )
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
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

/**
 * Rich visual Theme Option Card with an authentic miniature phone UI preview.
 */
@Composable
fun ThemePreviewOptionCard(
    style: AppThemeStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val (bg, card, accent1, accent2, tagLabel) = when (style) {
        AppThemeStyle.NETFLIX_CINEMA -> Quintuple(NetflixCanvas, NetflixCard, NetflixCrimson, NetflixDolbyGold, "OLED 影院")
        AppThemeStyle.ANIME_VIBRANT -> Quintuple(AnimeCanvas, AnimeCard, AnimeSakuraRed, AnimeSkyBlue, "高饱和漫感")
        AppThemeStyle.ULTRA_MINIMAL -> Quintuple(MinimalCanvas, MinimalCard, MinimalObsidian, MinimalPrecisionBlue, "瑞士极简")
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cineColors.cardElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else cineColors.borderWidth,
            color = if (isSelected) cineColors.accentPrimary else cineColors.hairlineBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(0.97f)
            .testTag("theme_option_${style.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Miniature live phone mockup preview
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(78.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(1.dp, Color.Gray.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(5.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Mini hero banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent1.copy(alpha = 0.85f))
                    )
                    // Mini 2-column cards
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(card)
                                .border(0.6.dp, accent2.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (style == AppThemeStyle.ANIME_VIBRANT) AnimeMangoGold.copy(alpha = 0.85f) else card)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    // Mini liquid glass bottom pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(card.copy(alpha = 0.85f))
                            .border(0.6.dp, accent1.copy(alpha = 0.6f), CircleShape)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = style.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cineColors.textPrimary
                    )
                    Surface(
                        color = accent1.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = tagLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cineColors.textSecondary
                )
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
