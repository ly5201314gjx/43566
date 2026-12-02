package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// Theme 1: NETFLIX CINEMA (OLED Pitch-Black Theater — Zero AI Blue-Gray)
// =========================================================================
val NetflixCanvas = Color(0xFF050507)
val NetflixCard = Color(0xFF111115)
val NetflixCardElevated = Color(0xFF1B1B21)
val NetflixDivider = Color(0xFF26262E)
val NetflixCrimson = Color(0xFFE50914)
val NetflixCrimsonDeep = Color(0xFFB20710)
val NetflixDolbyGold = Color(0xFFE5B842)
val NetflixInkPrimary = Color(0xFFF4F4F6)
val NetflixInkSecondary = Color(0xFF8E8E98)

// =========================================================================
// Theme 2: ANIME VIBRANT (Japanese Pop-Art Editorial — Bright High-Chroma!)
// Breaks completely away from generic "AI dark purple neon"
// =========================================================================
val AnimeCanvas = Color(0xFFFFF8F3) // Warm Sakura Pearl Cream
val AnimeCard = Color(0xFFFFFFFF) // Crisp Manga Paper White
val AnimeCardElevated = Color(0xFFFFEFE6) // Soft Peach Tint
val AnimeDivider = Color(0xFFF3DDD1)
val AnimeSakuraRed = Color(0xFFFF2E63) // Vivid Sakura Vermilion
val AnimeSkyBlue = Color(0xFF0099FF) // Shinkai Cerulean Sky
val AnimeMangoGold = Color(0xFFFFA800) // Starlight Amber
val AnimeMatchaMint = Color(0xFF00BF8F) // Fresh Anime Mint
val AnimeInkPrimary = Color(0xFF1A1633) // Deep Manga Ink Navy
val AnimeInkSecondary = Color(0xFF666080)

// =========================================================================
// Theme 3: ULTRA MINIMAL (Swiss / Apple TV+ Architectural Gallery)
// Whisper-quiet monochrome hierarchy, crisp hairlines, generous air
// =========================================================================
val MinimalCanvas = Color(0xFFF5F5F7) // Apple Titanium Mist
val MinimalCard = Color(0xFFFFFFFF) // Pure Gallery White
val MinimalCardElevated = Color(0xFFEBEBF0) // Soft Aluminum Gray
val MinimalDivider = Color(0xFFE2E2E7)
val MinimalObsidian = Color(0xFF0C0C0E) // Architectural Ink Black
val MinimalPrecisionBlue = Color(0xFF0071E3) // Apple Precision Blue
val MinimalAmber = Color(0xFFB45309)
val MinimalInkPrimary = Color(0xFF111113)
val MinimalInkSecondary = Color(0xFF6E6E73)

@Immutable
data class CineExtendedColors(
    val isDark: Boolean,
    val isNetflix: Boolean,
    val isAnime: Boolean,
    val isMinimal: Boolean,
    val canvas: Color,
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
    // Architectural geometry per theme so each theme feels physically distinct
    val cardCornerRadius: Dp,
    val posterCornerRadius: Dp,
    val chipCornerRadius: Dp,
    val borderWidth: Dp,
    val badgePalette: List<Color>,
    // Liquid Glass Bottom Bar exclusive tokens
    val glassBaseTop: Color,
    val glassBaseBottom: Color,
    val glassRimTopLeft: Color,
    val glassRimBottomRight: Color,
    val glassLensTop: Color,
    val glassLensBottom: Color,
    val glassLensBorder: Color,
    val glassActiveContent: Color,
    val glassInactiveContent: Color
)

val NetflixExtendedColors = CineExtendedColors(
    isDark = true,
    isNetflix = true,
    isAnime = false,
    isMinimal = false,
    canvas = NetflixCanvas,
    cardSurface = NetflixCard,
    cardElevated = NetflixCardElevated,
    hairlineBorder = NetflixDivider,
    accentPrimary = NetflixCrimson,
    accentSecondary = NetflixDolbyGold,
    scoreGold = NetflixDolbyGold,
    speedGreen = Color(0xFF22C55E),
    textPrimary = NetflixInkPrimary,
    textSecondary = NetflixInkSecondary,
    heroScrimBottom = NetflixCanvas,
    cardCornerRadius = 14.dp,
    posterCornerRadius = 10.dp,
    chipCornerRadius = 8.dp,
    borderWidth = 0.75.dp,
    badgePalette = listOf(NetflixCrimson, Color(0xFF2A2A32), NetflixDolbyGold),
    glassBaseTop = Color(0xD91A1A20),
    glassBaseBottom = Color(0xC20D0D11),
    glassRimTopLeft = Color(0x55FFFFFF),
    glassRimBottomRight = Color(0x38E50914),
    glassLensTop = Color(0x4AE50914),
    glassLensBottom = Color(0x28B20710),
    glassLensBorder = Color(0x70FF4D57),
    glassActiveContent = Color(0xFFFFFFFF),
    glassInactiveContent = Color(0xFFA0A0AC)
)

val AnimeExtendedColors = CineExtendedColors(
    isDark = false,
    isNetflix = false,
    isAnime = true,
    isMinimal = false,
    canvas = AnimeCanvas,
    cardSurface = AnimeCard,
    cardElevated = AnimeCardElevated,
    hairlineBorder = AnimeDivider,
    accentPrimary = AnimeSakuraRed,
    accentSecondary = AnimeSkyBlue,
    scoreGold = AnimeMangoGold,
    speedGreen = AnimeMatchaMint,
    textPrimary = AnimeInkPrimary,
    textSecondary = AnimeInkSecondary,
    heroScrimBottom = AnimeCanvas,
    cardCornerRadius = 22.dp,
    posterCornerRadius = 18.dp,
    chipCornerRadius = 14.dp,
    borderWidth = 1.4.dp,
    badgePalette = listOf(AnimeSakuraRed, AnimeSkyBlue, AnimeMangoGold, AnimeMatchaMint, Color(0xFFFF6B35)),
    glassBaseTop = Color(0xE8FFFFFF),
    glassBaseBottom = Color(0xD4FFF1EB),
    glassRimTopLeft = Color(0xFFFFFFFF),
    glassRimBottomRight = Color(0x59FF2E63),
    glassLensTop = Color(0x30FF2E63),
    glassLensBottom = Color(0x1F0099FF),
    glassLensBorder = Color(0x75FF2E63),
    glassActiveContent = AnimeSakuraRed,
    glassInactiveContent = Color(0xFF6B6584)
)

val MinimalExtendedColors = CineExtendedColors(
    isDark = false,
    isNetflix = false,
    isAnime = false,
    isMinimal = true,
    canvas = MinimalCanvas,
    cardSurface = MinimalCard,
    cardElevated = MinimalCardElevated,
    hairlineBorder = MinimalDivider,
    accentPrimary = MinimalObsidian,
    accentSecondary = MinimalPrecisionBlue,
    scoreGold = MinimalAmber,
    speedGreen = Color(0xFF15803D),
    textPrimary = MinimalInkPrimary,
    textSecondary = MinimalInkSecondary,
    heroScrimBottom = MinimalCanvas,
    cardCornerRadius = 18.dp,
    posterCornerRadius = 14.dp,
    chipCornerRadius = 12.dp,
    borderWidth = 0.5.dp,
    badgePalette = listOf(MinimalObsidian, MinimalPrecisionBlue, Color(0xFF52525B)),
    glassBaseTop = Color(0xE6FFFFFF),
    glassBaseBottom = Color(0xCCF4F4F8),
    glassRimTopLeft = Color(0xFFFFFFFF),
    glassRimBottomRight = Color(0x30000000),
    glassLensTop = Color(0x1A000000),
    glassLensBottom = Color(0x0D000000),
    glassLensBorder = Color(0x2E000000),
    glassActiveContent = MinimalObsidian,
    glassInactiveContent = MinimalInkSecondary
)
