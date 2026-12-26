package com.shiguang.notes.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * 自绘五瓣小花矢量图（纸质感、非 emoji、零依赖）。
 * [Icon] 的 tint 会统一着色，路径本身用黑色。
 */

private const val VC = 24f
private const val C = 12f       // 视口中心
private const val PETAL_DIST = 5.8f   // 花瓣中心到花中心距离
private const val PETAL_R = 4.1f
private const val CORE_R = 2.1f

/** 生成圆心 (cx,cy)、半径 r 的圆路径字符串（两段 180° 弧） */
private fun circleD(cx: Float, cy: Float, r: Float): String =
    "M ${cx - r},$cy a $r,$r 0 1,0 ${2 * r},0 a $r,$r 0 1,0 ${-2 * r},0 z"

private val petalNodes = addPathNodes(circleD(C, C - PETAL_DIST, PETAL_R))
private val coreNodes = addPathNodes(circleD(C, C, CORE_R))

private fun buildBlossom(outline: Boolean): ImageVector {
    val fill = if (outline) null else SolidColor(Color.Black)
    val stroke = if (outline) SolidColor(Color.Black) else null
    return ImageVector.Builder(
        name = if (outline) "BlossomOutline" else "BlossomFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = VC,
        viewportHeight = VC
    ).apply {
        repeat(5) { i ->
            group(rotate = i * 72f, pivotX = C, pivotY = C) {
                addPath(
                    pathData = petalNodes,
                    fill = fill,
                    stroke = stroke,
                    strokeLineWidth = 1.3f,
                    strokeLineCap = StrokeCap.Round
                )
            }
        }
        addPath(pathData = coreNodes, fill = SolidColor(Color.Black))
    }.build()
}

/** 实心五瓣花：已送花 */
val BlossomFilled: ImageVector by lazy { buildBlossom(outline = false) }

/** 空心五瓣花（描边）：未送花 */
val BlossomOutline: ImageVector by lazy { buildBlossom(outline = true) }

/**
 * 落花榜入口图标「枝上花印」：六瓣尖卵形花 + 短花茎两片小叶。
 * 与送花（五瓣、圆瓣、无枝叶）刻意区分：瓣数 6 vs 5、瓣尖 vs 瓣圆、有枝叶。
 */
private const val BRANCH_CY = 9.6f          // 花朵中心 y

// 尖卵形花瓣（相对花心，指向正上方）：顶端尖、基部略收
private val branchPetalPath =
    "M 0,-1 C -2,-2 -2.4,-4.8 0,-8 C 2.4,-4.8 2,-2 0,-1 Z"

private val branchCorePath = circleD(C, BRANCH_CY, 1.5f)

val BlossomBranch: ImageVector by lazy {
    val petal = addPathNodes(branchPetalPath)
    val core = addPathNodes(branchCorePath)
    ImageVector.Builder(
        name = "BlossomBranch",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = VC,
        viewportHeight = VC
    ).apply {
        // 花茎（略带弧度的描边）
        addPath(
            pathData = addPathNodes("M $C,11 C 12.6,14 11.4,17.5 $C,21"),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round
        )
        // 左右两片小叶
        addPath(
            pathData = addPathNodes(
                "M $C,15.4 C 10.1,14.5 8.6,15.4 8.9,16.9 " +
                "C 10.5,17.5 11.6,16.6 $C,15.4 Z"
            ),
            fill = SolidColor(Color.Black)
        )
        addPath(
            pathData = addPathNodes(
                "M $C,18.2 C 13.9,17.2 15.4,18.1 15.1,19.6 " +
                "C 13.5,20.2 12.4,19.3 $C,18.2 Z"
            ),
            fill = SolidColor(Color.Black)
        )
        // 六瓣尖卵花
        repeat(6) { i ->
            group(rotate = i * 60f, pivotX = C, pivotY = BRANCH_CY) {
                group(translationX = C, translationY = BRANCH_CY) {
                    addPath(pathData = petal, fill = SolidColor(Color.Black))
                }
            }
        }
        addPath(pathData = core, fill = SolidColor(Color.Black))
    }.build()
}
