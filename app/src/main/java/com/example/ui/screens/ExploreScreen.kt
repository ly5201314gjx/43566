package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.VodItem
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassOrb
import com.example.ui.components.PosterVodCard
import com.example.ui.components.ThemeAtmosphereCanvas
import com.example.ui.components.jellyPressPhysics
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape
import com.example.ui.viewmodel.SearchUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    searchState: SearchUiState,
    searchHistory: List<SearchHistoryEntity>,
    enabledSourceCount: Int,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDetail: (VodItem) -> Unit,
    onPlayDirectUrl: (title: String, url: String) -> Unit
) {
    val cineColors = LocalCineColors.current
    var directUrlText by remember { mutableStateOf("") }
    var directTitleText by remember { mutableStateOf("") }
    var showDirectPlayCard by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Immediate Search Bar + Elastic Liquid Glass Direct-Link Orb (no redundant page header)
            item(key = "search_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchState.query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("全站检索 ($enabledSourceCount 源)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "清除")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(searchState.query) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cineColors.cardSurface,
                            unfocusedContainerColor = cineColors.cardSurface,
                            focusedBorderColor = cineColors.accentPrimary,
                            unfocusedBorderColor = cineColors.hairlineBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("aggregate_search_input")
                    )

                    LiquidGlassOrb(
                        onClick = { onSearch(searchState.query) },
                        size = 46.dp,
                        highlighted = true,
                        modifier = Modifier.testTag("aggregate_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "搜索", tint = Color.White, modifier = Modifier.size(20.dp))
                    }

                    LiquidGlassOrb(
                        onClick = { showDirectPlayCard = !showDirectPlayCard },
                        size = 46.dp,
                        highlighted = showDirectPlayCard,
                        modifier = Modifier.testTag("toggle_direct_url_button")
                    ) {
                        Icon(
                            Icons.Filled.Link,
                            contentDescription = "直链播放",
                            tint = if (showDirectPlayCard) Color.White else cineColors.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Direct M3U8 / MP4 stream quick player
            if (showDirectPlayCard) {
                item(key = "direct_url_card") {
                    Surface(
                        shape = cineColors.cardShape(),
                        color = cineColors.cardSurface,
                        shadowElevation = if (cineColors.isDark) 0.dp else 3.dp,
                        border = BorderStroke(1.dp, cineColors.accentPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = directTitleText,
                                onValueChange = { directTitleText = it },
                                placeholder = { Text("标题 (选填)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = directUrlText,
                                onValueChange = { directUrlText = it },
                                placeholder = { Text("https://...m3u8 或 .mp4 直链") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("direct_url_input")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassCapsule(
                                    onClick = { onPlayDirectUrl(directTitleText, directUrlText) },
                                    shape = CircleShape,
                                    highlighted = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("direct_url_play_button")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("直链播放", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                                TextButton(onClick = {
                                    directTitleText = "Mux 4K HLS"
                                    directUrlText = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                                }) {
                                    Text("示例")
                                }
                            }
                        }
                    }
                }
            }

            // Quick Hot Keywords
            item(key = "hot_tags") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("科幻", "动漫", "钢铁之泪", "星海", "4K", "悬疑", "动作").forEach { kw ->
                        Surface(
                            onClick = { onSearch(kw) },
                            shape = if (cineColors.isAnime) cineColors.tagShape() else CircleShape,
                            color = cineColors.cardSurface,
                            shadowElevation = if (cineColors.isDark) 0.dp else 1.5.dp,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier.jellyPressPhysics(1.03f, 0.95f)
                        ) {
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = cineColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Local Search History
            if (searchHistory.isNotEmpty()) {
                item(key = "search_history") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("最近搜索", style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                            IconButton(onClick = onClearHistory, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = "清空历史", tint = cineColors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            searchHistory.forEach { entry ->
                                InputChip(
                                    selected = false,
                                    onClick = { onSearch(entry.query) },
                                    label = { Text(entry.query) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { onDeleteHistory(entry.query) },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "删除", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search Results
            if (searchState.isSearching) {
                item(key = "searching_loader") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = cineColors.accentPrimary)
                    }
                }
            } else if (searchState.hasSearched) {
                if (searchState.results.isEmpty()) {
                    item(key = "empty_search") {
                        Surface(
                            shape = cineColors.cardShape(),
                            color = cineColors.cardSurface,
                            border = BorderStroke(cineColors.borderWidth, cineColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "无匹配结果",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cineColors.textSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    val rows = searchState.results.chunked(3)
                    items(rows.size, key = { "search_row_$it" }) { idx ->
                        val chunk = rows[idx]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            chunk.forEach { vod ->
                                PosterVodCard(
                                    item = vod,
                                    onClick = { onOpenDetail(vod) },
                                    showSourceBadge = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - chunk.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
