package com.example.alistmpv.ui.player

/** 自动播放上次视频的路径判定（纯逻辑便于单测）。 */
object AutoStartLastPlayed {
    fun shouldPlay(path: String?, exists: (String) -> Boolean): Boolean {
        val p = path?.trim().orEmpty()
        if (p.isBlank()) return false
        if (p.contains("://")) return true
        return exists(p)
    }
}
