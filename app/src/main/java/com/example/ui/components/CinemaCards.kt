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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
 * 3D Overlap Perspective Hero Carousel with interactive 3D Card Flip (推叠翻转画廊).
 * Swiping performs 3D perspective tilt, depth overlap scaling, and smooth pill dot morphing.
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
    val pagerState = rememberPagerState(pageCount = { featured.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 24.dp),
            pageSpacing = (-12).dp, // Negative spacing creates genuine depth overlap!
            modifier = Modifier
                .fillMaxWidth()
                .height(412.dp)
        ) { page ->
            val item = featured[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
            val scale = lerp(1f, 0.89f, absOffset)
            val alpha = lerp(1f, 0.72f, absOffset)
            val rotY = pageOffset.coerceIn(-1f, 1f) * -14f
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

        Spacer(Modifier.height(14.dp))

        // Animated iOS morphing capsule page indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(featured.size) { idx ->
                val active = pagerState.currentPage == idx
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 24.dp else 6.dp,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                    label = "hero_indicator_width"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(
                            if (active) cineColors.accentPrimary
                            else cineColors.textSecondary.copy(alpha = 0.32f)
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
    val shape = RoundedCornerShape(cineColors.cardCornerRadius + 6.dp)
    val badgeColor = cineColors.badgePalette[(rankIndex - 1) % cineColors.badgePalette.size]

    FlipCard3D(
        flipped = isFlipped,
        modifier = Modifier
            .fillMaxSize()
            .shadow(
                elevation = if (cineColors.isDark) 20.dp else 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = if (cineColors.isAnime) badgeColor.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.4f)
            ),
        front = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(cineColors.cardSurface)
                    .border(
                        width = if (cineColors.isAnime) 2.dp else cineColors.borderWidth,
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

                // Editorial multi-stop vignette scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.14f),
                                0.44f to Color.Black.copy(alpha = 0.18f),
                                0.72f to Color.Black.copy(alpha = 0.78f),
                                1.0f to Color.Black.copy(alpha = 0.95f)
                            )
                        )
                )

                // Top Row: Editorial Badge + 3D Flip Trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (cineColors.isMinimal) Color.White else badgeColor,
                            shape = RoundedCornerShape(cineColors.chipCornerRadius)
                        ) {
                            Text(
                                text = when {
                                    cineColors.isAnime -> "NO.$rankIndex 必看新番"
                                    cineColors.isMinimal -> "FEATURED · 0$rankIndex"
                                    else -> "TOP $rankIndex 精选"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = if (cineColors.isMinimal) Color(0xFF0C0C0E) else Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        if (item.remarks.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(cineColors.chipCornerRadius),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f))
                            ) {
                                Text(
                                    text = item.remarks,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // 3D Flip trigger pill
                    Surface(
                        onClick = { isFlipped = true },
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("hero_flip_button_$rankIndex")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Flip,
                                contentDescription = "翻转查看简介",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom Cinema Info & Tactile CTAs
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(18.dp)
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
                                    tint = cineColors.scoreGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = item.score,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cineColors.scoreGold
                                )
                            }
                        }
                        if (item.year.isNotBlank()) {
                            Text(
                                text = item.year,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        if (item.typeName.isNotBlank()) {
                            Text(
                                text = "· ${item.typeName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPlayClick,
                            shape = RoundedCornerShape(cineColors.chipCornerRadius + 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (cineColors.isMinimal) Color.White else cineColors.accentPrimary,
                                contentColor = if (cineColors.isMinimal) Color(0xFF0C0C0E) else Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .tactilePressScale(0.95f)
                                .testTag("hero_play_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("立即播放", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }

                        Surface(
                            onClick = onToggleFavorite,
                            shape = RoundedCornerShape(cineColors.chipCornerRadius + 4.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(46.dp)
                                .tactilePressScale(0.92f)
                                .testTag("hero_favorite_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "收藏",
                                    tint = if (isFavorite) cineColors.scoreGold else Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = onDetailClick,
                            shape = RoundedCornerShape(cineColors.chipCornerRadius + 4.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .size(46.dp)
                                .tactilePressScale(0.92f)
                                .testTag("hero_info_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Info, contentDescription = "详情", tint = Color.White)
                            }
                        }
                    }
                }
            }
        },
        back = {
            // Back Face of 3D Flip Card: Editorial Synopsis Dossier
            Surface(
                shape = shape,
                color = cineColors.cardSurface,
                border = BorderStroke(1.2.dp, cineColors.accentPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { isFlipped = false }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = cineColors.accentPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "影片档案 · 3D 背面导览",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cineColors.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = { isFlipped = false },
                                shape = CircleShape,
                                color = cineColors.cardElevated,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Flip, contentDescription = "翻转回海报", tint = cineColors.textPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = cineColors.textPrimary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.score.isNotBlank()) {
                                Text("评分 ${item.score}", style = MaterialTheme.typography.labelLarge, color = cineColors.scoreGold)
                            }
                            if (item.year.isNotBlank()) {
                                Text(item.year, style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                            }
                            if (item.area.isNotBlank()) {
                                Text(item.area, style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                            }
                        }

                        Text(
                            text = item.blurb.ifBlank { "来自 ${item.sourceName} 的精选高清片源，支持 Media3 极速解码、片头片尾自动跳过与离线缓存。" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = cineColors.textSecondary,
                            maxLines = 7,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPlayClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("立即播放", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onDetailClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Text("选集详情")
                        }
                    }
                }
            }
        }
    )
}

/**
 * Editorial TOP 10 Rank Overlapping Poster Card (Netflix + Anime Pop-Art signature).
 */
@Composable
fun RankedPosterVodCard(
    rank: Int,
    item: VodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val shape = RoundedCornerShape(cineColors.posterCornerRadius)
    val rankColor = when {
        cineColors.isAnime -> cineColors.badgePalette[(rank - 1) % cineColors.badgePalette.size]
        cineColors.isMinimal -> cineColors.textPrimary.copy(alpha = 0.85f)
        else -> cineColors.accentPrimary
    }

    Box(
        modifier = modifier
            .width(146.dp)
            .tactilePressScale(0.95f)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .padding(start = 18.dp)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.70f)
                    .clip(shape)
                    .background(cineColors.cardSurface)
                    .border(cineColors.borderWidth, cineColors.hairlineBorder, shape)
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
                        .height(48.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                )
                if (item.score.isNotBlank()) {
                    Surface(
                        color = if (cineColors.isAnime) rankColor else Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = item.score,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (cineColors.isAnime) Color.White else cineColors.scoreGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = cineColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.typeName.ifBlank { item.remarks },
                style = MaterialTheme.typography.labelSmall,
                color = cineColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Overlapping oversized editorial rank numeral
        Text(
            text = "$rank",
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 54.sp,
            color = rankColor,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 0.dp, y = (-34).dp)
        )
    }
}

@Composable
fun PosterVodCard(
    item: VodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showSourceBadge: Boolean = false
) {
    val cineColors = LocalCineColors.current
    val shape = RoundedCornerShape(cineColors.posterCornerRadius)
    val accentBadge = cineColors.badgePalette[kotlin.math.abs(item.vodId.hashCode()) % cineColors.badgePalette.size]

    Column(
        modifier = modifier
            .width(124.dp)
            .tactilePressScale(0.95f)
            .clickable(onClick = onClick)
            .testTag("vod_card_${item.vodId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(shape)
                .background(cineColors.cardSurface)
                .border(
                    width = cineColors.borderWidth,
                    color = if (cineColors.isAnime) accentBadge.copy(alpha = 0.35f) else cineColors.hairlineBorder,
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
                    .height(50.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))))
            )

            if (item.score.isNotBlank()) {
                Surface(
                    color = if (cineColors.isAnime) accentBadge else Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.score,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (cineColors.isAnime) Color.White else cineColors.scoreGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (showSourceBadge) {
                Surface(
                    color = cineColors.accentSecondary,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.sourceName.take(6),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            if (item.remarks.isNotBlank()) {
                Text(
                    text = item.remarks,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = cineColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOf(item.year, item.typeName).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { item.sourceName },
            style = MaterialTheme.typography.labelSmall,
            color = cineColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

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
    val shape = RoundedCornerShape(cineColors.cardCornerRadius)

    Surface(
        onClick = onClick,
        shape = shape,
        color = cineColors.cardSurface,
        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
        modifier = modifier
            .width(232.dp)
            .tactilePressScale(0.96f)
            .testTag("continue_card_${history.vodKey}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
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
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "继续播放",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                // Sleek flush progress rail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.5.dp)
                            .background(cineColors.accentPrimary)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = history.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = cineColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = history.episodeName.ifBlank { "正片" },
                        style = MaterialTheme.typography.labelSmall,
                        color = cineColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cineColors.accentPrimary
                )
            }
        }
    }
}
