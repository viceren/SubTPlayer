package com.example.alistmpv.ui.player

import androidx.compose.ui.graphics.vector.ImageVector

/** 播放器底部工具栏工具 id（顺序与显隐可在 设置 → 播放器布局 中自定义）。 */
enum class PlayerToolId(val id: String, val label: String) {
    EPISODES("episodes", "选择分集"),
    ROTATE("rotate", "屏幕旋转"),
    DECODER("decoder", "解码器"),
    CAST("cast", "投屏"),
    HDR("hdr", "HDR 屏幕输出"),
    AUDIO("audio", "音轨"),
    EQUALIZER("equalizer", "均衡器"),
    SUBTITLE("subtitle", "字幕"),
    BOOKMARK("bookmark", "书签"),
    SPEED("speed", "播放速度"),
    BACKGROUND("background", "后台播放"),
    REPEAT("repeat", "重复模式"),
    SHUFFLE("shuffle", "随机播放"),
    ZOOM("zoom", "视频缩放"),
    CLIP("clip", "视频剪辑"),
    FRC("frc", "运动补帧"),
    FRAME_NAV("frame_nav", "帧导航"),
    ASPECT("aspect", "宽高比"),
    PIP("pip", "画中画"),
    LOCK("lock", "锁定控制"),
    MORE("more", "更多选项");

    companion object {
        val defaultOrder: List<String> = entries.map { it.id }
        fun byId(id: String): PlayerToolId? = entries.firstOrNull { it.id == id }
    }
}

class PlayerTool(
    val id: String = "",
    val icon: ImageVector? = null,
    val text: String? = null,
    val label: String,
    val active: Boolean = false,
    val onClick: () -> Unit
)
