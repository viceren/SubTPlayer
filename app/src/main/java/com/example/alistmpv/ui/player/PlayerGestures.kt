package com.example.alistmpv.ui.player

/** 手势操作时屏幕中央的反馈提示。 */
sealed interface GestureHint {
    data class Seek(val deltaSeconds: Double, val targetSeconds: Double) : GestureHint
    data class Brightness(val percent: Int) : GestureHint
    data class Volume(val percent: Int) : GestureHint
    data class Speed(val speed: Float) : GestureHint
    data class Zoom(val percent: Int) : GestureHint
}
