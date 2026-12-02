package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppThemeStyle
import com.example.data.local.FavoriteEntity
import com.example.data.local.VideoSourceEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.VodItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HeroCoverflowCarousel
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassOrb
import com.example.ui.components.PosterVodCard
import com.example.ui.components.RankedPosterVodCard
import com.example.ui.components.ThemeAtmosphereCanvas
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape
import com.example.ui.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    sources: List<VideoSourceEntity>,
    watchHistory: List<WatchHistoryEntity>,
    favorites: List<FavoriteEntity>,
    currentTheme: AppThemeStyle,
    onSelectSource: (VideoSourceEntity) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onSwitchToOpenBuiltIn: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenThemeSwitcher: () -> Unit,
    onOpenDetail: (VodItem) -> Unit,
    onPlayDirectly: (VodItem) -> Unit,
    onToggleFavorite: (VodItem) -> Unit,
    onResumeHistory: (WatchHistoryEntity) -> Unit,
    onLoadMore: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var sourceDropdownExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 114.dp)
        ) {
            // Pure Iconic Liquid Glass Top Bar (no redundant brand/header text)
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        LiquidGlassCapsule(
                            onClick = { sourceDropdownExpanded = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("home_source_switcher")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudQueue,
                                    contentDescription = null,
                                    tint = cineColors.accentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = homeState.activeSource?.name ?: "片源",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cineColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "选择片源",
                                    tint = cineColors.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = sourceDropdownExpanded,
                            onDismissRequest = { sourceDropdownExpanded = false },
                            containerColor = cineColors.cardSurface
                        ) {
                            sources.filter { it.isEnabled }.forEach { src ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = src.name,
                                                color = if (src.id == homeState.activeSource?.id) cineColors.accentPrimary else cineColors.textPrimary,
                                                fontWeight = if (src.id == homeState.activeSource?.id) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (src.latencyMs >= 0) {
                                                Text(
                                                    text = "${src.latencyMs}ms",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cineColors.speedGreen
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        sourceDropdownExpanded = false
                                        onSelectSource(src)
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassOrb(
                            onClick = onOpenThemeSwitcher,
                            size = 42.dp,
                            modifier = Modifier.testTag("home_theme_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "主题 (${currentTheme.displayName})",
                                tint = cineColors.accentPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        LiquidGlassOrb(
                            onClick = onOpenSearch,
                            size = 42.dp,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "搜索",
                                tint = cineColors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Category Pills
            if (homeState.categories.isNotEmpty()) {
                item(key = "categories") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        itemsIndexed(homeState.categories, key = { _, it -> it.id }) { idx, cat ->
                            val selected = cat.id == homeState.selectedCategoryId
                            val selectedBg = if (cineColors.isAnime) {
                                cineColors.badgePalette[idx % cineColors.badgePalette.size]
                            } else {
                                cineColors.accentPrimary
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCategory(cat.id) },
                                label = {
                                    Text(
                                        text = cat.name,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = cineColors.tagShape(cineColors.chipCornerRadius + 2.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = cineColors.cardSurface,
                                    labelColor = cineColors.textSecondary,
                                    selectedContainerColor = selectedBg,
                                    selectedLabelColor = Color.White
                                ),
                                border = BorderStroke(
                                    cineColors.borderWidth,
                                    if (selected) selectedBg else cineColors.hairlineBorder
                                )
                            )
                        }
                    }
                }
            }

            // Loading / Error States
            if (homeState.isLoading && homeState.items.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = cineColors.accentPrimary, strokeWidth = 3.dp)
                    }
                }
            } else if (homeState.errorMessage != null && homeState.items.isEmpty()) {
                item(key = "error") {
                    Surface(
                        shape = cineColors.cardShape(),
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(homeState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = cineColors.textPrimary)
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onSwitchToOpenBuiltIn,
                                    colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("切至开放4K直连") }
                                OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重试")
                                }
                            }
                        }
                    }
                }
            }

            // 3D Overlap Perspective Hero Carousel + 3D Flip
            if (homeState.items.isNotEmpty()) {
                item(key = "hero_coverflow") {
                    HeroCoverflowCarousel(
                        items = homeState.items,
                        favorites = favorites,
                        onPlayClick = onPlayDirectly,
                        onDetailClick = onOpenDetail,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }

            // Continue Watching Rail
            if (watchHistory.isNotEmpty()) {
                item(key = "continue_watching_section") {
                    Spacer(Modifier.height(24.dp))
                    SectionHeading(title = "继续观看")
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(watchHistory.take(10), key = { it.vodKey }) { hist ->
                            ContinueWatchingCard(history = hist, onClick = { onResumeHistory(hist) })
                        }
                    }
                }
            }

            // TOP Rank Overlapping Rail
            if (homeState.items.isNotEmpty()) {
                item(key = "top_ranked_rail") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeading(
                        title = when {
                            cineColors.isAnime -> "人气番剧榜"
                            cineColors.isMinimal -> "精选榜单"
                            else -> "影院热播榜"
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(homeState.items.take(10), key = { _, it -> "rank_${it.vodKey}" }) { idx, vod ->
                            RankedPosterVodCard(
                                rank = idx + 1,
                                item = vod,
                                onClick = { onOpenDetail(vod) }
                            )
                        }
                    }
                }

                // 3-Column Cinema Grid
                item(key = "catalog_header") {
                    Spacer(Modifier.height(26.dp))
                    SectionHeading(title = "全部片库")
                    Spacer(Modifier.height(10.dp))
                }

                val rows = homeState.items.chunked(3)
                items(rows.size, key = { "grid_row_$it" }) { rowIdx ->
                    val rowItems = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        rowItems.forEach { vod ->
                            PosterVodCard(
                                item = vod,
                                onClick = { onOpenDetail(vod) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                if (homeState.currentPage < homeState.pageCount) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassCapsule(
                                onClick = if (!homeState.isLoading) onLoadMore else null,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (homeState.isLoading) "加载中..." else "加载更多 (${homeState.currentPage}/${homeState.pageCount})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cineColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    val cineColors = LocalCineColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!cineColors.isMinimal) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(17.dp)
                    .background(cineColors.accentPrimary, RoundedCornerShape(2.dp))
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = cineColors.textPrimary
        )
    }
}
