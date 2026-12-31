package com.example.alistmpv.ui.player

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.alistmpv.prefs.AppText

/** 播放器底部工具栏工具 id（顺序与显隐可在 设置 → 播放器布局 中自定义）。 */
enum class PlayerToolId(val id: String, val labelZh: String, val labelEn: String) {
    EPISODES("episodes", "选择分集", "Episodes"),
    ROTATE("rotate", "屏幕旋转", "Rotate screen"),
    DECODER("decoder", "解码器", "Decoder"),
    CAST("cast", "投屏", "Cast"),
    HDR("hdr", "HDR 屏幕输出", "HDR output"),
    AUDIO("audio", "音轨", "Audio track"),
    EQUALIZER("equalizer", "均衡器", "Equalizer"),
    SUBTITLE("subtitle", "字幕", "Subtitles"),
    BOOKMARK("bookmark", "书签", "Bookmarks"),
    SPEED("speed", "播放速度", "Playback speed"),
    BACKGROUND("background", "后台播放", "Background play"),
    REPEAT("repeat", "重复模式", "Repeat mode"),
    SHUFFLE("shuffle", "随机播放", "Shuffle"),
    ZOOM("zoom", "视频缩放", "Video zoom"),
    CLIP("clip", "视频剪辑", "Video clip"),
    FRC("frc", "运动补帧", "Frame interpolation"),
    FRAME_NAV("frame_nav", "帧导航", "Frame navigation"),
    ASPECT("aspect", "宽高比", "Aspect ratio"),
    PIP("pip", "画中画", "Picture-in-picture"),
    LOCK("lock", "锁定控制", "Lock controls"),
    MORE("more", "更多选项", "More options");

    val label: String get() = AppText.t(labelZh, labelEn)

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
