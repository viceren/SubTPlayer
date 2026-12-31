package com.example.alistmpv.repository.ai

/**
 * 播放器内实时字幕（双语/译文）显示模式与翻译缓存。
 * 原文来自 mpv `sub-text` 属性；译文由 ML Kit 离线翻译（失败时回退云端）按当前字幕条实时生成。
 */
object RealtimeSubtitle {
    enum class Mode(val key: String) {
        OFF("off"),
        TRANSLATION("translation"),
        BILINGUAL("bilingual")
    }

    val TARGETS: List<String> = listOf("中文", "English", "日本語", "한국어", "Français", "Deutsch", "Español", "Русский")

    fun modeOf(key: String): Mode =
        Mode.entries.firstOrNull { it.key == key } ?: Mode.OFF

    fun nextMode(key: String): Mode {
        val all = Mode.entries
        return all[(modeOf(key).ordinal + 1) % all.size]
    }

    fun nextTarget(current: String): String {
        val idx = TARGETS.indexOf(current)
        return TARGETS[(idx + 1).mod(TARGETS.size)]
    }

    fun normalize(text: String): String = text.replace(Regex("\\s+"), " ").trim()

    /** 组合最终显示文本；译文缺失时保留原文，避免闪空。 */
    fun format(mode: Mode, original: String, translated: String): String {
        val orig = normalize(original)
        val trans = normalize(translated)
        if (orig.isEmpty()) return trans
        if (mode == Mode.OFF) return ""
        return when {
            trans.isEmpty() -> orig
            mode == Mode.BILINGUAL -> "$orig\n$trans"
            else -> trans
        }
    }
}

/** 字幕条译文 LRU 缓存，避免同一句反复触发翻译。 */
class SubtitleTranslationCache(private val maxEntries: Int = 128) {
    private val map = object : LinkedHashMap<String, String>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(original: String): String? = map[RealtimeSubtitle.normalize(original)]

    @Synchronized
    fun put(original: String, translated: String) {
        val key = RealtimeSubtitle.normalize(original)
        if (key.isNotEmpty() && translated.isNotBlank()) map[key] = translated
    }

    @Synchronized
    fun clear() = map.clear()
}
