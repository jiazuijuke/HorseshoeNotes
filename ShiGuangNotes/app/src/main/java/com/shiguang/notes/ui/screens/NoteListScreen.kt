package com.shiguang.notes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.shiguang.notes.data.Category
import com.shiguang.notes.data.Note
import com.shiguang.notes.ui.BrandHeader
import com.shiguang.notes.ui.NoteListViewModel
import com.shiguang.notes.ui.Routes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFmt = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)

/** 笔记列表页（FR-3 查：搜索四字段 + 按分类筛选） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(nav: NavHostController) {
    val vm: NoteListViewModel = viewModel()
    val notes by vm.notes.collectAsState()
    val categories by vm.categories.collectAsState()
    val query by vm.searchQuery.collectAsState()
    val selectedCat by vm.selectedCategoryId.collectAsState()

    var showSearch by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Note?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { nav.navigate("${Routes.EDIT}?noteId=-1") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Filled.Add, contentDescription = "新建笔记") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {

            // 搜索 + 分类筛选条
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSearch) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { vm.searchQuery.value = it },
                        placeholder = { Text("搜正文 / 出处 / 作者 / 想法") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        trailingIcon = {
                            IconButton(onClick = { showSearch = false; vm.searchQuery.value = "" }) {
                                Icon(Icons.Filled.Delete, contentDescription = "关闭搜索", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    )
                } else {
                    // LazyRow 必须带 weight(1f)，否则它会吞掉整行全部宽度，
                    // 后面的搜索 IconButton 被挤成 0 宽，表现为「搜索栏不见了」
                    FilterChipRow(
                        categories = categories,
                        selected = selectedCat,
                        onSelect = { vm.selectedCategoryId.value = if (selectedCat == it) null else it },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { showSearch = true }) {
                        Icon(Icons.Filled.Search, contentDescription = "搜索")
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "brand") { BrandHeader() }
                if (notes.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            Modifier
                                .fillParentMaxWidth()
                                .fillParentMaxHeight()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (query.isNotBlank())
                                    "没有找到相关笔记\n换个关键词试试"
                                else
                                    "还没有笔记\n点击右下角 ＋ 收藏第一句",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Serif,
                                lineHeight = MaterialTheme.typography.titleMedium.lineHeight * 1.6
                            )
                        }
                    }
                } else {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            categoryName = categories.find { it.id == note.categoryId }?.name,
                            onClick = { nav.navigate("${Routes.EDIT}?noteId=${note.id}") },
                            onDelete = { deleteTarget = note }
                        )
                    }
                }
            }
        }
    }

    // 删除二次确认（R3.5）
    deleteTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删除这条笔记？") },
            text = { Text("「${note.content.take(30)}${if (note.content.length > 30) "…" else ""}」\n\n删除后不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteNote(note.id)
                    deleteTarget = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("留下") } }
        )
    }
}

@Composable
private fun FilterChipRow(
    categories: List<Category>,
    selected: Long?,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("全部") }
            )
        }
        items(categories.size) { i ->
            val c = categories[i]
            FilterChip(
                selected = selected == c.id,
                onClick = { onSelect(c.id) },
                label = { Text(c.name) }
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: Note, categoryName: String?,
    onClick: () -> Unit, onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                note.content,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Serif,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    buildString {
                        if (categoryName != null) append("[$categoryName] ")
                        if (!note.author.isNullOrBlank()) append(note.author)
                        if (!note.source.isNullOrBlank()) append(if (isNotEmpty()) " · " else "").append(note.source)
                    }.ifEmpty { " " },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    dateFmt.format(Date(note.createdAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Filled.Delete, contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
