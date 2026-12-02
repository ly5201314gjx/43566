package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.components.PosterVodCard
import com.example.ui.theme.LocalCineColors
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "explore_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "全站聚合搜索",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cineColors.textPrimary
                    )
                    Text(
                        text = "并行检索 $enabledSourceCount 个已启用影视 API 源",
                        style = MaterialTheme.typography.bodySmall,
                        color = cineColors.textSecondary
                    )
                }
                Surface(
                    onClick = { showDirectPlayCard = !showDirectPlayCard },
                    shape = RoundedCornerShape(12.dp),
                    color = cineColors.cardSurface,
                    border = BorderStroke(1.dp, cineColors.hairlineBorder),
                    modifier = Modifier.testTag("toggle_direct_url_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = cineColors.accentSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("直链播放", style = MaterialTheme.typography.labelLarge, color = cineColors.textPrimary)
                    }
                }
            }
        }

        // Direct M3U8 / MP4 stream quick player
        if (showDirectPlayCard) {
            item(key = "direct_url_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cineColors.cardSurface,
                    border = BorderStroke(1.dp, cineColors.accentSecondary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("万能流媒体直链播放 (M3U8 / MP4 / DASH)", style = MaterialTheme.typography.titleSmall, color = cineColors.textPrimary)
                        OutlinedTextField(
                            value = directTitleText,
                            onValueChange = { directTitleText = it },
                            placeholder = { Text("影片标题 (选填)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = directUrlText,
                            onValueChange = { directUrlText = it },
                            placeholder = { Text("粘贴 https://...m3u8 或 .mp4 直链") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("direct_url_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onPlayDirectUrl(directTitleText, directUrlText) },
                                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("direct_url_play_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("立即解码播放", fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = {
                                directTitleText = "Mux 4K HLS 测试流"
                                directUrlText = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                            }) {
                                Text("填入示例")
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item(key = "search_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("搜索电影、剧集、动漫、演员...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "清除")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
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
                Button(
                    onClick = { onSearch(searchState.query) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("aggregate_search_button")
                ) {
                    Text("搜索", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Quick Hot Keywords
        item(key = "hot_tags") {
            Column {
                Text("快捷热词", style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("科幻", "动漫", "钢铁之泪", "星海", "4K", "悬疑", "动作").forEach { kw ->
                        Surface(
                            onClick = { onSearch(kw) },
                            shape = RoundedCornerShape(10.dp),
                            color = cineColors.cardSurface,
                            border = BorderStroke(1.dp, cineColors.hairlineBorder)
                        ) {
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.labelLarge,
                                color = cineColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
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
                        Text("本地搜索历史", style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
                        TextButton(onClick = onClearHistory) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("清空")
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = cineColors.accentPrimary)
                        Spacer(Modifier.height(10.dp))
                        Text("正在并行检索所有启用片源...", style = MaterialTheme.typography.bodySmall, color = cineColors.textSecondary)
                    }
                }
            }
        } else if (searchState.hasSearched) {
            item(key = "results_count") {
                Text(
                    text = "聚合结果 (${searchState.results.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = cineColors.textPrimary
                )
            }
            if (searchState.results.isEmpty()) {
                item(key = "empty_search") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cineColors.cardSurface,
                        border = BorderStroke(1.dp, cineColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "未找到匹配影片，可尝试更换关键词或在「片源」页启用更多 MacCMS API 站点。",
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
