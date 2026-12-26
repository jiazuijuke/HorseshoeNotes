package com.shiguang.notes.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.shiguang.notes.data.Category
import com.shiguang.notes.data.Tag
import com.shiguang.notes.ui.ManageViewModel
import kotlinx.coroutines.launch

/** 管理页（FR-5）：分类与标签的创建/重命名/删除 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageScreen(nav: NavHostController) {
    val vm: ManageViewModel = viewModel()
    val categories by vm.categories.collectAsState()
    val tags by vm.tags.collectAsState()
    val catCounts by vm.noteCountByCategory.collectAsState()

    var showResetRanking by remember { mutableStateOf(false) }
    val manageCoroutine = rememberCoroutineScope()
    val manageSnackbar = remember { SnackbarHostState() }

    var showNewCategory by remember { mutableStateOf(false) }
    var showNewTag by remember { mutableStateOf(false) }
    var renameCategory by remember { mutableStateOf<Category?>(null) }
    var renameTag by remember { mutableStateOf<Tag?>(null) }
    var deleteCategory by remember { mutableStateOf<Category?>(null) }
    var deleteTag by remember { mutableStateOf<Tag?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("分类", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                TextButton(onClick = { showNewCategory = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(" 新建分类")
                }
            }
        }
        if (categories.isEmpty()) {
            item {
                Text(
                    "还没有分类。分类像书架，一条笔记最多放一个。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(categories.size) { i ->
            val c = categories[i]
            val count = catCounts[c.id] ?: 0
            ListItem(
                headlineContent = { Text(c.name) },
                supportingContent = { Text("$count 条笔记") },
                trailingContent = {
                    Row {
                        IconButton(onClick = { renameCategory = c }) {
                            Icon(Icons.Filled.Edit, "重命名", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleteCategory = c }) {
                            Icon(Icons.Filled.Delete, "删除", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("标签", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
                TextButton(onClick = { showNewTag = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(" 新建标签")
                }
            }
        }
        if (tags.isEmpty()) {
            item {
                Text(
                    "还没有标签。标签像关键词，一条笔记可以挂多个。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(tags.size) { i ->
            val t = tags[i]
            ListItem(
                headlineContent = { Text("#${t.name}") },
                trailingContent = {
                    Row {
                        IconButton(onClick = { renameTag = t }) {
                            Icon(Icons.Filled.Edit, "重命名", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleteTag = t }) {
                            Icon(Icons.Filled.Delete, "删除", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
        item {
            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            TextButton(
                onClick = { nav.navigate(com.shiguang.notes.ui.Routes.HELP) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("使用说明") }
            TextButton(
                onClick = { nav.navigate(com.shiguang.notes.ui.Routes.SETTINGS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("备份与恢复") }
            TextButton(
                onClick = { showResetRanking = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("重置落花榜", color = MaterialTheme.colorScheme.error) }
            SnackbarHost(hostState = manageSnackbar, modifier = Modifier.fillMaxWidth())
        }
        item { Spacer(Modifier.height(48.dp)) }
    }

    // 重置落花榜：二次确认，明确告知不可恢复
    if (showResetRanking) {
        AlertDialog(
            onDismissRequest = { showResetRanking = false },
            title = { Text("重置落花榜？") },
            text = { Text("将清空所有笔记收到的花数，落花榜会变空。此操作无法恢复，但不会删除任何笔记。") },
            confirmButton = {
                TextButton(onClick = {
                    showResetRanking = false
                    vm.resetRanking {
                        manageCoroutine.launch { manageSnackbar.showSnackbar("落花榜已重置") }
                    }
                }) { Text("确认重置", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetRanking = false }) { Text("取消") }
            }
        )
    }

    // ---- 对话框组 ----
    NameInputDialog(
        show = showNewCategory, title = "新建分类", placeholder = "分类名，如：读书",
        onDismiss = { showNewCategory = false },
        onConfirm = { name, cb -> vm.addCategory(name, cb) }
    )
    NameInputDialog(
        show = showNewTag, title = "新建标签", placeholder = "标签名，如：战争",
        onDismiss = { showNewTag = false },
        onConfirm = { name, cb -> vm.addTag(name, cb) }
    )
    renameCategory?.let { c ->
        NameInputDialog(
            show = true, title = "重命名分类", initial = c.name, placeholder = c.name,
            onDismiss = { renameCategory = null },
            onConfirm = { name, cb -> vm.renameCategory(c.id, name, cb) }
        )
    }
    renameTag?.let { t ->
        NameInputDialog(
            show = true, title = "重命名标签", initial = t.name, placeholder = t.name,
            onDismiss = { renameTag = null },
            onConfirm = { name, cb -> vm.renameTag(t.id, name, cb) }
        )
    }
    deleteCategory?.let { c ->
        AlertDialog(
            onDismissRequest = { deleteCategory = null },
            title = { Text("删除分类「${c.name}」？") },
            text = { Text("分类下的笔记不会被删除，会转为「未分类」。") },
            confirmButton = {
                TextButton(onClick = { vm.deleteCategory(c); deleteCategory = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteCategory = null }) { Text("取消") } }
        )
    }
    deleteTag?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTag = null },
            title = { Text("删除标签「#${t.name}」？") },
            text = { Text("笔记本身不受影响，只是不再带这个标签。") },
            confirmButton = {
                TextButton(onClick = { vm.deleteTag(t); deleteTag = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTag = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun NameInputDialog(
    show: Boolean, title: String, placeholder: String, initial: String = "",
    onDismiss: () -> Unit, onConfirm: (String, (Boolean, String?) -> Unit) -> Unit
) {
    if (!show) return
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                singleLine = true,
                placeholder = { Text(placeholder) },
                isError = error != null,
                supportingText = error?.let { { Text(it) } }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(name) { ok, err ->
                        if (ok) onDismiss() else error = err
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("确定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
