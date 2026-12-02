package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// THEME 1 (ONLY DARK THEME): NETFLIX LUXURY CINEMA
// Velvet Obsidian + Sculpted Charcoal + Signature Crimson + Champagne Titanium
// =========================================================================
val NetflixCanvas = Color(0xFF0A0A0D)
val NetflixCard = Color(0xFF15151B)
val NetflixCardElevated = Color(0xFF202029)
val NetflixDivider = Color(0xFF2C2C38)
val NetflixCrimson = Color(0xFFD91E26)
val NetflixCrimsonGlow = Color(0xFFFF3B44)
val NetflixChampagne = Color(0xFFE4D5B7)
val NetflixInkPrimary = Color(0xFFF5F5F7)
val NetflixInkSecondary = Color(0xFF9898A6)

// =========================================================================
// THEME 2 (BRIGHT LIGHT THEME): ANIME DAYLIGHT SKY (二次元晴空物语)
// Sunlit Shinkai Cloud-Pearl Canvas + Crisp Snow-White Cel Cards + Sakura & Sky Azure
// =========================================================================
val AnimeCanvas = Color(0xFFF3F6FF)
val AnimeCanvasAccent = Color(0xFFE4EEFF)
val AnimeCard = Color(0xFFFFFFFF)
val AnimeCardElevated = Color(0xFFEEF3FF)
val AnimeInkShadow = Color(0xFFCBD8FF) // Soft airy cel-shaded sky shadow (never harsh black!)
val AnimeBorder = Color(0xFFD5E1FF)
val AnimeSakura = Color(0xFFFF3D77)
val AnimeSkyCyan = Color(0xFF0094FF)
val AnimeStarGold = Color(0xFFF59E0B)
val AnimeMint = Color(0xFF05B384)
val AnimeInkPrimary = Color(0xFF17203B)
val AnimeInkSecondary = Color(0xFF5F6E94)

// =========================================================================
// THEME 3 (BRIGHT LIGHT THEME): iOS MINIMAL GALLERY (iOS 极简画廊)
// Authentic Apple Pearl-Mist #F5F5F7 + Pure White Cards + Architectural Slate-Sapphire
// =========================================================================
val MinimalCanvas = Color(0xFFF5F5F7)
val MinimalCard = Color(0xFFFFFFFF)
val MinimalCardElevated = Color(0xFFEFEFF4)
val MinimalDivider = Color(0xFFE2E2E8)
val MinimalSlateTeal = Color(0xFF1D4E68)
val MinimalBronze = Color(0xFFB86E3C)
val MinimalSage = Color(0xFF2B8A5B)
val MinimalInkPrimary = Color(0xFF1C1C1E)
val MinimalInkSecondary = Color(0xFF6E6E73)

@Immutable
data class CineExtendedColors(
    val isDark: Boolean,
    val isNetflix: Boolean,
    val isAnime: Boolean,
    val isMinimal: Boolean,
    val canvas: Color,
    val canvasAmbientTop: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val hairlineBorder: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val scoreAccent: Color,
    val speedGreen: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val celShadowColor: Color,
    // Geometry & structural craft per theme
    val cardCornerRadius: Dp,
    val posterCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val borderWidth: Dp,
    val badgePalette: List<Color>,
    // Elastic Liquid Glass optical tokens
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassSpecularRimStart: Color,
    val glassSpecularRimEnd: Color,
    val glassLensTop: Color,
    val glassLensBottom: Color,
    val glassLensRim: Color,
    val glassActiveTint: Color,
    val glassInactiveTint: Color
)

val NetflixExtendedColors = CineExtendedColors(
    isDark = true,
    isNetflix = true,
    isAnime = false,
    isMinimal = false,
    canvas = NetflixCanvas,
    canvasAmbientTop = Color(0xFF1B0C10),
    cardSurface = NetflixCard,
    cardElevated = NetflixCardElevated,
    hairlineBorder = NetflixDivider,
    accentPrimary = NetflixCrimson,
    accentSecondary = NetflixChampagne,
    scoreAccent = NetflixChampagne,
    speedGreen = Color(0xFF34D399),
    textPrimary = NetflixInkPrimary,
    textSecondary = NetflixInkSecondary,
    celShadowColor = Color.Transparent,
    cardCornerRadius = 18.dp,
    posterCornerRadius = 12.dp,
    chipCornerRadius = 10.dp,
    borderWidth = 0.75.dp,
    badgePalette = listOf(NetflixCrimson, Color(0xFF2B2B36), NetflixChampagne),
    glassFillTop = Color(0xD41F1F28),
    glassFillBottom = Color(0xBD121218),
    glassSpecularRimStart = Color(0x66FFFFFF),
    glassSpecularRimEnd = Color(0x45D91E26),
    glassLensTop = Color(0x5CE50914),
    glassLensBottom = Color(0x33991018),
    glassLensRim = Color(0x99FF5B61),
    glassActiveTint = Color.White,
    glassInactiveTint = Color(0xFFA0A0AE)
)

val AnimeExtendedColors = CineExtendedColors(
    isDark = false,
    isNetflix = false,
    isAnime = true,
    isMinimal = false,
    canvas = AnimeCanvas,
    canvasAmbientTop = AnimeCanvasAccent,
    cardSurface = AnimeCard,
    cardElevated = AnimeCardElevated,
    hairlineBorder = AnimeBorder,
    accentPrimary = AnimeSakura,
    accentSecondary = AnimeSkyCyan,
    scoreAccent = AnimeStarGold,
    speedGreen = AnimeMint,
    textPrimary = AnimeInkPrimary,
    textSecondary = AnimeInkSecondary,
    celShadowColor = AnimeInkShadow,
    cardCornerRadius = 18.dp,
    posterCornerRadius = 13.dp,
    chipCornerRadius = 10.dp,
    borderWidth = 1.2.dp,
    badgePalette = listOf(AnimeSakura, AnimeSkyCyan, AnimeStarGold, AnimeMint),
    glassFillTop = Color(0xF0FFFFFF),
    glassFillBottom = Color(0xDCEAF2FF),
    glassSpecularRimStart = Color(0xFFFFFFFF),
    glassSpecularRimEnd = Color(0x70FF3D77),
    glassLensTop = Color(0x38FF3D77),
    glassLensBottom = Color(0x280094FF),
    glassLensRim = Color(0x88FF5C8D),
    glassActiveTint = AnimeSakura,
    glassInactiveTint = AnimeInkSecondary
)

val MinimalExtendedColors = CineExtendedColors(
    isDark = false,
    isNetflix = false,
    isAnime = false,
    isMinimal = true,
    canvas = MinimalCanvas,
    canvasAmbientTop = Color(0xFFFFFFFF),
    cardSurface = MinimalCard,
    cardElevated = MinimalCardElevated,
    hairlineBorder = MinimalDivider,
    accentPrimary = MinimalSlateTeal,
    accentSecondary = MinimalBronze,
    scoreAccent = MinimalBronze,
    speedGreen = MinimalSage,
    textPrimary = MinimalInkPrimary,
    textSecondary = MinimalInkSecondary,
    celShadowColor = Color.Transparent,
    cardCornerRadius = 20.dp,
    posterCornerRadius = 14.dp,
    chipCornerRadius = 12.dp,
    borderWidth = 0.6.dp,
    badgePalette = listOf(MinimalSlateTeal, MinimalBronze, MinimalSage),
    glassFillTop = Color(0xEEFFFFFF),
    glassFillBottom = Color(0xDAF4F4F7),
    glassSpecularRimStart = Color(0xFFFFFFFF),
    glassSpecularRimEnd = Color(0x451D4E68),
    glassLensTop = Color(0x241D4E68),
    glassLensBottom = Color(0x14B86E3C),
    glassLensRim = Color(0x551D4E68),
    glassActiveTint = MinimalSlateTeal,
    glassInactiveTint = MinimalInkSecondary
)
