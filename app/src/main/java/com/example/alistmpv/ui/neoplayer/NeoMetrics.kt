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

/** 结合系统字体缩放、用户偏好与屏幕宽度，生成最终 Compose Density。 */
fun neoAdaptiveDensity(base: Density, uiScalePercent: Int, widthDp: Int): Density {
    val factor = (uiScalePercent / 100f) * neoScreenScale(widthDp)
    return Density(
        density = base.density * factor,
        fontScale = base.fontScale * factor
    )
}
