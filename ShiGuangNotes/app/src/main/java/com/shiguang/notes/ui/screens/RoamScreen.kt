package com.shiguang.notes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.shiguang.notes.data.Note
import com.shiguang.notes.ui.Routes
import com.shiguang.notes.ui.RoamViewModel
import com.shiguang.notes.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

private val roamDateFmt = SimpleDateFormat("yyyy / M / d", Locale.CHINA)
private val roamDetailDateFmt = SimpleDateFormat("yyyy 年 M 月 d 日 HH:mm", Locale.CHINA)

/** 漫游页（FR-2）：范围选择 + 洗牌 + 无限滑动卡片（窗口保留最近 5 条） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoamScreen(nav: NavHostController) {
    val vm: RoamViewModel = viewModel()
    val scope by vm.scope.collectAsState()
    val window by vm.window.collectAsState()
    val tagMap by vm.tagMap.collectAsState()
    val categoryMap by vm.categoryMap.collectAsState()
    val tags by vm.tags.collectAsState()
    val categories by vm.categories.collectAsState()
    val mode by vm.mode.collectAsState()
    val heartedIds by vm.heartedIds.collectAsState()
    val hint by vm.hint.collectAsState()
    val resetEpoch by vm.resetEpoch.collectAsState()

    var showScopeSheet by remember { mutableStateOf(false) }
    var detailNote by remember { mutableStateOf<Note?>(null) }
    val snackbarHost = remember { SnackbarHostState() }

    // 进入页面洗牌
    LaunchedEffect(Unit) { vm.reshuffle() }

    // 刷新轻提示
    LaunchedEffect(hint) {
        hint?.let {
            snackbarHost.showSnackbar(it)
            vm.consumeHint()
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {

        // 顶部：范围选择 + 条数 + 刷新按钮
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { showScopeSheet = true }) {
                Text(
                    "范围：${scopeLabel(scope)} ▾",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.weight(1f))
            if (window.isNotEmpty()) {
                IconButton(onClick = { vm.refresh() }) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "刷新漫游笔记",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 模式切换：仅范围=全部时出现（随缘 / 移景）
        if (scope is RoamViewModel.RoamScope.All) {
            RoamModeRow(mode) { vm.setMode(it) }
        }

        // Pager 固定占据内容区（不随空/非空切换 composition，保证 pagerState 稳定）；
        // 空窗口时在其上层覆盖空状态
        Box(Modifier.fillMaxSize()) {
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(
                initialPage = 0,
                pageCount = { window.size }
            )

            // 页码变化通知 VM：向后补数据 / 向前裁剪并校正页码
            LaunchedEffect(pagerState.currentPage) {
                vm.syncToPage(pagerState.currentPage) { target ->
                    pagerState.scrollToPage(target)
                }
            }

            // 洗牌完成（进入漫游 / 切范围 / 切模式 / 刷新）后强制归位第一张，
            // 避免 PagerState 停在旧页码（幽灵「上一张」+ 无下一页的卡死态）
            LaunchedEffect(resetEpoch) {
                if (resetEpoch > 0) pagerState.scrollToPage(0)
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 16.dp
            ) { page ->
                if (page in window.indices) {
                    val note = window[page]
                    RoamCard(
                        note = note,
                        categoryName = categoryMap[note.id],
                        tagNames = tagMap[note.id].orEmpty(),
                        bloomed = note.id in heartedIds,
                        onBloom = { vm.heart(note.id) {} },
                        onClick = { detailNote = note }
                    )
                }
            }

            if (window.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "这个范围内还没有笔记\n先去收几条吧",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            "← 滑动翻看 · 点击卡片看全文 →",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        )

        SnackbarHost(
            hostState = snackbarHost,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }

    // 笔记详情弹层（R2.6）：点击卡片查看全文，想法完整展示，可跳转编辑
    detailNote?.let { note ->
        val isHearted = note.id in heartedIds
        NoteDetailDialog(
            note = note,
            categoryName = categoryMap[note.id],
            tagNames = tagMap[note.id].orEmpty(),
            bloomed = isHearted,
            bloomEnabled = !isHearted,
            onBloom = { vm.heart(note.id) {} },
            onDismiss = { detailNote = null },
            onEdit = {
                val id = note.id
                detailNote = null
                nav.navigate("${Routes.EDIT}?noteId=$id")
            }
        )
    }

    // 范围选择底部弹层：条目多时限高可滚动；分类含「未分类」
    if (showScopeSheet) {
        ModalBottomSheet(onDismissRequest = { showScopeSheet = false }) {
            Text(
                "漫游范围",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .padding(bottom = 24.dp)
            ) {
                item {
                    ScopeRow(
                        text = "全部笔记",
                        selected = scope is RoamViewModel.RoamScope.All,
                        onClick = {
                            vm.setScope(RoamViewModel.RoamScope.All)
                            showScopeSheet = false
                        }
                    )
                }

                if (tags.isNotEmpty()) {
                    item {
                        SectionLabel("按标签")
                    }
                    items(tags, key = { "tag-${it.id}" }) { t ->
                        ScopeRow(
                            text = "#${t.name}",
                            selected = scope.let { it is RoamViewModel.RoamScope.ByTag && it.tagId == t.id },
                            onClick = {
                                vm.setScope(RoamViewModel.RoamScope.ByTag(t.id, t.name))
                                showScopeSheet = false
                            }
                        )
                    }
                }

                item {
                    SectionLabel("按分类")
                }
                item {
                    ScopeRow(
                        text = "未分类",
                        selected = scope.let { it is RoamViewModel.RoamScope.ByCategory && it.categoryId == null },
                        onClick = {
                            vm.setScope(RoamViewModel.RoamScope.ByCategory(null, "未分类"))
                            showScopeSheet = false
                        }
                    )
                }
                items(categories, key = { "cat-${it.id}" }) { c ->
                    ScopeRow(
                        text = c.name,
                        selected = scope.let { it is RoamViewModel.RoamScope.ByCategory && it.categoryId == c.id },
                        onClick = {
                            vm.setScope(RoamViewModel.RoamScope.ByCategory(c.id, c.name))
                            showScopeSheet = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp)
    )
}

/** 模式切换条：随缘（普通随机）/ 移景（分类交错），纸质分段选择 */
@Composable
private fun RoamModeRow(
    mode: RoamViewModel.RoamMode,
    onMode: (RoamViewModel.RoamMode) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ModeChip(
            text = "随缘",
            selected = mode == RoamViewModel.RoamMode.SUIYUAN,
            modifier = Modifier.weight(1f),
            onClick = { onMode(RoamViewModel.RoamMode.SUIYUAN) }
        )
        ModeChip(
            text = "移景",
            selected = mode == RoamViewModel.RoamMode.YIJING,
            modifier = Modifier.weight(1f),
            onClick = { onMode(RoamViewModel.RoamMode.YIJING) }
        )
    }
}

@Composable
private fun ModeChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 0.dp else 1.dp,
        modifier = modifier.height(38.dp)
    ) {
        Box(
            Modifier.clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ScopeRow(text: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(text) },
        trailingContent = if (selected) {
            { Text("✓", color = MaterialTheme.colorScheme.primary) }
        } else null,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

private fun scopeLabel(scope: RoamViewModel.RoamScope): String = when (scope) {
    RoamViewModel.RoamScope.All -> "全部"
    is RoamViewModel.RoamScope.ByTag -> "#${scope.name}"
    is RoamViewModel.RoamScope.ByCategory -> scope.name
}

/** 分类小牌：墨棕描边，无分类时不渲染 */
@Composable
private fun CategoryBadge(name: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            name,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Serif,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** 单个标签胶囊 */
@Composable
private fun TagChip(name: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    ) {
        Text(
            "#$name",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * 分类 + 标签元信息行（FlowRow 自动换行）；
 * 两者都没有时返回 false，外层不留空白
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaRow(
    categoryName: String?,
    tagNames: List<String>,
    modifier: Modifier = Modifier
): Boolean {
    if (categoryName == null && tagNames.isEmpty()) return false
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (categoryName != null) CategoryBadge(categoryName)
        tagNames.forEach { TagChip(it) }
    }
    return true
}

/** 单张漫游卡片：纸质卡片风；内容过长时截断，点击卡片打开详情看全文 */
@Composable
private fun RoamCard(
    note: Note,
    categoryName: String?,
    tagNames: List<String>,
    bloomed: Boolean,
    onBloom: () -> Unit,
    onClick: () -> Unit
) {
    val hasThought = !note.thought.isNullOrBlank()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {

            // 顶部：出处/作者 + 想法角标
            val hasCredit = !note.source.isNullOrBlank() || !note.author.isNullOrBlank()
            if (hasCredit || hasThought) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasCredit) {
                        Text(
                            listOfNotNull(
                                note.author?.takeIf { it.isNotBlank() },
                                note.source?.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = FontFamily.Serif,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (hasThought) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Lightbulb,
                                    contentDescription = "这条笔记写有想法",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "有想法",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // 正文：卡片内不做纵向滚动（会与外层 HorizontalPager 争抢手势导致划不动），
            // 超长内容截断并提示，点击卡片进详情查看完整全文
            Text(
                note.content,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                lineHeight = MaterialTheme.typography.titleLarge.lineHeight * 1.4,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 8,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            if (note.content.lineSequence().count() > 8) {
                Text(
                    "……点击查看全文",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // 分类 + 标签
            if (MetaRow(categoryName, tagNames)) {
                Spacer(Modifier.height(8.dp))
            }

            // 想法区块：特殊底色 + 标签，卡内截断不滚动（完整内容在详情里看）
            if (hasThought) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "当时所想",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            note.thought!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontStyle = FontStyle.Italic,
                            maxLines = 4,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    roamDateFmt.format(Date(note.createdAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                // 送花独立热区：点击只送花，不会触发卡片详情
                BlossomButton(bloomed = bloomed, enabled = !bloomed, onClick = onBloom)
            }
        }
    }
}
