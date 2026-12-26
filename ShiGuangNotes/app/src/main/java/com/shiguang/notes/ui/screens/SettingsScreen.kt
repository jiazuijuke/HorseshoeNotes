package com.shiguang.notes.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.shiguang.notes.data.BackupManager
import com.shiguang.notes.ui.BackButton
import kotlinx.coroutines.launch

/** 设置页（FR-4 备份）：导出（分享面板）/ 导入（SAF 选择器，合并 or 覆盖） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var pendingImport by remember { mutableStateOf<String?>(null) }   // 已解析合法的备份 JSON
    var overwritePending by remember { mutableStateOf<String?>(null) } // 覆盖导入待确认

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    when {
                        text.isNullOrBlank() -> snackbar.showSnackbar("文件内容为空")
                        else -> {
                            BackupManager.parse(text)  // 格式校验，失败会抛异常
                            pendingImport = text
                        }
                    }
                } catch (e: Exception) {
                    snackbar.showSnackbar("不是有效的备份文件：${e.message?.take(60)}")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("备份", fontFamily = FontFamily.Serif) },
                navigationIcon = { BackButton(nav) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "笔记保存在本机。导出的 JSON 是明文，请妥善保管。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    scope.launch {
                        try {
                            val file = BackupManager.export(context)
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", file
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "保存备份到…"))
                        } catch (e: Exception) {
                            snackbar.showSnackbar("导出失败：${e.message}")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("导出备份（JSON）") }

            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("application/json", "text/*")) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("导入备份") }

            HorizontalDivider()

            Text(
                "合并导入：与现有笔记合并，重复的（保存日期+正文相同）自动跳过。\n覆盖导入：清空当前全部数据后恢复为备份内容。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // 步骤1：选择导入模式
    pendingImport?.let { text ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("选择导入方式") },
            text = { Text("合并导入：保留现有数据，跳过重复笔记\n\n覆盖导入：清空当前所有数据，完全恢复为备份内容") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            val n = BackupManager.mergeImport(context, BackupManager.parse(text))
                            snackbar.showSnackbar("合并完成，新导入 $n 条笔记")
                        } catch (e: Exception) {
                            snackbar.showSnackbar("导入失败：${e.message?.take(60)}")
                        }
                        pendingImport = null
                    }
                }) { Text("合并导入") }
            },
            dismissButton = {
                TextButton(onClick = { overwritePending = text; pendingImport = null }) {
                    Text("覆盖导入", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    // 步骤2：覆盖导入二次确认（R4.3）
    overwritePending?.let { text ->
        AlertDialog(
            onDismissRequest = { overwritePending = null },
            title = { Text("确认覆盖导入？") },
            text = { Text("当前所有笔记、分类、标签都会被删除，然后恢复为备份内容。\n\n此操作不可撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            val n = BackupManager.overwriteImport(context, BackupManager.parse(text))
                            snackbar.showSnackbar("恢复完成，共 $n 条笔记")
                        } catch (e: Exception) {
                            snackbar.showSnackbar("导入失败：${e.message?.take(60)}")
                        }
                        overwritePending = null
                    }
                }) { Text("确认覆盖", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { overwritePending = null }) { Text("取消") } }
        )
    }
}
