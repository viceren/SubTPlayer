package com.example.alistmpv.ui.neoplayer

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 取自原版 NeoPlayer 真机截图的配色（采样像素值）。 */
object NeoColors {
    val bg = Color(0xFFFAF8FE)
    val title = Color(0xFF505D87)
    val textDark = Color(0xFF1B1B1F)
    val textSecondary = Color(0xFF45464F)
    val textMuted = Color(0xFF74777F)
    val navSelected = Color(0xFFDDE2F7)
    val iconTint = Color(0xFF454850)
    val tile = Color(0xFFDBE2FC)
    val badge = Color(0xFFE7E7F0)
    val fab = Color(0xFFBCCAFB)
    val fabIcon = Color(0xFF1D2B5A)
    val card = Color(0xFFEDEDF5)
    val logo = Color(0xFF4B3886)
    val plexGold = Color(0xFFC9A227)
    val tonal = Color(0xFFE1E2EC)
    val folder = Color(0xFF747FA1)
    val divider = Color(0xFFE2E0E9)
    val white = Color(0xFFFFFFFF)
    val playerAccent = Color(0xFF9FB0F0)
    val playerTitle = Color(0xFFC7D0F0)
}

val NeoLightColorScheme = lightColorScheme(
    primary = NeoColors.title,
    onPrimary = Color.White,
    primaryContainer = NeoColors.tile,
    onPrimaryContainer = Color(0xFF1B2A5B),
    secondary = Color(0xFF565E71),
    onSecondary = Color.White,
    secondaryContainer = NeoColors.navSelected,
    onSecondaryContainer = Color(0xFF1B2553),
    background = NeoColors.bg,
    onBackground = NeoColors.textDark,
    surface = NeoColors.bg,
    onSurface = NeoColors.textDark,
    surfaceVariant = NeoColors.card,
    onSurfaceVariant = NeoColors.textSecondary,
    outline = Color(0xFF74777F),
    outlineVariant = NeoColors.divider
)

val NeoTextFieldStyle = TextStyle(fontSize = 16.sp, color = NeoColors.textDark)

@Suppress("unused")
val NeoAppTypography = Typography()

/**
 * 应用主题种子色（设置 → 外观 → 应用主题）：dynamic 跟随系统动态色，
 * 其余为预设种子色（lavender 淡紫默认 / ocean 海洋蓝 / mint 薄荷绿 / peach 暖橙）。
 */
fun neoColorScheme(context: Context, seed: String, dark: Boolean, amoled: Boolean): ColorScheme {
    val base = when (seed) {
        "dynamic" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (dark) darkColorScheme() else NeoLightColorScheme
        "ocean" -> if (dark) darkColorScheme(
            primary = Color(0xFF90CAF9), primaryContainer = Color(0xFF0D47A1)
        ) else NeoLightColorScheme.copy(
            primary = Color(0xFF1565C0), primaryContainer = Color(0xFFBBDEFB), secondaryContainer = Color(0xFFD6EAF8)
        )
        "mint" -> if (dark) darkColorScheme(
            primary = Color(0xFFA5D6A7), primaryContainer = Color(0xFF1B5E20)
        ) else NeoLightColorScheme.copy(
            primary = Color(0xFF2E7D32), primaryContainer = Color(0xFFC8E6C9), secondaryContainer = Color(0xFFDCEDD8)
        )
        "peach" -> if (dark) darkColorScheme(
            primary = Color(0xFFFFCC80), primaryContainer = Color(0xFFE65100)
        ) else NeoLightColorScheme.copy(
            primary = Color(0xFFEF6C00), primaryContainer = Color(0xFFFFE0B2), secondaryContainer = Color(0xFFFFE8D6)
        )
        else -> if (dark) darkColorScheme() else NeoLightColorScheme
    }
    return if (dark && amoled) base.copy(background = Color.Black, surface = Color.Black) else base
}
