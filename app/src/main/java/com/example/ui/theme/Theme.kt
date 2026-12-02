package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeStyle

val LocalCineColors = staticCompositionLocalOf { NetflixExtendedColors }

/**
 * Returns theme-authentic silhouette shapes:
 * - Anime mode uses signature Japanese diagonal chamfered cut-corners (斜切角)
 * - Netflix uses crisp tailored cinema corners
 * - Minimal uses soft organic Nordic gallery curves
 */
fun CineExtendedColors.cardShape(radius: Dp = cardCornerRadius): Shape {
    return if (isAnime) {
        CutCornerShape(topStart = radius * 0.52f, bottomEnd = radius * 0.52f, topEnd = radius * 0.55f, bottomStart = radius * 0.55f)
    } else {
        RoundedCornerShape(radius)
    }
}

fun CineExtendedColors.tagShape(radius: Dp = chipCornerRadius): Shape {
    return if (isAnime) {
        CutCornerShape(topStart = 7.dp, bottomEnd = 7.dp, topEnd = 4.dp, bottomStart = 4.dp)
    } else {
        RoundedCornerShape(radius)
    }
}

private val NetflixColorScheme = darkColorScheme(
    primary = NetflixCrimson,
    onPrimary = Color.White,
    secondary = NetflixChampagne,
    onSecondary = Color(0xFF141210),
    tertiary = NetflixCrimsonGlow,
    background = NetflixCanvas,
    onBackground = NetflixInkPrimary,
    surface = NetflixCard,
    onSurface = NetflixInkPrimary,
    surfaceVariant = NetflixCardElevated,
    onSurfaceVariant = NetflixInkSecondary,
    outline = NetflixDivider
)

private val AnimeColorScheme = lightColorScheme(
    primary = AnimeSakura,
    onPrimary = Color.White,
    secondary = AnimeSkyCyan,
    onSecondary = Color.White,
    tertiary = AnimeStarGold,
    onTertiary = Color.White,
    background = AnimeCanvas,
    onBackground = AnimeInkPrimary,
    surface = AnimeCard,
    onSurface = AnimeInkPrimary,
    surfaceVariant = AnimeCardElevated,
    onSurfaceVariant = AnimeInkSecondary,
    outline = AnimeBorder
)

private val MinimalColorScheme = lightColorScheme(
    primary = MinimalSlateTeal,
    onPrimary = Color.White,
    secondary = MinimalBronze,
    onSecondary = Color.White,
    tertiary = MinimalSage,
    onTertiary = Color.White,
    background = MinimalCanvas,
    onBackground = MinimalInkPrimary,
    surface = MinimalCard,
    onSurface = MinimalInkPrimary,
    surfaceVariant = MinimalCardElevated,
    onSurfaceVariant = MinimalInkSecondary,
    outline = MinimalDivider
)

@Composable
fun CineGlassTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.NETFLIX_CINEMA,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeStyle) {
        AppThemeStyle.NETFLIX_CINEMA -> NetflixColorScheme
        AppThemeStyle.ANIME_VIBRANT -> AnimeColorScheme
        AppThemeStyle.ULTRA_MINIMAL -> MinimalColorScheme
    }

    val extendedColors = when (themeStyle) {
        AppThemeStyle.NETFLIX_CINEMA -> NetflixExtendedColors
        AppThemeStyle.ANIME_VIBRANT -> AnimeExtendedColors
        AppThemeStyle.ULTRA_MINIMAL -> MinimalExtendedColors
    }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(extendedColors.chipCornerRadius),
        small = RoundedCornerShape(extendedColors.posterCornerRadius),
        medium = RoundedCornerShape(extendedColors.cardCornerRadius),
        large = RoundedCornerShape(extendedColors.cardCornerRadius + 4.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !extendedColors.isDark
                controller.isAppearanceLightNavigationBars = !extendedColors.isDark
            }
        }
    }

    CompositionLocalProvider(LocalCineColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CineTypography,
            shapes = shapes,
            content = content
        )
    }
}
