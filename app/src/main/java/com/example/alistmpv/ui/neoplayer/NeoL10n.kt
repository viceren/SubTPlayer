package com.example.alistmpv.ui.neoplayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.alistmpv.prefs.AppLocale
import java.util.Locale

/**
 * 应用内双语文案：根据 UiPreferences.appLocale（跟随系统 / zh-CN / en-US）选择中/en。
 * 设置根页已使用 values/values-en 的 stringResource，这里覆盖其余页面硬编码文案。
 */
object NeoL10n {
    @Volatile
    private var cachedTag: String = ""

    enum class Script { SIMPLIFIED, TRADITIONAL, ENGLISH, GERMAN, JAPANESE, FRENCH, SPANISH }

    fun tag(context: android.content.Context): String {
        val tag = AppLocale.savedTag(context)
        cachedTag = tag
        return tag
    }

    fun isEnglish(context: android.content.Context): Boolean {
        val tag = tag(context)
        if (tag.isNotBlank()) return tag.startsWith("en")
        return Locale.getDefault().language.startsWith("en")
    }

    fun script(context: android.content.Context): Script {
        val tag = tag(context)
        val effective = tag.ifBlank { Locale.getDefault().toLanguageTag() }
        val lower = effective.lowercase()
        return when {
            lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-hant") ||
                lower.contains("-tw") || lower.contains("-hk") || lower.contains("-hant") -> Script.TRADITIONAL
            lower.startsWith("zh") -> Script.SIMPLIFIED
            lower.startsWith("de") -> Script.GERMAN
            lower.startsWith("ja") -> Script.JAPANESE
            lower.startsWith("fr") -> Script.FRENCH
            lower.startsWith("es") -> Script.SPANISH
            lower.startsWith("en") -> Script.ENGLISH
            else -> Script.ENGLISH // 其余语言资源未完整翻译，暂以英文兜底
        }
    }

    fun t(context: android.content.Context, zh: String, en: String): String =
        when (script(context)) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> zh
            else -> en
        }

    fun t(context: android.content.Context, zh: String, tw: String, en: String): String =
        when (script(context)) {
            Script.TRADITIONAL -> tw
            Script.ENGLISH -> en
            Script.GERMAN -> en
            Script.JAPANESE -> en
            Script.FRENCH -> en
            Script.SPANISH -> en
            Script.SIMPLIFIED -> zh
        }

    fun t(context: android.content.Context, zh: String, tw: String, en: String, de: String): String =
        when (script(context)) {
            Script.TRADITIONAL -> tw
            Script.GERMAN -> de
            Script.ENGLISH -> en
            Script.SIMPLIFIED -> zh
            Script.JAPANESE, Script.FRENCH, Script.SPANISH -> en
        }

    fun t(context: android.content.Context, zh: String, tw: String, en: String, de: String, ja: String, fr: String, es: String): String =
        when (script(context)) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> tw
            Script.ENGLISH -> en
            Script.GERMAN -> de
            Script.JAPANESE -> ja
            Script.FRENCH -> fr
            Script.SPANISH -> es
        }
}

@Composable
fun L(zh: String, en: String): String =
    NeoL10n.t(LocalContext.current, zh, en)

@Composable
fun L(zh: String, tw: String, en: String): String =
    NeoL10n.t(LocalContext.current, zh, tw, en)

@Composable
fun L(zh: String, tw: String, en: String, de: String): String =
    NeoL10n.t(LocalContext.current, zh, tw, en, de)

@Composable
fun L(zh: String, tw: String, en: String, de: String, ja: String, fr: String, es: String): String =
    NeoL10n.t(LocalContext.current, zh, tw, en, de, ja, fr, es)
