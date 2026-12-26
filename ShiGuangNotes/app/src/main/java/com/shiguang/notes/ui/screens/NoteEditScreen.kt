package com.shiguang.notes.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.shiguang.notes.ui.BackButton
import com.shiguang.notes.ui.MAX_TAGS_PER_NOTE
import com.shiguang.notes.ui.NoteEditViewModel

/** 编辑页：新建/编辑合一（FR-1 保存 + R3.4 编辑不改保存日期） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditScreen(nav: NavHostController, noteId: Long?) {
    val vm: NoteEditViewModel = viewModel()
    val categories by vm.categories.collectAsState()
    val allTags by vm.allTags.collectAsState()
    val noteTags by vm.noteTags.collectAsState()

    var content by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var thought by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<Long?>(null) }
    var loaded by remember { mutableStateOf(noteId == null) }
    var showSavedToast by remember { mutableStateOf(false) }
    var showNewTagDialog by remember { mutableStateOf(false) }
    var tagToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tagToast) {
        if (tagToast != null) {
            kotlinx.coroutines.delay(1500)
            tagToast = null
        }
    }

    // 载入已有笔记
    LaunchedEffect(noteId) {
        vm.load(noteId)
        if (noteId != null) {
            loaded = false
        }
    }
    LaunchedEffect(vm) {
        // 等数据加载：noteId!=null 时从 DB 拉一次
    }
    // 简单加载：通过 vm 暴露的当前笔记字段
    val currentNote = vm.currentNote.collectAsState().value
    val isSaving = vm.isSaving.collectAsState().value
    LaunchedEffect(currentNote) {
        if (currentNote != null && !loaded) {
            content = currentNote.content
            source = currentNote.source.orEmpty()
            author = currentNote.author.orEmpty()
            thought = currentNote.thought.orEmpty()
            selectedCat = currentNote.categoryId
            loaded = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (noteId == null) "收一条" else "修改", fontFamily = FontFamily.Serif) },
                navigationIcon = { BackButton(nav) },
                actions = {
                    TextButton(
                        onClick = {
                            vm.save(content, source, author, thought, selectedCat) { ok ->
                                if (ok) showSavedToast = true
                            }
                        },
                        enabled = content.isNotBlank() && !isSaving
                    ) { Text(if (isSaving) "收好中…" else "收好") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = content, onValueChange = { content = it },
                label = { Text("正文 *") },
                placeholder = { Text("摘录或写下这段话…") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = source, onValueChange = { source = it },
                label = { Text("出处（选填）") },
                placeholder = { Text("如：《静静的顿河》第一卷") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = author, onValueChange = { author = it },
                label = { Text("作者（选填）") },
                placeholder = { Text("如：肖洛霍夫") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = thought, onValueChange = { thought = it },
                label = { Text("想法（选填）") },
                placeholder = { Text("当时想到什么…") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // 分类（单选）
            Text("分类（选一个）", style = MaterialTheme.typography.labelLarge)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text("未分类") }
                )
                categories.forEach { c ->
                    FilterChip(
                        selected = selectedCat == c.id,
                        onClick = { selectedCat = c.id },
                        label = { Text(c.name) }
                    )
                }
            }

            // 标签（多选 + 快捷新建，最多 3 个）
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("标签", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${noteTags.size}/3",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showNewTagDialog = true }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp)); Text(" 新建")
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allTags.forEach { t ->
                    val selected = noteTags.any { it.id == t.id }
                    val enabled = selected || noteTags.size < MAX_TAGS_PER_NOTE
                    FilterChip(
                        selected = selected,
                        enabled = enabled,
                        onClick = { vm.toggleTag(t) },
                        label = { Text(t.name) }
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }

    if (showSavedToast) {
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(1200)
            nav.popBackStack()
        }
    }

    // 轻提示（如标签满 3 个未自动选中）
    tagToast?.let {
        Box(Modifier.fillMaxSize()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp, start = 24.dp, end = 24.dp)
            ) {
                Text(
                    it,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }

    // 快捷新建标签（重名校验 + 满 3 个时仅创建不选中）
    if (showNewTagDialog) {
        var newName by remember { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            title = { Text("新建标签") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it; nameError = null },
                    singleLine = true,
                    placeholder = { Text("标签名") },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newName.trim()
                    if (name.isEmpty()) {
                        nameError = "标签名不能为空"
                        return@TextButton
                    }
                    vm.quickCreateTag(name) { _, selected ->
                        if (!selected) tagToast = "标签已创建，最多选 3 个，未自动选中"
                    }
                    showNewTagDialog = false
                }) { Text("创建") }
            },
            dismissButton = { TextButton(onClick = { showNewTagDialog = false }) { Text("取消") } }
        )
    }
}
