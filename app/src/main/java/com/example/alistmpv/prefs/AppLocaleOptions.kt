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
        AppLocaleOption("ar", "العربية", translated = true),
        AppLocaleOption("bn", "বাংলা", translated = true),
        AppLocaleOption("da", "Dansk", translated = true),
        AppLocaleOption("de", "Deutsch", translated = true),
        AppLocaleOption("es", "Español", translated = true),
        AppLocaleOption("fr", "Français", translated = true),
        AppLocaleOption("hi", "हिन्दी", translated = true),
        AppLocaleOption("hu", "Magyar", translated = true),
        AppLocaleOption("id", "Bahasa Indonesia", translated = true),
        AppLocaleOption("it", "Italiano", translated = true),
        AppLocaleOption("ja", "日本語", translated = true),
        AppLocaleOption("ko", "한국어", translated = true),
        AppLocaleOption("nl", "Nederlands", translated = true),
        AppLocaleOption("pl", "Polski", translated = true),
        AppLocaleOption("pt-BR", "Português (Brasil)", translated = true),
        AppLocaleOption("ro", "Română", translated = true),
        AppLocaleOption("ru", "Русский", translated = true),
        AppLocaleOption("sv", "Svenska", translated = true),
        AppLocaleOption("th", "ไทย", translated = true),
        AppLocaleOption("tr", "Türkçe", translated = true),
        AppLocaleOption("uk", "Українська", translated = true),
        AppLocaleOption("vi", "Tiếng Việt", translated = true)
    )

    fun labelFor(tag: String): String = ALL.firstOrNull { it.tag == tag }?.label ?: tag

    fun isTranslated(tag: String): Boolean =
        ALL.firstOrNull { it.tag == tag }?.translated ?: (tag.isBlank())
}
