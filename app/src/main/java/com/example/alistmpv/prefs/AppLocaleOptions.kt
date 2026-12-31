package com.example.alistmpv.prefs

/** 原版 NeoPlayer 语言选择列表（与原版 APK 语言资源对齐）。 */
data class AppLocaleOption(val tag: String, val label: String, val translated: Boolean = false)

object AppLocaleOptions {
    /** 空 tag 表示跟随系统。 */
    val ALL: List<AppLocaleOption> = listOf(
        AppLocaleOption("", "跟随系统", translated = true),
        AppLocaleOption("zh-CN", "中文 (中国)", translated = true),
        AppLocaleOption("zh-TW", "中文 (台灣)", translated = true),
        AppLocaleOption("zh-HK", "中文 (中國香港特別行政區)", translated = true),
        AppLocaleOption("en-US", "English", translated = true),
        AppLocaleOption("ar", "العربية"),
        AppLocaleOption("bn", "বাংলা"),
        AppLocaleOption("da", "Dansk"),
        AppLocaleOption("de", "Deutsch", translated = true),
        AppLocaleOption("es", "Español", translated = true),
        AppLocaleOption("fr", "Français", translated = true),
        AppLocaleOption("hi", "हिन्दी"),
        AppLocaleOption("hu", "Magyar"),
        AppLocaleOption("id", "Bahasa Indonesia"),
        AppLocaleOption("it", "Italiano"),
        AppLocaleOption("ja", "日本語", translated = true),
        AppLocaleOption("ko", "한국어"),
        AppLocaleOption("nl", "Nederlands"),
        AppLocaleOption("pl", "Polski"),
        AppLocaleOption("pt-BR", "Português (Brasil)"),
        AppLocaleOption("ro", "Română"),
        AppLocaleOption("ru", "Русский"),
        AppLocaleOption("sv", "Svenska"),
        AppLocaleOption("th", "ไทย"),
        AppLocaleOption("tr", "Türkçe"),
        AppLocaleOption("uk", "Українська"),
        AppLocaleOption("vi", "Tiếng Việt")
    )

    fun labelFor(tag: String): String = ALL.firstOrNull { it.tag == tag }?.label ?: tag

    fun isTranslated(tag: String): Boolean =
        ALL.firstOrNull { it.tag == tag }?.translated ?: (tag.isBlank())
}
