package com.shiguang.notes.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shiguang.notes.ui.theme.AccentBlossom
import kotlin.math.cos
import kotlin.math.sin

/**
 * 送花按钮：独立点击热区。
 * - 漫游（[enabled] 随互斥状态）：只显示空/实花，绝不显示数字；同次遭遇已送花则点击无效。
 * - 落花榜详情：[enabled] 恒为可点，每次点击花数 +1，无互斥。
 * [showCount] 为 true 时在花旁显示「× 数量」（仅榜单条目用，按钮本身不用）。
 */
@Composable
fun BlossomButton(
    bloomed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showCount: Boolean = false,
    count: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    var burstKey by remember { mutableStateOf(0) }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(burstKey) {
        if (burstKey == 0) return@LaunchedEffect
        scale.snapTo(0.7f)
        scale.animateTo(1.25f, tween(140))
        scale.animateTo(1f, tween(180))
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        if (burstKey > 0) {
            key(burstKey) { PetalBurst() }
        }
        IconButton(
            onClick = {
                if (!enabled) return@IconButton
                burstKey++
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            enabled = enabled,
            modifier = Modifier.scale(scale.value)
        ) {
            Icon(
                imageVector = if (bloomed) BlossomFilled else BlossomOutline,
                contentDescription = if (bloomed) "已送花" else "给这条笔记送一朵花",
                tint = if (bloomed) AccentBlossom
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showCount && count > 0) {
            Text(
                "×$count",
                style = MaterialTheme.typography.labelMedium,
                color = AccentBlossom,
                fontFamily = FontFamily.Serif,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

/** 3 片花瓣从小花处向斜上轻飘消散（纯 Compose，无依赖） */
@Composable
fun PetalBurst() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(650))
    }
    val p = progress.value
    repeat(3) { i ->
        val angle = Math.toRadians((-60.0 + i * 30.0))
        val dist = 26f * p
        Box(
            Modifier.graphicsLayer {
                translationX = (cos(angle) * dist).toFloat()
                translationY = (sin(angle) * dist).toFloat()
                alpha = 1f - p
                scaleX = 0.7f - 0.35f * p
                scaleY = 0.7f - 0.35f * p
            }
        ) {
            Icon(
                BlossomFilled,
                contentDescription = null,
                tint = AccentBlossom,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}
