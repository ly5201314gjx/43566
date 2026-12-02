package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// --- Theme 1: Netflix Cinema (奈飞暗黑影院) ---
val NetflixBackground = Color(0xFF0A0A0E)
val NetflixSurface = Color(0xFF14141B)
val NetflixSurfaceElevated = Color(0xFF1E1E28)
val NetflixOutline = Color(0xFF2B2B38)
val NetflixPrimary = Color(0xFFE50914)
val NetflixOnPrimary = Color(0xFFFFFFFF)
val NetflixSecondary = Color(0xFFF5C518)
val NetflixTextPrimary = Color(0xFFF7F7FA)
val NetflixTextSecondary = Color(0xFF9EA0AE)

// --- Theme 2: Anime Vibrant (二次元霓虹幻彩) ---
val AnimeBackground = Color(0xFF110E24)
val AnimeSurface = Color(0xFF1B1736)
val AnimeSurfaceElevated = Color(0xFF26204C)
val AnimeOutline = Color(0xFF473D82)
val AnimePrimary = Color(0xFFFF3D8B) // Sakura Neon Pink
val AnimeOnPrimary = Color(0xFFFFFFFF)
val AnimeSecondary = Color(0xFF00D4FF) // Cyber Sky Cyan
val AnimeTertiary = Color(0xFFFFC837) // Starlight Gold
val AnimeMint = Color(0xFF2EF2A5)
val AnimeTextPrimary = Color(0xFFFAF8FF)
val AnimeTextSecondary = Color(0xFFC2BAE6)

// --- Theme 3: Ultra Minimal (极致简约白昼) ---
val MinimalBackground = Color(0xFFF6F6F9)
val MinimalSurface = Color(0xFFFFFFFF)
val MinimalSurfaceElevated = Color(0xFFEEEEF4)
val MinimalOutline = Color(0xFFE1E2EA)
val MinimalPrimary = Color(0xFF121318)
val MinimalOnPrimary = Color(0xFFFFFFFF)
val MinimalSecondary = Color(0xFF007AFF) // iOS Precision Blue
val MinimalTertiary = Color(0xFFD97706)
val MinimalTextPrimary = Color(0xFF111216)
val MinimalTextSecondary = Color(0xFF646876)

@Immutable
data class CineExtendedColors(
    val isDark: Boolean,
    val isAnime: Boolean,
    val isMinimal: Boolean,
    val cardSurface: Color,
    val cardElevated: Color,
    val hairlineBorder: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val scoreGold: Color,
    val speedGreen: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val heroScrimBottom: Color,
    // Liquid glass bottom bar exclusive tokens
    val glassBaseColor: Color,
    val glassRimTopLeft: Color,
    val glassRimBottomRight: Color,
    val glassLensFill: Color,
    val glassLensBorder: Color,
    val glassActiveContent: Color,
    val glassInactiveContent: Color
)

val NetflixExtendedColors = CineExtendedColors(
    isDark = true,
    isAnime = false,
    isMinimal = false,
    cardSurface = NetflixSurface,
    cardElevated = NetflixSurfaceElevated,
    hairlineBorder = NetflixOutline,
    accentPrimary = NetflixPrimary,
    accentSecondary = NetflixSecondary,
    scoreGold = NetflixSecondary,
    speedGreen = Color(0xFF22C55E),
    textPrimary = NetflixTextPrimary,
    textSecondary = NetflixTextSecondary,
    heroScrimBottom = NetflixBackground,
    glassBaseColor = Color(0xCC16161F),
    glassRimTopLeft = Color(0x52FFFFFF),
    glassRimBottomRight = Color(0x22E50914),
    glassLensFill = Color(0x38E50914),
    glassLensBorder = Color(0x66FF4D57),
    glassActiveContent = Color(0xFFFFFFFF),
    glassInactiveContent = Color(0xFFB0B3C2)
)

val AnimeExtendedColors = CineExtendedColors(
    isDark = true,
    isAnime = true,
    isMinimal = false,
    cardSurface = AnimeSurface,
    cardElevated = AnimeSurfaceElevated,
    hairlineBorder = AnimeOutline,
    accentPrimary = AnimePrimary,
    accentSecondary = AnimeSecondary,
    scoreGold = AnimeTertiary,
    speedGreen = AnimeMint,
    textPrimary = AnimeTextPrimary,
    textSecondary = AnimeTextSecondary,
    heroScrimBottom = AnimeBackground,
    glassBaseColor = Color(0xCC201945),
    glassRimTopLeft = Color(0x7000D4FF),
    glassRimBottomRight = Color(0x66FF3D8B),
    glassLensFill = Color(0x45FF3D8B),
    glassLensBorder = Color(0x8800D4FF),
    glassActiveContent = Color(0xFFFFFFFF),
    glassInactiveContent = Color(0xFFC5BDEC)
)

val MinimalExtendedColors = CineExtendedColors(
    isDark = false,
    isAnime = false,
    isMinimal = true,
    cardSurface = MinimalSurface,
    cardElevated = MinimalSurfaceElevated,
    hairlineBorder = MinimalOutline,
    accentPrimary = MinimalPrimary,
    accentSecondary = MinimalSecondary,
    scoreGold = MinimalTertiary,
    speedGreen = Color(0xFF16A34A),
    textPrimary = MinimalTextPrimary,
    textSecondary = MinimalTextSecondary,
    heroScrimBottom = MinimalBackground,
    glassBaseColor = Color(0xD9FFFFFF),
    glassRimTopLeft = Color(0xFFFFFFFF),
    glassRimBottomRight = Color(0x40007AFF),
    glassLensFill = Color(0x22007AFF),
    glassLensBorder = Color(0x55007AFF),
    glassActiveContent = Color(0xFF007AFF),
    glassInactiveContent = Color(0xFF5A5E6B)
)
