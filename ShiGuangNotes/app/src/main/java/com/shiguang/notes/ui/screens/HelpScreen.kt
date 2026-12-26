package com.shiguang.notes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.shiguang.notes.ui.BackButton
import com.shiguang.notes.ui.Brand
import com.shiguang.notes.ui.SloganLine
import kotlinx.coroutines.launch

/**
 * 内嵌使用说明页（「管理」页进入）。
 * 只讲怎么用，不涉及下载安装；末尾固定为「版本更新说明」。
 * 维护约定：每次发版必须在此追加该版本条目（见 AGENTS.md / docs 说明）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(nav: NavHostController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("使用说明", fontFamily = FontFamily.Serif) },
                navigationIcon = { BackButton(nav) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { IntroCard() }
            item { AuthorCard() }
            item {
                SectionCard(
                    icon = Icons.Filled.EditNote,
                    title = "记下一条笔记"
                ) {
                    StepText(1, "在「笔记」页点右下角的 ＋，进入记录页。")
                    StepText(2, "写正文（必填，多长都可以）；可补充出处、作者。")
                    StepText(3, "「想法」里随手写读到这句时的感受。")
                    StepText(4, "选一个分类、挂几个标签（都可以跳过），点右上角「收好」。")
                }
            }
            item {
                SectionCard(
                    icon = Icons.AutoMirrored.Filled.ManageSearch,
                    title = "查找与管理"
                ) {
                    Bullet("点顶部分类条，按分类筛选；再点一次取消。")
                    Bullet("点 🔍 搜索，正文、出处、作者、想法四个字段都会被搜到。")
                    Bullet("点笔记卡片可修改：保存日期不变，更新时间单独记录。")
                    Bullet("点卡片上的 🗑 删除，会先请你二次确认。")
                }
            }
            item {
                SectionCard(
                    icon = Icons.Filled.AutoStories,
                    title = "漫游：与旧笔记重逢"
                ) {
                    Bullet("左右滑动卡片随机翻看，可以一直往后翻、没有尽头；往前翻只保留最近 5 条。")
                    Bullet("点右上角「范围」可只漫游某个分类（含未分类）或某个标签；点刷新图标可换一批。")
                    Bullet("范围为「全部」时可选择漫游方式：随缘=随机翻看；移景=相邻两条笔记分属不同分类。若笔记只在一个分类下，会自动用随缘。")
                    Bullet("遇到喜欢的笔记，点卡片右下角的小花送一朵花；同一次翻到只能送一次。漫游时不显示花的数量，只看花是空还是满。")
                    Bullet("卡片会显示分类与标签；长内容自动截断，点卡片打开详情查看完整正文、想法与出处作者。")
                    Bullet("带想法的笔记有「💡 有想法」角标，想法收在「当时所想」区块。")
                    Bullet("详情里点「编辑」可直接修改这条笔记。")
                }
            }
            item {
                SectionCard(
                    icon = Icons.Filled.Favorite,
                    title = "落花榜"
                ) {
                    Bullet("底部导航点「落花榜」即可查看，与漫游同级。")
                    Bullet("收到花的笔记才上榜：花数越多排越前；花数相同的，先记下的排前面；从没收到花的笔记不显示。")
                    Bullet("点榜单条目可打开详情，查看完整内容；详情里只可查看、不送花。")
                    Bullet("想清空所有花数：到「管理」页点「重置落花榜」，会先请你二次确认，清空后无法恢复。")
                }
            }
            item {
                SectionCard(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "分类与标签"
                ) {
                    Bullet("在「管理」页新建、重命名、删除分类和标签。")
                    Bullet("一条笔记最多一个分类（像书架），最多挂 3 个标签（像关键词）。")
                    Bullet("分类、标签不能重名（含重命名）；删除分类或标签不会删掉笔记，只会让笔记脱离它。")
                }
            }
            item {
                SectionCard(
                    icon = Icons.Filled.Backup,
                    title = "备份与恢复"
                ) {
                    Bullet("建议定期在「管理 → 备份与恢复」导出备份。JSON 是明文，请妥善保管。")
                    Bullet("合并导入：保留现有内容，重复笔记自动跳过。")
                    Bullet("覆盖导入：清空后完整恢复，需二次确认，操作不可撤销。")
                }
            }
            item {
                SectionCard(icon = Icons.Filled.Lightbulb, title = "免责声明与使用提醒") {
                    Bullet("请只记录有权使用的内容。系统备份受设备设置影响，分享目标可能联网。")
                    Bullet("导出的 JSON 包含笔记原文。请先核验备份，优先合并导入。覆盖中断可能丢失数据。")
                    Bullet("许可与声明全文随包附在 assets/legal 中。反馈时请勿发送真实笔记。")
                }
            }
            item { VersionHistoryCard() }
            item {
                Text(
                    "${Brand.NAME} v1.5.0 · 轻记录 · 慢重温 · 纸质感",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun IntroCard() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "欢迎使用${Brand.NAME}",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif
            )
            Text(
                "用最低的成本保存文字碎片，用随机漫游的方式与旧笔记重逢。\n" +
                    "无需联网或注册账号。笔记保存在本机，系统备份取决于设备设置。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            SloganLine(Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun SectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun StepText(step: Int, text: String) {
    Row(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$step",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            "·",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(16.dp)
        )
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

/** 关于作者卡片：衬线标题 + 整齐分行；小红书号可一键复制 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthorCard() {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun copyId(label: String, value: String) {
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(value))
        scope.launch { snackbar.showSnackbar("已复制$label：$value") }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "关于作者",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
            Text(
                "作者：假醉丶（的AI）",
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = FontFamily.Serif
            )
            Spacer(Modifier.height(10.dp))
            val accountLabel = "小红书号"
            val accountId = "2914963372"
            AuthorIdRow(
                label = accountLabel,
                value = accountId,
                onCopy = { copyId(accountLabel, accountId) }
            )
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun AuthorIdRow(label: String, value: String, onCopy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$label：",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("复制", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun VersionHistoryCard() {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "版本更新说明",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            VersionEntry(
                version = "v1.5.2",
                items = listOf(
                    "独立版本与旧版数据分开。可通过 JSON 备份手动迁移笔记。",
                    "关于作者更新为可复制的小红书号，补充了明文备份提醒。"
                )
            )
            VersionEntry(
                version = "v1.5.1",
                items = listOf(
                    "修复笔记列表页搜索栏消失、无法搜索的问题。",
                    "修复新建笔记时连续点击「收好」会保存多条相同笔记的问题；保存过程中按钮显示「收好中…」且不可再点，一次操作只会保存一条。"
                )
            )
            VersionEntry(
                version = "v1.5.0",
                items = listOf(
                    "漫游范围为「全部」时新增两种方式：随缘（随机翻看）与移景（相邻两条笔记分属不同分类），在范围下方切换。",
                    "笔记只属于一个分类时，移景会自动使用随缘方式并给出提示。",
                    "漫游卡片与详情页新增送花，每点一次花数加一；同一次翻到只能送一次，漫游过程中不显示花数。",
                    "新增「落花榜」：按花数为笔记排名，没有花的笔记不上榜。"
                )
            )
            VersionEntry(
                version = "v1.4.0",
                items = listOf(
                    "无笔记时的提示文字改为屏幕中央居中显示。",
                    "漫游范围列表支持上下滑动，标签和分类再多也能全部选到，并补充「未分类」选项。",
                    "分类、标签不能再创建同名项（含重命名），重名会给出提示。",
                    "每条笔记最多添加 3 个标签。",
                    "漫游页新增刷新按钮，点击即重新刷新并洗牌当前范围的笔记。",
                    "漫游不再有尽头：一直往后翻会持续出现笔记，往前翻只保留最近看过的 5 条。",
                    "漫游卡片显示所属分类与标签；详情页同时显示作者、出处、分类与标签，排版更清晰。",
                    "修复漫游卡片划不动的问题：长文改为截断、点击看全文，并修复笔记较少时翻页死锁。"
                )
            )
            VersionEntry(
                version = "v1.3.0",
                items = listOf(
                    "应用更名为「马蹄铁笔记」，全量更新界面品牌名称与启动图标。",
                    "新增 slogan「涉足的每一片土地、见证的每一处风景，都有意义。」，展示于笔记主页与使用说明页。"
                )
            )
            VersionEntry(
                version = "v1.2.0",
                items = listOf(
                    "应用内新增「使用说明」，可在「管理」页随时查看。"
                )
            )
            VersionEntry(
                version = "v1.1.0",
                items = listOf(
                    "漫游时长笔记可在卡片内滚动，并可点击卡片查看完整详情。",
                    "带想法的笔记新增「💡 有想法」标注。",
                    "修复覆盖导入报错、无法完成恢复的问题。"
                )
            )
            VersionEntry(
                version = "v1.0.0",
                items = listOf(
                    "首个版本：笔记保存、随机漫游、笔记管理、分类标签、JSON 备份。"
                )
            )
        }
    }
}

@Composable
private fun VersionEntry(version: String, items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            version,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        items.forEach {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "–",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(16.dp)
                )
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
