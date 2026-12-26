package com.shiguang.notes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 温暖纸质感 Design Token（方案 §4）
val PaperBg = Color(0xFFFAF6EF)          // 暖米白底
val PaperCard = Color(0xFFFFFDF8)        // 卡片纸白
val PaperCardAlt = Color(0xFFF3ECDF)     // 卡片纸黄
val InkPrimary = Color(0xFF3E2F23)       // 墨棕主文字
val InkSecondary = Color(0xFF8A7A68)     // 淡墨次要文字
val AccentSepia = Color(0xFF9C7A4C)      // 深褐强调
val AccentTerracotta = Color(0xFFB5654A) // 赤陶点缀（删除等）
val AccentBlossom = Color(0xFFC97B7A)    // 落花色（点心、花章，暖而不艳）
val PaperDivider = Color(0xFFE5DCCB)     // 纸纹分隔线

private val LightScheme = lightColorScheme(
    primary = AccentSepia,
    onPrimary = Color.White,
    secondary = InkSecondary,
    onSecondary = Color.White,
    tertiary = AccentTerracotta,
    onTertiary = Color.White,
    background = PaperBg,
    onBackground = InkPrimary,
    surface = PaperCard,
    onSurface = InkPrimary,
    surfaceVariant = PaperCardAlt,
    onSurfaceVariant = InkSecondary,
    outline = PaperDivider,
    error = AccentTerracotta
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFC9A87C),
    tertiary = Color(0xFFD89A94),
    onTertiary = Color(0xFF2A1A18),
    background = Color(0xFF25211C),
    onBackground = Color(0xFFE8E0D4),
    surface = Color(0xFF2E2922),
    onSurface = Color(0xFFE8E0D4),
    surfaceVariant = Color(0xFF38322A),
    onSurfaceVariant = Color(0xFFB0A694),
    outline = Color(0xFF4A4338)
)

@Composable
fun PaperTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        content = content
    )
}
