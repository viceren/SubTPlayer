package com.example.alistmpv.ui.neoplayer

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * 屏幕宽度自适应：对齐原版 NeoPlayer 在不同尺寸屏幕上的显示比例。
 *
 * 基准（1.0f）为 360–840dp 宽的设备（含折叠内屏 724dp，原版在此宽度下即使用紧凑字号）；
 * 超窄屏（<360dp）略微收紧避免溢出，超宽屏（>840dp）温和放大至 1.15 倍，避免平板上元素过小。
 * 用户的「应用界面缩放」偏好在此基础上再相乘。
 */
fun neoScreenScale(widthDp: Int): Float = when {
    widthDp <= 320 -> 0.88f
    widthDp < 360 -> 0.88f + (widthDp - 320) * (0.12f / 40f)
    widthDp <= 840 -> 1.0f
    else -> 1.0f + (widthDp - 840).coerceAtMost(440) * (0.15f / 440f)
}

fun neoScaleFactor(uiScalePercent: Int, widthDp: Int): Float =
    (uiScalePercent.coerceIn(50, 200) / 100f) * neoScreenScale(widthDp)

/**
 * 结合用户界面缩放偏好与屏幕宽度，生成最终 Compose Density。
 * 注意：Compose 的 sp 换算像素时会计算 density * fontScale，因此这里只缩放 density，
 * 保留 base.fontScale（系统字体缩放）；若 fontScale 也乘 factor，文字会按 factor² 放大并挤压布局。
 */
fun neoAdaptiveDensity(base: Density, uiScalePercent: Int, widthDp: Int): Density {
    val factor = neoScaleFactor(uiScalePercent, widthDp)
    return Density(
        density = base.density * factor,
        fontScale = base.fontScale
    )
}

/** 密度缩放后的有效逻辑宽度（dp），用于判断紧凑布局阈值。 */
fun neoEffectiveWidthDp(widthDp: Int, uiScalePercent: Int): Int =
    (widthDp / neoScaleFactor(uiScalePercent, widthDp)).roundToInt()
