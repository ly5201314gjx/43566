package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FavoriteEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.VodItem
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape
import kotlin.math.absoluteValue

@DrawableRes
fun resolveLocalPosterDrawable(name: String, fallbackIndex: Int = 0): Int {
    return when (name) {
        "img_hero_cyber_cinema_1796189006689" -> R.drawable.img_hero_cyber_cinema_1796189006689
        "img_anime_horizon_1796189008189" -> R.drawable.img_anime_horizon_1796189008189
        "img_minimal_film_1796189009693" -> R.drawable.img_minimal_film_1796189009693
        "img_scifi_odyssey_1796189009857" -> R.drawable.img_scifi_odyssey_1796189009857
        else -> when (kotlin.math.abs(fallbackIndex) % 4) {
            0 -> R.drawable.img_hero_cyber_cinema_1796189006689
            1 -> R.drawable.img_anime_horizon_1796189008189
            2 -> R.drawable.img_scifi_odyssey_1796189009857
            else -> R.drawable.img_minimal_film_1796189009693
        }
    }
}

@Composable
fun CinemaPosterArtwork(
    posterUrl: String,
    localDrawableName: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackSeed: Int = 0
) {
    val fallbackRes = resolveLocalPosterDrawable(localDrawableName, fallbackSeed)
    if (posterUrl.isNotBlank() && localDrawableName.isBlank()) {
        AsyncImage(
            model = posterUrl,
            contentDescription = contentDescription,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

/**
 * Refined iOS-proportioned 120Hz Editorial Hero Carousel (308.dp balanced height,
 * crash-safe bounds checks, smooth depth perspective & interactive 3D card flip).
 */
@Composable
fun HeroCoverflowCarousel(
    items: List<VodItem>,
    favorites: List<FavoriteEntity>,
    onPlayClick: (VodItem) -> Unit,
    onDetailClick: (VodItem) -> Unit,
    onToggleFavorite: (VodItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val featured = remember(items) { items.take(5) }
    if (featured.isEmpty()) return

    val cineColors = LocalCineColors.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { featured.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 18.dp),
            pageSpacing = 12.dp,
            key = { page -> featured.getOrNull(page)?.vodKey ?: "hero_$page" },
            modifier = Modifier
                .fillMaxWidth()
                .height(308.dp)
        ) { page ->
            val item = featured.getOrNull(page) ?: return@HorizontalPager
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
            val scale = lerp(1f, 0.94f, absOffset)
            val alpha = lerp(1f, 0.80f, absOffset)
            val rotY = pageOffset.coerceIn(-1f, 1f) * -8f
            val isFav = favorites.any { it.vodKey == item.vodKey }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f - absOffset)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                        rotationY = rotY
                        cameraDistance = 16f * density
                    }
            ) {
                FlippableHeroCard(
                    item = item,
                    rankIndex = page + 1,
                    isFavorite = isFav,
                    onPlayClick = { onPlayClick(item) },
                    onDetailClick = { onDetailClick(item) },
                    onToggleFavorite = { onToggleFavorite(item) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(featured.size) { idx ->
                val active = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 22.dp else 5.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                    label = "hero_indicator_width"
                )
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(dotWidth.coerceAtLeast(5.dp))
                        .clip(CircleShape)
                        .background(
                            if (active) cineColors.accentPrimary
                            else cineColors.textSecondary.copy(alpha = 0.26f)
                        )
                )
            }
        }
    }
}

@Composable
private fun FlippableHeroCard(
    item: VodItem,
    rankIndex: Int,
    isFavorite: Boolean,
    onPlayClick: () -> Unit,
    onDetailClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var isFlipped by remember(item.vodKey) { mutableStateOf(false) }
    val shape = cineColors.cardShape(22.dp)
    val tagShape = cineColors.tagShape(8.dp)
    val badgeColor = cineColors.badgePalette[(rankIndex - 1) % cineColors.badgePalette.size]

    Box(modifier = Modifier.fillMaxSize()) {
        // Soft sky cel-shadow exclusively for bright Anime theme
        if (cineColors.isAnime) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = 3.5.dp, y = 3.5.dp)
                    .clip(shape)
                    .background(cineColors.celShadowColor)
            )
        }

        FlipCard3D(
            flipped = isFlipped,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!cineColors.isAnime) {
                        Modifier.shadow(
                            elevation = if (cineColors.isDark) 16.dp else 10.dp,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = if (cineColors.isDark) 0.40f else 0.10f),
                            spotColor = Color.Black.copy(alpha = if (cineColors.isDark) 0.45f else 0.14f)
                        )
                    } else Modifier
                ),
            front = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(cineColors.cardSurface)
                        .border(
                            width = if (cineColors.isAnime) 1.5.dp else cineColors.borderWidth,
                            color = if (cineColors.isAnime) badgeColor.copy(alpha = 0.55f) else cineColors.hairlineBorder,
                            shape = shape
                        )
                        .clickable(onClick = onDetailClick)
                        .testTag("hero_billboard_card")
                ) {
                    CinemaPosterArtwork(
                        posterUrl = item.posterUrl,
                        localDrawableName = item.localDrawableName,
                        contentDescription = item.title,
                        fallbackSeed = item.title.hashCode(),
                        modifier = Modifier.fillMaxSize()
                    )

                    // Refined bottom-only editorial legibility scrim (keeps upper poster airy & vivid!)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.06f),
                                    0.48f to Color.Transparent,
                                    0.76f to Color.Black.copy(alpha = 0.64f),
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                    )

                    // Top floating badges + 3D flip button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = if (cineColors.isMinimal) Color(0xF2FFFFFF) else badgeColor,
                                shape = tagShape
                            ) {
                                Text(
                                    text = "0$rankIndex",
                                    fontFamily = DisplayFontFamily,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = if (cineColors.isMinimal) Color(0xFF1C1C1E) else Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (item.remarks.isNotBlank()) {
                                Surface(
                                    color = if (cineColors.isDark) Color(0x99121218) else Color(0xEBFFFFFF),
                                    shape = tagShape
                                ) {
                                    Text(
                                        text = item.remarks,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (cineColors.isDark) Color.White else cineColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        LiquidGlassOrb(
                            onClick = { isFlipped = true },
                            size = 34.dp,
                            darkGlassOverride = cineColors.isDark,
                            modifier = Modifier.testTag("hero_flip_button_$rankIndex")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flip,
                                contentDescription = "翻转卡片",
                                tint = if (cineColors.isDark) Color.White else cineColors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Bottom title + sleek iOS action row
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.score.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "评分",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = item.score,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFBBF24)
                                    )
                                }
                            }
                            if (item.year.isNotBlank()) {
                                Text(
                                    text = item.year,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                            }
                            if (item.typeName.isNotBlank()) {
                                Text(
                                    text = item.typeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassCapsule(
                                onClick = onPlayClick,
                                shape = if (cineColors.isAnime) tagShape else CircleShape,
                                highlighted = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("hero_play_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "播放",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "立即播放",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }

                            LiquidGlassOrb(
                                onClick = onToggleFavorite,
                                size = 40.dp,
                                darkGlassOverride = true,
                                modifier = Modifier.testTag("hero_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "收藏",
                                    tint = if (isFavorite) Color(0xFFFBBF24) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            LiquidGlassOrb(
                                onClick = onDetailClick,
                                size = 40.dp,
                                darkGlassOverride = true,
                                modifier = Modifier.testTag("hero_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "详情",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            back = {
                Surface(
                    shape = shape,
                    color = cineColors.cardSurface,
                    border = BorderStroke(
                        width = if (cineColors.isAnime) 1.5.dp else cineColors.borderWidth,
                        color = if (cineColors.isAnime) badgeColor.copy(alpha = 0.55f) else cineColors.hairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { isFlipped = false }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item.score.isNotBlank()) {
                                        Surface(
                                            color = cineColors.scoreAccent.copy(alpha = 0.14f),
                                            shape = tagShape
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = cineColors.scoreAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = item.score,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = cineColors.scoreAccent
                                                )
                                            }
                                        }
                                    }
                                    if (item.year.isNotBlank()) {
                                        Text(item.year, style = MaterialTheme.typography.labelMedium, color = cineColors.textSecondary)
                                    }
                                    if (item.area.isNotBlank()) {
                                        Text(item.area, style = MaterialTheme.typography.labelMedium, color = cineColors.textSecondary)
                                    }
                                }

                                LiquidGlassOrb(
                                    onClick = { isFlipped = false },
                                    size = 34.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flip,
                                        contentDescription = "翻转回海报",
                                        tint = cineColors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = cineColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = item.blurb.ifBlank {
                                    listOf(item.sourceName, item.typeName, item.remarks)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · ")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cineColors.textSecondary,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassCapsule(
                                onClick = onPlayClick,
                                shape = if (cineColors.isAnime) tagShape else CircleShape,
                                highlighted = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("立即播放", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                            }
                            LiquidGlassCapsule(
                                onClick = onDetailClick,
                                shape = if (cineColors.isAnime) tagShape else CircleShape,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(
                                    text = "选集详情",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cineColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        )
    }
}

/**
 * Balanced Editorial TOP Rank Card (132.dp total width, crisp alignment, zero title collision).
 */
@Composable
fun RankedPosterVodCard(
    rank: Int,
    item: VodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val shape = cineColors.cardShape(cineColors.posterCornerRadius)
    val tagShape = cineColors.tagShape(6.dp)
    val rankColor = when {
        cineColors.isAnime -> cineColors.badgePalette[(rank - 1) % cineColors.badgePalette.size]
        cineColors.isMinimal -> cineColors.accentPrimary
        else -> cineColors.accentPrimary
    }

    Column(
        modifier = modifier
            .width(128.dp)
            .tactilePressScale(0.96f)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(start = 14.dp)
                    .fillMaxWidth()
            ) {
                if (cineColors.isAnime) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 2.5.dp, y = 2.5.dp)
                            .clip(shape)
                            .background(cineColors.celShadowColor)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.71f)
                        .then(
                            if (!cineColors.isDark && !cineColors.isAnime) {
                                Modifier.shadow(
                                    elevation = 5.dp,
                                    shape = shape,
                                    ambientColor = Color.Black.copy(alpha = 0.08f),
                                    spotColor = Color.Black.copy(alpha = 0.12f)
                                )
                            } else Modifier
                        )
                        .clip(shape)
                        .background(cineColors.cardSurface)
                        .border(
                            width = if (cineColors.isAnime) 1.2.dp else cineColors.borderWidth,
                            color = if (cineColors.isAnime) rankColor.copy(alpha = 0.50f) else cineColors.hairlineBorder,
                            shape = shape
                        )
                ) {
                    CinemaPosterArtwork(
                        posterUrl = item.posterUrl,
                        localDrawableName = item.localDrawableName,
                        contentDescription = item.title,
                        fallbackSeed = item.vodId.hashCode(),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))))
                    )
                    if (item.score.isNotBlank()) {
                        Surface(
                            color = if (cineColors.isAnime) rankColor else Color(0xBF14141A),
                            shape = tagShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = item.score,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = if (cineColors.isAnime) Color.White else Color(0xFFFBBF24),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Crisp editorial rank pill anchored cleanly at bottom-left of poster (zero title overlap!)
            Surface(
                color = rankColor,
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = 0.dp, y = (-6).dp)
            ) {
                Text(
                    text = "$rank",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = cineColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = item.typeName.ifBlank { item.remarks },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = cineColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 14.dp)
        )
    }
}

/**
 * Proportional 3-Column Cinema Poster Card (adapts cleanly to Modifier.weight(1f) without hardcoded width!).
 */
@Composable
fun PosterVodCard(
    item: VodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showSourceBadge: Boolean = false
) {
    val cineColors = LocalCineColors.current
    val shape = cineColors.cardShape(cineColors.posterCornerRadius)
    val tagShape = cineColors.tagShape(6.dp)
    val accentBadge = cineColors.badgePalette[kotlin.math.abs(item.vodId.hashCode()) % cineColors.badgePalette.size]

    Column(
        modifier = modifier
            .tactilePressScale(0.96f)
            .clickable(onClick = onClick)
            .testTag("vod_card_${item.vodId}")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (cineColors.isAnime) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 2.5.dp, y = 2.5.dp)
                        .clip(shape)
                        .background(cineColors.celShadowColor)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.71f)
                    .then(
                        if (!cineColors.isDark && !cineColors.isAnime) {
                            Modifier.shadow(
                                elevation = 4.dp,
                                shape = shape,
                                ambientColor = Color.Black.copy(alpha = 0.07f),
                                spotColor = Color.Black.copy(alpha = 0.11f)
                            )
                        } else Modifier
                    )
                    .clip(shape)
                    .background(cineColors.cardSurface)
                    .border(
                        width = if (cineColors.isAnime) 1.2.dp else cineColors.borderWidth,
                        color = if (cineColors.isAnime) accentBadge.copy(alpha = 0.45f) else cineColors.hairlineBorder,
                        shape = shape
                    )
            ) {
                CinemaPosterArtwork(
                    posterUrl = item.posterUrl,
                    localDrawableName = item.localDrawableName,
                    contentDescription = item.title,
                    fallbackSeed = item.vodId.hashCode(),
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                )

                if (item.score.isNotBlank()) {
                    Surface(
                        color = if (cineColors.isAnime) accentBadge else Color(0xBF14141A),
                        shape = tagShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                    ) {
                        Text(
                            text = item.score,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (cineColors.isAnime) Color.White else Color(0xFFFBBF24),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                if (showSourceBadge) {
                    Surface(
                        color = cineColors.accentSecondary,
                        shape = tagShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                    ) {
                        Text(
                            text = item.sourceName.take(5),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                if (item.remarks.isNotBlank()) {
                    Text(
                        text = item.remarks,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = cineColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = listOf(item.year, item.typeName).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { item.sourceName },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = cineColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Sleek iOS-Proportioned Continue Watching Landscape Card (208.dp x 114.dp media stage).
 */
@Composable
fun ContinueWatchingCard(
    history: WatchHistoryEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val progress = if (history.durationMs > 0L) {
        (history.positionMs.toFloat() / history.durationMs.toFloat()).coerceIn(0.03f, 1f)
    } else 0.15f
    val shape = cineColors.cardShape(16.dp)

    Box(modifier = modifier.width(208.dp)) {
        if (cineColors.isAnime) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 2.5.dp, y = 2.5.dp)
                    .clip(shape)
                    .background(cineColors.celShadowColor)
            )
        }
        Surface(
            onClick = onClick,
            shape = shape,
            color = cineColors.cardSurface,
            shadowElevation = if (!cineColors.isDark && !cineColors.isAnime) 4.dp else 0.dp,
            border = BorderStroke(
                width = if (cineColors.isAnime) 1.2.dp else cineColors.borderWidth,
                color = if (cineColors.isAnime) cineColors.accentSecondary.copy(alpha = 0.50f) else cineColors.hairlineBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .tactilePressScale(0.96f)
                .testTag("continue_card_${history.vodKey}")
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                ) {
                    CinemaPosterArtwork(
                        posterUrl = history.posterUrl,
                        localDrawableName = history.localDrawableName,
                        contentDescription = history.title,
                        fallbackSeed = history.vodKey.hashCode(),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.44f))
                                )
                            )
                    )
                    LiquidGlassOrb(
                        onClick = onClick,
                        size = 38.dp,
                        darkGlassOverride = true,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "继续播放",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                            .background(Color.White.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(cineColors.accentPrimary)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = history.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = cineColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = history.episodeName.ifBlank { "正片" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = cineColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = cineColors.accentPrimary
                    )
                }
            }
        }
    }
}
