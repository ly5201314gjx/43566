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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.FilterList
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.CatalogFilterState
import com.example.data.model.CatalogSortOrder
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
    onUpdateFilter: (CatalogFilterState) -> Unit,
    onAutoFastestSource: () -> Unit,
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
    var showFilterPanel by remember { mutableStateOf(false) }
    val displayItems = homeState.displayItems

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 114.dp)
        ) {
            // Pure Iconic Liquid Glass Top Bar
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
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = cineColors.accentPrimary, modifier = Modifier.size(16.dp))
                                        Text("自动优选最快可用源", color = cineColors.accentPrimary, fontWeight = FontWeight.Bold)
                                    }
                                },
                                onClick = {
                                    sourceDropdownExpanded = false
                                    onAutoFastestSource()
                                }
                            )
                            HorizontalDivider(color = cineColors.hairlineBorder)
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

            // Category Pills (index-safe keys prevent duplicate type_id crashes)
            if (homeState.categories.isNotEmpty()) {
                item(key = "categories") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        itemsIndexed(homeState.categories, key = { idx, it -> "cat_${idx}_${it.id}" }) { idx, cat ->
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

            // Loading / Error States with 1-Tap Fastest Source Recovery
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
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(homeState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = cineColors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onAutoFastestSource,
                                    colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("优选最快源")
                                }
                                OutlinedButton(onClick = onSwitchToOpenBuiltIn, shape = RoundedCornerShape(12.dp)) {
                                    Text("开放4K")
                                }
                                OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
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
                        itemsIndexed(watchHistory.take(10), key = { idx, it -> "hist_${idx}_${it.vodKey}" }) { _, hist ->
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
                        itemsIndexed(homeState.items.take(10), key = { idx, it -> "rank_${idx}_${it.vodKey}" }) { idx, vod ->
                            RankedPosterVodCard(
                                rank = idx + 1,
                                item = vod,
                                onClick = { onOpenDetail(vod) }
                            )
                        }
                    }
                }

                // 3-Column Cinema Grid with Multi-Dimensional Filter & Sort Bar
                item(key = "catalog_header") {
                    Spacer(Modifier.height(26.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!cineColors.isMinimal) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(17.dp)
                                        .background(cineColors.accentPrimary, RoundedCornerShape(2.dp))
                                )
                            }
                            Text(
                                text = "全部片库 (${displayItems.size})",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = cineColors.textPrimary
                            )
                        }

                        LiquidGlassCapsule(
                            onClick = { showFilterPanel = !showFilterPanel },
                            shape = CircleShape,
                            highlighted = homeState.filterState.isFiltered || showFilterPanel,
                            modifier = Modifier.testTag("home_filter_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.FilterList,
                                    contentDescription = "筛选排序",
                                    tint = if (homeState.filterState.isFiltered || showFilterPanel) Color.White else cineColors.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (homeState.filterState.isFiltered) "已筛选" else "筛选",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (homeState.filterState.isFiltered || showFilterPanel) Color.White else cineColors.textPrimary
                                )
                            }
                        }
                    }

                    if (showFilterPanel) {
                        CatalogFilterBar(
                            filter = homeState.filterState,
                            years = homeState.availableYears,
                            areas = homeState.availableAreas,
                            onUpdate = onUpdateFilter
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (displayItems.isEmpty() && homeState.filterState.isFiltered) {
                    item(key = "filter_empty") {
                        Surface(
                            shape = cineColors.cardShape(),
                            color = cineColors.cardSurface,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("当前筛选条件下暂无影片", color = cineColors.textSecondary)
                                TextButton(onClick = { onUpdateFilter(CatalogFilterState()) }) {
                                    Text("重置筛选", color = cineColors.accentPrimary)
                                }
                            }
                        }
                    }
                } else {
                    val rows = displayItems.chunked(3)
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
private fun CatalogFilterBar(
    filter: CatalogFilterState,
    years: List<String>,
    areas: List<String>,
    onUpdate: (CatalogFilterState) -> Unit
) {
    val cineColors = LocalCineColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(CatalogSortOrder.entries, key = { idx, s -> "sort_${idx}_${s.name}" }) { _, order ->
                FilterChip(
                    selected = filter.sortBy == order,
                    onClick = { onUpdate(filter.copy(sortBy = order)) },
                    label = { Text(order.label, style = MaterialTheme.typography.labelSmall) },
                    shape = cineColors.tagShape(),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cineColors.accentPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (years.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(years, key = { idx, y -> "yr_${idx}_$y" }) { _, yr ->
                    FilterChip(
                        selected = filter.year == yr,
                        onClick = { onUpdate(filter.copy(year = yr)) },
                        label = { Text(if (yr == "全部") "全部年份" else yr, style = MaterialTheme.typography.labelSmall) },
                        shape = cineColors.tagShape(),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentSecondary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        if (areas.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(areas, key = { idx, a -> "ar_${idx}_$a" }) { _, area ->
                    FilterChip(
                        selected = filter.area == area,
                        onClick = { onUpdate(filter.copy(area = area)) },
                        label = { Text(if (area == "全部") "全部地区" else area, style = MaterialTheme.typography.labelSmall) },
                        shape = cineColors.tagShape(),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cineColors.accentSecondary,
                            selectedLabelColor = Color.White
                        )
                    )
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
