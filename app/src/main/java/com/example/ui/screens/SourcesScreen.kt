package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.VideoSourceEntity
import com.example.ui.theme.LocalCineColors

@Composable
fun SourcesScreen(
    sources: List<VideoSourceEntity>,
    activeSourceId: Long?,
    isSpeedTesting: Boolean,
    onSelectDefault: (VideoSourceEntity) -> Unit,
    onToggleEnabled: (VideoSourceEntity, Boolean) -> Unit,
    onSaveSource: (VideoSourceEntity, () -> Unit) -> Unit,
    onDeleteSource: (VideoSourceEntity) -> Unit,
    onSpeedTestSingle: (VideoSourceEntity) -> Unit,
    onSpeedTestAll: () -> Unit,
    onImportJson: (String, () -> Unit) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit
) {
    val cineColors = LocalCineColors.current
    val context = LocalContext.current
    var editingSource by remember { mutableStateOf<VideoSourceEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sources_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "多协议影视 API 源中心",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cineColors.textPrimary
                )
                Text(
                    text = "兼容苹果CMS v10 (JSON / XML) 与 M3U8 播单 · 全部源数据纯本地 Room 存储",
                    style = MaterialTheme.typography.bodySmall,
                    color = cineColors.textSecondary
                )

                // Action Row: Add Source, Speed Test All, Batch Import/Export
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            editingSource = null
                            showAddSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("add_source_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("添加片源", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSpeedTestAll,
                        enabled = !isSpeedTesting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("speed_test_all_button")
                    ) {
                        if (isSpeedTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSpeedTesting) "测速中" else "一键测速")
                    }

                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("batch_import_button")
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = "批量导入导出", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        items(sources, key = { it.id }) { source ->
            val isActive = source.id == activeSourceId || source.isDefault
            SourceCardItem(
                source = source,
                isActive = isActive,
                onUseAsActive = { onSelectDefault(source) },
                onToggleEnabled = { onToggleEnabled(source, it) },
                onTestSpeed = { onSpeedTestSingle(source) },
                onEdit = {
                    editingSource = source
                    showAddSheet = true
                },
                onDelete = { onDeleteSource(source) }
            )
        }
    }

    if (showAddSheet) {
        AddEditSourceBottomSheet(
            initial = editingSource,
            onSave = { entity ->
                onSaveSource(entity) { showAddSheet = false }
            },
            onDismiss = { showAddSheet = false }
        )
    }

    if (showImportDialog) {
        BatchJsonImportExportDialog(
            onImport = { raw ->
                onImportJson(raw) { showImportDialog = false }
            },
            onRequestExport = { callback ->
                onExportJson { json ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("CineGlass Sources", json))
                    Toast.makeText(context, "已复制全部本地影视源 JSON 到剪贴板", Toast.LENGTH_SHORT).show()
                    callback(json)
                }
            },
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun SourceCardItem(
    source: VideoSourceEntity,
    isActive: Boolean,
    onUseAsActive: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onTestSpeed: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cineColors = LocalCineColors.current
    val latencyLabel = when {
        source.latencyMs >= 0L -> "${source.latencyMs}ms"
        source.latencyMs == -2L -> "超时"
        else -> "未测速"
    }
    val latencyColor = when {
        source.latencyMs in 0L..500L -> cineColors.speedGreen
        source.latencyMs > 500L -> cineColors.scoreGold
        source.latencyMs == -2L -> Color(0xFFEF4444)
        else -> cineColors.textSecondary
    }

    Surface(
        onClick = onUseAsActive,
        shape = RoundedCornerShape(18.dp),
        color = cineColors.cardSurface,
        border = BorderStroke(
            width = if (isActive) 1.8.dp else 1.dp,
            color = if (isActive) cineColors.accentPrimary else cineColors.hairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_item_${source.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "当前主源",
                            tint = cineColors.accentPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = source.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cineColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Switch(
                    checked = source.isEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = source.apiUrl,
                style = MaterialTheme.typography.labelSmall,
                color = cineColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = cineColors.cardElevated,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = when (source.sourceType) {
                                "OPEN_CURATED" -> "开放4K直连"
                                "MACCMS_JSON" -> "MacCMS JSON"
                                "MACCMS_XML" -> "MacCMS XML"
                                "M3U_PLAYLIST" -> "M3U8 播单"
                                else -> source.sourceType
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cineColors.accentSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = latencyColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = latencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = latencyColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (source.isBuiltIn) {
                        Text("内置", style = MaterialTheme.typography.labelSmall, color = cineColors.textSecondary)
                    }
                }

                Row {
                    IconButton(onClick = onTestSpeed, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = "测速", tint = cineColors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    if (source.sourceType != "OPEN_CURATED") {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = cineColors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "删除", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditSourceBottomSheet(
    initial: VideoSourceEntity?,
    onSave: (VideoSourceEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val cineColors = LocalCineColors.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var apiUrl by remember { mutableStateOf(initial?.apiUrl ?: "") }
    var sourceType by remember { mutableStateOf(initial?.sourceType ?: "MACCMS_JSON") }
    var groupTag by remember { mutableStateOf(initial?.groupTag ?: "自定义") }
    var userAgent by remember { mutableStateOf(initial?.customUserAgent ?: "") }
    var referer by remember { mutableStateOf(initial?.customReferer ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        contentColor = cineColors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "添加自定义影视源" else "编辑影视源",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("片源名称 (如：极速影院)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_name_input")
            )

            OutlinedTextField(
                value = apiUrl,
                onValueChange = { apiUrl = it },
                label = { Text("API 接口地址 (https://.../api.php/provide/vod/)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_url_input")
            )

            Text("协议类型", style = MaterialTheme.typography.labelLarge, color = cineColors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "MACCMS_JSON" to "苹果CMS JSON",
                    "MACCMS_XML" to "苹果CMS XML",
                    "M3U_PLAYLIST" to "M3U8 直播/播单"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = sourceType == code,
                        onClick = { sourceType = code },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = groupTag,
                onValueChange = { groupTag = it },
                label = { Text("分组标签 (选填)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = userAgent,
                onValueChange = { userAgent = it },
                label = { Text("自定义 User-Agent (选填)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = referer,
                onValueChange = { referer = it },
                label = { Text("自定义 Referer 防盗链头 (选填)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val entity = (initial ?: VideoSourceEntity(
                        name = name,
                        apiUrl = apiUrl,
                        sourceType = sourceType
                    )).copy(
                        name = name,
                        apiUrl = apiUrl,
                        sourceType = sourceType,
                        groupTag = groupTag.ifBlank { "自定义" },
                        customUserAgent = userAgent.trim(),
                        customReferer = referer.trim()
                    )
                    onSave(entity)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_source_button")
            ) {
                Text("保存至本地数据库", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BatchJsonImportExportDialog(
    onImport: (String) -> Unit,
    onRequestExport: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var jsonInput by remember { mutableStateOf("") }
    val cineColors = LocalCineColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cineColors.cardSurface,
        title = { Text("JSON 批量导入 / 导出片源") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "支持标准 JSON 数组或 TVBox 风格 {\"sites\":[{\"name\":\"...\",\"api\":\"https://...\"}]} 格式。",
                    style = MaterialTheme.typography.bodySmall,
                    color = cineColors.textSecondary
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("[{\"name\":\"示例源\",\"apiUrl\":\"https://...\"}]") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onRequestExport { exported -> jsonInput = exported } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("导出当前全部片源并复制")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(jsonInput) },
                enabled = jsonInput.isNotBlank()
            ) {
                Text("导入")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
