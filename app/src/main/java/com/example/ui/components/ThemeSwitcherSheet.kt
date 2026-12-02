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
import com.example.ui.theme.AnimeBackground
import com.example.ui.theme.AnimePrimary
import com.example.ui.theme.AnimeSecondary
import com.example.ui.theme.AnimeTertiary
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.MinimalBackground
import com.example.ui.theme.MinimalPrimary
import com.example.ui.theme.MinimalSecondary
import com.example.ui.theme.NetflixBackground
import com.example.ui.theme.NetflixPrimary
import com.example.ui.theme.NetflixSecondary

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
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = cineColors.accentPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "选择视觉主题风格",
                    style = MaterialTheme.typography.titleLarge,
                    color = cineColors.textPrimary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "三套独立打磨的色彩体系，底部栏保持液态玻璃质感，主体保持纯粹静态质感",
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

@Composable
fun ThemePreviewOptionCard(
    style: AppThemeStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val swatches: List<Color> = when (style) {
        AppThemeStyle.NETFLIX_CINEMA -> listOf(NetflixBackground, NetflixPrimary, NetflixSecondary, Color(0xFF282834))
        AppThemeStyle.ANIME_VIBRANT -> listOf(AnimeBackground, AnimePrimary, AnimeSecondary, AnimeTertiary)
        AppThemeStyle.ULTRA_MINIMAL -> listOf(MinimalBackground, Color.White, MinimalPrimary, MinimalSecondary)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cineColors.cardElevated,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) cineColors.accentPrimary else cineColors.hairlineBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_option_${style.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cineColors.textPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cineColors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, Color.Gray.copy(alpha = 0.45f), CircleShape)
                        )
                    }
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "已选中",
                    tint = cineColors.accentPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
