package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.VodItem
import com.example.ui.theme.LocalCineColors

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
 * Full-bleed Netflix + iOS editorial Hero Billboard Card (static crisp presentation, no dynamic glass).
 */
@Composable
fun HeroBillboardCard(
    item: VodItem,
    isFavorite: Boolean,
    onPlayClick: () -> Unit,
    onDetailClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cineColors = LocalCineColors.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(390.dp)
            .clip(shape)
            .border(
                width = if (cineColors.isAnime) 1.5.dp else 1.dp,
                color = if (cineColors.isAnime) cineColors.accentSecondary.copy(alpha = 0.55f) else cineColors.hairlineBorder,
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

        // Cinematic bottom-heavy gradient scrim for sharp legibility across all 3 themes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.16f),
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        0.76f to Color.Black.copy(alpha = 0.80f),
                        1.0f to Color.Black.copy(alpha = 0.94f)
                    )
                )
        )

        // Top editorial badges
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = cineColors.accentPrimary,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (cineColors.isAnime) "精选番剧 · TOP" else "精选推荐",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (item.remarks.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = item.remarks,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom info & CTA stack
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
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = item.score,
                            style = MaterialTheme.typography.labelLarge,
                            color = cineColors.scoreGold
                        )
                    }
                }
                if (item.year.isNotBlank()) {
                    Text(
                        text = "· ${item.year}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (item.typeName.isNotBlank()) {
                    Text(
                        text = "· ${item.typeName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cineColors.isAnime) cineColors.accentSecondary else Color.White.copy(alpha = 0.85f)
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
            if (item.blurb.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.blurb,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (cineColors.isMinimal) Color.White else cineColors.accentPrimary,
                        contentColor = if (cineColors.isMinimal) Color(0xFF111216) else Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "立即播放",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Surface(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(48.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hero_info_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "详情",
                            tint = Color.White
                        )
                    }
                }
            }
        }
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
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .width(126.dp)
            .clickable(onClick = onClick)
            .testTag("vod_card_${item.vodId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(shape)
                .background(cineColors.cardSurface)
                .border(
                    width = if (cineColors.isAnime) 1.2.dp else 0.8.dp,
                    color = cineColors.hairlineBorder,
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

            // Bottom subtle dark gradient for badge legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )

            if (item.score.isNotBlank()) {
                Surface(
                    color = if (cineColors.isAnime) cineColors.accentPrimary else Color.Black.copy(alpha = 0.72f),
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
                    color = cineColors.accentSecondary.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.sourceName.take(6),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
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
                        .padding(horizontal = 8.dp, vertical = 6.dp)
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
        (history.positionMs.toFloat() / history.durationMs.toFloat()).coerceIn(0.02f, 1f)
    } else 0.15f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cineColors.cardSurface,
        border = BorderStroke(1.dp, cineColors.hairlineBorder),
        modifier = modifier
            .width(216.dp)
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
                        .background(Color.Black.copy(alpha = 0.28f))
                )
                Surface(
                    color = cineColors.accentPrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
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
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter),
                    color = cineColors.accentPrimary,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Text(
                    text = history.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cineColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${history.episodeName.ifBlank { "正片" }} · 已看 ${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = cineColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
