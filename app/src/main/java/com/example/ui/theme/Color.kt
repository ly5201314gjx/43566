package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// THEME 1: NETFLIX LUXURY CINEMA (Velvet OLED + Champagne Titanium + Deep Crimson)
// =========================================================================
val NetflixCanvas = Color(0xFF070709)
val NetflixCard = Color(0xFF121216)
val NetflixCardElevated = Color(0xFF1B1B22)
val NetflixDivider = Color(0xFF282832)
val NetflixCrimson = Color(0xFFD81F26)
val NetflixCrimsonGlow = Color(0xFFFF3B42)
val NetflixChampagne = Color(0xFFE2D3B8) // Luxury champagne titanium, zero cheap yellow
val NetflixInkPrimary = Color(0xFFF4F3F0)
val NetflixInkSecondary = Color(0xFF90909C)

// =========================================================================
// THEME 2: ANIME CEL-SHADED STUDIO (True Japanese Anime Aesthetic!)
// Deep Shinkai Midnight Sky + Cel-Shaded Crisp White/Coral/Cyan + Hard Ink Shadows
// Distinct cut-corner geometry, halftone/speedline atmosphere, vibrant dual-tone energy
// =========================================================================
val AnimeCanvas = Color(0xFF10152B) // Makoto Shinkai twilight indigo sky
val AnimeCanvasAccent = Color(0xFF192247) // Upper sky atmospheric blend
val AnimeCard = Color(0xFF18203D) // Cel-shaded deep slate card
val AnimeCardElevated = Color(0xFF222C52)
val AnimeInkShadow = Color(0xFF070A17) // Hard cel-shaded offset shadow ink
val AnimeBorder = Color(0xFF3E4E88)
val AnimeSakura = Color(0xFFFF4D7D) // Vivid Anime Coral-Sakura
val AnimeSkyCyan = Color(0xFF00C2FF) // Electric Shinkai Sky Cyan
val AnimeStarGold = Color(0xFFFFCA3A) // Starlight Gold
val AnimeMint = Color(0xFF2EE6A6)
val AnimeInkPrimary = Color(0xFFF9FBFF)
val AnimeInkSecondary = Color(0xFFA7B5DD)

// =========================================================================
// THEME 3: NORDIC GALLERY MINIMAL (NOT plain black & white!)
// Warm Porcelain-Linen + Cashmere Ivory + Nordic Slate-Teal + Muted Bronze-Terracotta
// =========================================================================
val MinimalCanvas = Color(0xFFF2EFEA) // Warm gallery porcelain linen
val MinimalCard = Color(0xFFFAF8F5) // Soft cashmere ivory
val MinimalCardElevated = Color(0xFFE7E2DA) // Warm travertine stone
val MinimalDivider = Color(0xFFDCD6CC)
val MinimalSlateTeal = Color(0xFF265463) // Refined Nordic slate-teal primary
val MinimalBronze = Color(0xFFB5724E) // Warm muted terracotta-bronze accent
val MinimalSage = Color(0xFF3E7B67)
val MinimalInkPrimary = Color(0xFF1D1B18) // Warm espresso charcoal (never harsh pure black)
val MinimalInkSecondary = Color(0xFF726D65)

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
    canvasAmbientTop = Color(0xFF1A090C),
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
    cardCornerRadius = 16.dp,
    posterCornerRadius = 11.dp,
    chipCornerRadius = 10.dp,
    borderWidth = 0.75.dp,
    badgePalette = listOf(NetflixCrimson, Color(0xFF2B2B34), NetflixChampagne),
    glassFillTop = Color(0xCC1E1E26),
    glassFillBottom = Color(0xB30F0F14),
    glassSpecularRimStart = Color(0x66FFFFFF),
    glassSpecularRimEnd = Color(0x44D81F26),
    glassLensTop = Color(0x52D81F26),
    glassLensBottom = Color(0x2E8F1218),
    glassLensRim = Color(0x99FF5B61),
    glassActiveTint = Color.White,
    glassInactiveTint = Color(0xFFA6A6B4)
)

val AnimeExtendedColors = CineExtendedColors(
    isDark = true,
    isNetflix = false,
    isAnime = true,
    isMinimal = false,
    canvas = AnimeCanvas,
    canvasAmbientTop = Color(0xFF231D4E),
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
    cardCornerRadius = 14.dp,
    posterCornerRadius = 12.dp,
    chipCornerRadius = 8.dp,
    borderWidth = 1.6.dp,
    badgePalette = listOf(AnimeSakura, AnimeSkyCyan, AnimeStarGold, AnimeMint),
    glassFillTop = Color(0xD4232E5B),
    glassFillBottom = Color(0xBD141A36),
    glassSpecularRimStart = Color(0x9900C2FF),
    glassSpecularRimEnd = Color(0x88FF4D7D),
    glassLensTop = Color(0x66FF4D7D),
    glassLensBottom = Color(0x4500C2FF),
    glassLensRim = Color(0xCC7CE6FF),
    glassActiveTint = Color.White,
    glassInactiveTint = Color(0xFFB5C4EB)
)

val MinimalExtendedColors = CineExtendedColors(
    isDark = false,
    isNetflix = false,
    isAnime = false,
    isMinimal = true,
    canvas = MinimalCanvas,
    canvasAmbientTop = Color(0xFFE8E2D8),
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
    chipCornerRadius = 14.dp,
    borderWidth = 0.6.dp,
    badgePalette = listOf(MinimalSlateTeal, MinimalBronze, MinimalSage),
    glassFillTop = Color(0xE0FCFBF8),
    glassFillBottom = Color(0xC7EDE8DF),
    glassSpecularRimStart = Color(0xFFFFFFFF),
    glassSpecularRimEnd = Color(0x4D265463),
    glassLensTop = Color(0x28265463),
    glassLensBottom = Color(0x16B5724E),
    glassLensRim = Color(0x66265463),
    glassActiveTint = MinimalSlateTeal,
    glassInactiveTint = MinimalInkSecondary
)
