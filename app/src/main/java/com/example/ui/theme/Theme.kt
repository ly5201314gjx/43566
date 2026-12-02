package com.example.ui.theme

import android.app.Activity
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeStyle

val LocalCineColors = staticCompositionLocalOf { NetflixExtendedColors }

private val NetflixColorScheme = darkColorScheme(
    primary = NetflixPrimary,
    onPrimary = NetflixOnPrimary,
    secondary = NetflixSecondary,
    onSecondary = Color(0xFF14141B),
    tertiary = Color(0xFFFF4D57),
    background = NetflixBackground,
    onBackground = NetflixTextPrimary,
    surface = NetflixSurface,
    onSurface = NetflixTextPrimary,
    surfaceVariant = NetflixSurfaceElevated,
    onSurfaceVariant = NetflixTextSecondary,
    outline = NetflixOutline
)

private val AnimeColorScheme = darkColorScheme(
    primary = AnimePrimary,
    onPrimary = AnimeOnPrimary,
    secondary = AnimeSecondary,
    onSecondary = Color(0xFF0E0B1D),
    tertiary = AnimeTertiary,
    onTertiary = Color(0xFF1A1430),
    background = AnimeBackground,
    onBackground = AnimeTextPrimary,
    surface = AnimeSurface,
    onSurface = AnimeTextPrimary,
    surfaceVariant = AnimeSurfaceElevated,
    onSurfaceVariant = AnimeTextSecondary,
    outline = AnimeOutline
)

private val MinimalColorScheme = lightColorScheme(
    primary = MinimalPrimary,
    onPrimary = MinimalOnPrimary,
    secondary = MinimalSecondary,
    onSecondary = Color.White,
    tertiary = MinimalTertiary,
    onTertiary = Color.White,
    background = MinimalBackground,
    onBackground = MinimalTextPrimary,
    surface = MinimalSurface,
    onSurface = MinimalTextPrimary,
    surfaceVariant = MinimalSurfaceElevated,
    onSurfaceVariant = MinimalTextSecondary,
    outline = MinimalOutline
)

val CineShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
            shapes = CineShapes,
            content = content
        )
    }
}
