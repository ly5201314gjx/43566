package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ui.components.LiquidGlassCapsule
import com.example.ui.components.LiquidGlassOrb
import com.example.ui.components.ThemeAtmosphereCanvas
import com.example.ui.components.jellyPressPhysics
import com.example.ui.theme.LocalCineColors
import com.example.ui.theme.cardShape
import com.example.ui.theme.tagShape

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
    onAutoFastestSource: () -> Unit,
    onRestoreBuiltInSources: () -> Unit,
    onImportJson: (String, () -> Unit) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit
) {
    val cineColors = LocalCineColors.current
    val context = LocalContext.current
    var editingSource by remember { mutableStateOf<VideoSourceEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        ThemeAtmosphereCanvas()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Direct Elastic Liquid Glass Action Dock
            item(key = "sources_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassCapsule(
                            onClick = {
                                editingSource = null
                                showAddSheet = true
                            },
                            shape = CircleShape,
                            highlighted = true,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("add_source_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("添加片源", fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        LiquidGlassCapsule(
                            onClick = if (!isSpeedTesting) onAutoFastestSource else null,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("auto_fastest_source_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                if (isSpeedTesting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = cineColors.accentPrimary)
                                } else {
                                    Icon(Icons.Filled.Speed, contentDescription = null, tint = cineColors.accentPrimary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isSpeedTesting) "测速中" else "优选最快",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = cineColors.textPrimary
                                )
                            }
                        }

                        LiquidGlassOrb(
                            onClick = { showImportDialog = true },
                            size = 46.dp,
                            modifier = Modifier.testTag("batch_import_button")
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = "导入导出", tint = cineColors.textPrimary, modifier = Modifier.size(19.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassCapsule(
                            onClick = if (!isSpeedTesting) onSpeedTestAll else null,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("speed_test_all_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, tint = cineColors.accentSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("全站测速 (${sources.size})", style = MaterialTheme.typography.labelMedium, color = cineColors.textPrimary)
                            }
                        }

                        LiquidGlassCapsule(
                            onClick = onRestoreBuiltInSources,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("restore_builtin_sources_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = cineColors.speedGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("补全内置片源", style = MaterialTheme.typography.labelMedium, color = cineColors.textPrimary)
                            }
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
                    runCatching {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("CineGlass Sources", json))
                    }
                    Toast.makeText(context, "已复制全部片源 JSON", Toast.LENGTH_SHORT).show()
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
        else -> "--"
    }
    val latencyColor = when {
        source.latencyMs in 0L..500L -> cineColors.speedGreen
        source.latencyMs > 500L -> cineColors.scoreAccent
        source.latencyMs == -2L -> Color(0xFFEF4444)
        else -> cineColors.textSecondary
    }

    Surface(
        onClick = onUseAsActive,
        shape = cineColors.cardShape(),
        color = cineColors.cardSurface,
        shadowElevation = if (cineColors.isDark) 0.dp else 3.dp,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else cineColors.borderWidth,
            color = if (isActive) cineColors.accentPrimary else cineColors.hairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .jellyPressPhysics(1.015f, 0.97f)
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
                        shape = cineColors.tagShape(6.dp)
                    ) {
                        Text(
                            text = when (source.sourceType) {
                                "OPEN_CURATED" -> "开放4K"
                                "MACCMS_JSON" -> "MacCMS"
                                "MACCMS_XML" -> "XML"
                                "M3U_PLAYLIST" -> "M3U8"
                                else -> source.sourceType
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cineColors.accentSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = latencyColor.copy(alpha = 0.16f),
                        shape = cineColors.tagShape(6.dp)
                    ) {
                        Text(
                            text = latencyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = latencyColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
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
                text = if (initial == null) "添加片源" else "编辑片源",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("片源名称") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_name_input")
            )

            OutlinedTextField(
                value = apiUrl,
                onValueChange = { apiUrl = it },
                label = { Text("API 地址 (https://.../api.php/provide/vod/)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("source_url_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "MACCMS_JSON" to "苹果CMS JSON",
                    "MACCMS_XML" to "苹果CMS XML",
                    "M3U_PLAYLIST" to "M3U8 播单"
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
                label = { Text("分组 (选填)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = userAgent,
                onValueChange = { userAgent = it },
                label = { Text("User-Agent (选填)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = referer,
                onValueChange = { referer = it },
                label = { Text("Referer (选填)") },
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
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = cineColors.accentPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_source_button")
            ) {
                Text("保存", fontWeight = FontWeight.Bold)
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
        title = { Text("JSON 导入 / 导出") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("导出并复制")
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
