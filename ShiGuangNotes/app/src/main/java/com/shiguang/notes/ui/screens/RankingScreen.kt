package com.shiguang.notes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.shiguang.notes.data.Note
import com.shiguang.notes.ui.RankingViewModel
import com.shiguang.notes.ui.Routes
import com.shiguang.notes.ui.theme.AccentBlossom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val rankDateFmt = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)

/** 落花榜：花数降序，无花不榜；点击条目看详情 */
@Composable
fun RankingScreen(nav: NavHostController? = null) {
    val vm: RankingViewModel = viewModel()
    val ranking by vm.ranking.collectAsState()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {

        Column(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "落 花 榜",
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                "心之所向，落英成榜",
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (ranking.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        BlossomOutline,
                        contentDescription = null,
                        tint = AccentBlossom.copy(alpha = 0.7f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "尚无一瓣落花\n去漫游里送一朵花吧",
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Serif,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.6
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(ranking.size, key = { ranking[it].id }) { i ->
                    var showDetail by remember { mutableStateOf(false) }
                    RankingRow(
                        rank = i + 1,
                        note = ranking[i],
                        onClick = { showDetail = true }
                    )
                    if (showDetail) {
                        RankingDetail(
                            note = ranking[i],
                            vm = vm,
                            onDismiss = { showDetail = false },
                            onEdit = { id ->
                                showDetail = false
                                nav?.navigate("${Routes.EDIT}?noteId=$id")
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 榜单详情弹窗：复用共享 NoteDetailDialog，只可查看 / 编辑，不提供送花入口。
 */
@Composable
private fun RankingDetail(
    note: Note,
    vm: RankingViewModel,
    onDismiss: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val current by vm.observeNote(note.id).collectAsState(initial = note)
    val n = current ?: note
    val categoryName by vm.observeCategoryName(n.id).collectAsState(initial = null)
    val tagNames by vm.observeTagNames(n.id).collectAsState(initial = emptyList())
    NoteDetailDialog(
        note = n,
        categoryName = categoryName,
        tagNames = tagNames,
        bloomed = n.hearts > 0,
        showBloomButton = false,
        onDismiss = onDismiss,
        onEdit = { onEdit(n.id) }
    )
}

@Composable
private fun RankingRow(rank: Int, note: Note, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RankNumber(rank)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    note.content,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Serif,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    rankDateFmt.format(Date(note.createdAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    BlossomFilled,
                    contentDescription = null,
                    tint = AccentBlossom,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "×${note.hearts}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Serif,
                    color = AccentBlossom
                )
            }
        }
    }
}

/**
 * 名次：统一用数字 1、2、3、4…，不以花充名次。
 * 前三名落花色衬线加粗 + 浅圆底托；其余淡墨数字。
 */
@Composable
private fun RankNumber(rank: Int) {
    if (rank <= 3) {
        Box(
            Modifier
                .size(36.dp)
                .background(AccentBlossom.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                rank.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                color = AccentBlossom
            )
        }
    } else {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Text(
                rank.toString(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
