package com.example.alistmpv.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.alistmpv.domain.danmu.DanmakuItem
import kotlin.math.abs

/**
 * 弹幕层（M4）：按当前播放进度把 DanmakuItem 画成自右向左的滚动文字，
 * 支持字号/不透明度/停留时长/显示区域/同屏上限（对应原版弹幕样式设置）。
 */
@Composable
fun DanmakuOverlay(
    items: List<DanmakuItem>,
    positionMs: Long,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    textSizeSp: Float = 18f,
    opacity: Float = 1f,
    durationOnScreenMs: Long = 6000L,
    area: Float = 0.6f,
    maxCount: Int = 120
) {
    if (!enabled || items.isEmpty()) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val laneHeight = textSizeSp * density * 1.4f
        val lanes = maxOf(1, (size.height * area.coerceIn(0.3f, 1f) / laneHeight).toInt())
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = textSizeSp * density
            alpha = (opacity.coerceIn(0.1f, 1f) * 255).toInt()
            setShadowLayer(2f, 0f, 0f, android.graphics.Color.BLACK)
        }
        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            var drawn = 0
            for (item in items) {
                val age = positionMs - item.timeMs
                if (age < 0 || age > durationOnScreenMs) continue
                val progress = age.toFloat() / durationOnScreenMs
                val x = width - progress * (width + paint.measureText(item.text))
                val lane = (item.user.hashCode().let { if (it == Int.MIN_VALUE) 0 else abs(it) } + item.mode) % lanes
                val y = lane * laneHeight + laneHeight
                paint.color = 0xFF000000.toInt() or (item.color and 0xFFFFFF)
                nativeCanvas.drawText(item.text, x, y, paint)
                drawn++
                if (drawn >= maxCount) break
            }
        }
    }
}
