package com.shiguang.notes.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 品牌文案（改名后全局唯一真源，勿散落硬编码） */
object Brand {
    const val NAME = "马蹄铁笔记"
    const val SLOGAN = "涉足的每一片土地、见证的每一处风景，都有意义。"
}

/**
 * 品牌页眉：山形圆章 + 名称 + 衬线 slogan，纸质风。
 * 用于笔记主页顶部。
 */
@Composable
fun BrandHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Landscape,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            Brand.NAME,
            fontFamily = FontFamily.Serif,
            style = MaterialTheme.typography.titleLarge
        )
        SloganLine()
    }
}

/** 装饰线 + slogan：可单独嵌入卡片或页眉 */
@Composable
fun SloganLine(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .width(18.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
        Text(
            " ${Brand.SLOGAN} ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Serif,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center
        )
        Box(
            Modifier
                .width(18.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}
