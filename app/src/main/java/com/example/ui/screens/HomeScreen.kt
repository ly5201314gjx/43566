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
import com.example.ui.components.PosterVodCard
import com.example.ui.components.RankedPosterVodCard
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.LocalCineColors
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 114.dp)
    ) {
        // Editorial iOS + Netflix Top Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "影境",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                        color = if (cineColors.isMinimal) cineColors.textPrimary else cineColors.accentPrimary
                    )

                    Box {
                        Surface(
                            onClick = { sourceDropdownExpanded = true },
                            shape = RoundedCornerShape(cineColors.chipCornerRadius + 4.dp),
                            color = cineColors.cardSurface,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier
                                .tactilePressScale(0.96f)
                                .testTag("home_source_switcher")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudQueue,
                                    contentDescription = null,
                                    tint = cineColors.accentSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = homeState.activeSource?.name ?: "切换片源",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cineColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "选择片源",
                                    tint = cineColors.textSecondary,
                                    modifier = Modifier.size(16.dp)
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
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onOpenThemeSwitcher,
                        shape = CircleShape,
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .tactilePressScale(0.92f)
                            .testTag("home_theme_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "切换主题 (${currentTheme.displayName})",
                                tint = cineColors.accentPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenSearch,
                        shape = CircleShape,
                        color = cineColors.cardSurface,
                        border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .tactilePressScale(0.92f)
                            .testTag("home_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "全站搜索",
                                tint = cineColors.textPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // Category Chips with theme-tailored pill colors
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
                            shape = RoundedCornerShape(cineColors.chipCornerRadius + 2.dp),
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = cineColors.accentPrimary, strokeWidth = 3.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "正在加载「${homeState.activeSource?.name ?: "影视源"}」...",
                            style = MaterialTheme.typography.bodySmall,
                            color = cineColors.textSecondary
                        )
                    }
                }
            }
        } else if (homeState.errorMessage != null && homeState.items.isEmpty()) {
            item(key = "error") {
                Surface(
                    shape = RoundedCornerShape(cineColors.cardCornerRadius),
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
                            ) { Text("切换开放4K直连片库") }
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

        // 3D Overlap Perspective Hero Carousel + 3D Flip Synopsis Cards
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
                EditorialSectionHeader(title = "继续观看", subtitle = "本地秒级进度同步")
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

        // Netflix-style TOP 10 Rank Overlapping Rail
        if (homeState.items.isNotEmpty()) {
            item(key = "top_ranked_rail") {
                Spacer(Modifier.height(26.dp))
                EditorialSectionHeader(
                    title = when {
                        cineColors.isAnime -> "本周人气番剧榜"
                        cineColors.isMinimal -> "精选榜单 · Top Picks"
                        else -> "今日影院 TOP 榜"
                    },
                    subtitle = "左右滑动探索"
                )
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(homeState.items.take(10), key = { _, it -> "rank_${it.vodKey}" }) { idx, vod ->
                        StaggeredReveal(index = idx) {
                            RankedPosterVodCard(
                                rank = idx + 1,
                                item = vod,
                                onClick = { onOpenDetail(vod) }
                            )
                        }
                    }
                }
            }

            // Full 3-Column Cinema Catalog
            item(key = "catalog_header") {
                Spacer(Modifier.height(26.dp))
                EditorialSectionHeader(
                    title = "全部片库",
                    subtitle = "${homeState.items.size} 部 · ${homeState.activeSource?.name.orEmpty()}"
                )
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
                        OutlinedButton(
                            onClick = onLoadMore,
                            shape = RoundedCornerShape(14.dp),
                            enabled = !homeState.isLoading
                        ) {
                            Text(if (homeState.isLoading) "加载中..." else "加载更多片源 (${homeState.currentPage}/${homeState.pageCount})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSectionHeader(
    title: String,
    subtitle: String
) {
    val cineColors = LocalCineColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!cineColors.isMinimal) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(cineColors.accentPrimary, RoundedCornerShape(2.dp))
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = cineColors.textPrimary
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = cineColors.textSecondary
            )
        }
    }
}
