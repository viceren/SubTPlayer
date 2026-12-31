package com.example.alistmpv.ui.neoplayer

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.alistmpv.prefs.AppLocale
import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.prefs.TraditionalChinese
import java.util.Locale

/**
 * 应用内双语文案：根据 UiPreferences.appLocale（跟随系统 / zh-CN / en-US）选择中/en。
 * 设置根页已使用 values/values-en 的 stringResource，这里覆盖其余页面硬编码文案。
 */
object NeoL10n {
    @Volatile
    private var cachedTag: String = ""

    enum class Script {
        SIMPLIFIED, TRADITIONAL, ENGLISH, GERMAN, JAPANESE, FRENCH, SPANISH,
        RUSSIAN, PORTUGUESE, ITALIAN, KOREAN, ARABIC, BENGALI, DANISH, HINDI,
        HUNGARIAN, INDONESIAN, DUTCH, POLISH, ROMANIAN, SWEDISH, THAI, TURKISH,
        UKRAINIAN, VIETNAMESE
    }

    private data class Resolved(val tag: String, val script: Script)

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

    private fun resolve(context: android.content.Context): Resolved {
        val tag = tag(context)
        val effective = tag.ifBlank { Locale.getDefault().toLanguageTag() }
        val lower = effective.lowercase()
        val script = when {
            lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-hant") ||
                lower.contains("-tw") || lower.contains("-hk") || lower.contains("-hant") -> Script.TRADITIONAL
            lower.startsWith("zh") -> Script.SIMPLIFIED
            lower.startsWith("de") -> Script.GERMAN
            lower.startsWith("ja") -> Script.JAPANESE
            lower.startsWith("fr") -> Script.FRENCH
            lower.startsWith("es") -> Script.SPANISH
            lower.startsWith("ru") -> Script.RUSSIAN
            lower.startsWith("pt") -> Script.PORTUGUESE
            lower.startsWith("it") -> Script.ITALIAN
            lower.startsWith("ko") -> Script.KOREAN
            lower.startsWith("ar") -> Script.ARABIC
            lower.startsWith("bn") -> Script.BENGALI
            lower.startsWith("da") -> Script.DANISH
            lower.startsWith("hi") -> Script.HINDI
            lower.startsWith("hu") -> Script.HUNGARIAN
            lower.startsWith("id") -> Script.INDONESIAN
            lower.startsWith("nl") -> Script.DUTCH
            lower.startsWith("pl") -> Script.POLISH
            lower.startsWith("ro") -> Script.ROMANIAN
            lower.startsWith("sv") -> Script.SWEDISH
            lower.startsWith("th") -> Script.THAI
            lower.startsWith("tr") -> Script.TURKISH
            lower.startsWith("uk") -> Script.UKRAINIAN
            lower.startsWith("vi") -> Script.VIETNAMESE
            lower.startsWith("en") -> Script.ENGLISH
            else -> Script.ENGLISH
        }
        return Resolved(effective, script)
    }

    fun script(context: android.content.Context): Script = resolve(context).script

    fun t(context: android.content.Context, zh: String, en: String): String {
        val resolved = resolve(context)
        return when (resolved.script) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> TraditionalChinese.convert(zh, resolved.tag)
            else -> AppText.lookup(resolved.script.name, zh) ?: en
        }
    }

    fun t(context: android.content.Context, zh: String, tw: String, en: String): String {
        val s = script(context)
        return when (s) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> tw
            else -> AppText.lookup(s.name, zh) ?: en
        }
    }

    fun t(context: android.content.Context, zh: String, tw: String, en: String, de: String): String {
        val s = script(context)
        return when (s) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> tw
            Script.GERMAN -> de
            else -> AppText.lookup(s.name, zh) ?: en
        }
    }

    fun t(context: android.content.Context, zh: String, tw: String, en: String, de: String, ja: String, fr: String, es: String): String {
        val s = script(context)
        return when (s) {
            Script.SIMPLIFIED -> zh
            Script.TRADITIONAL -> tw
            Script.ENGLISH -> en
            Script.GERMAN -> de
            Script.JAPANESE -> ja
            Script.FRENCH -> fr
            Script.SPANISH -> es
            Script.RUSSIAN, Script.PORTUGUESE, Script.ITALIAN, Script.KOREAN,
            Script.ARABIC, Script.BENGALI, Script.DANISH, Script.HINDI,
            Script.HUNGARIAN, Script.INDONESIAN, Script.DUTCH, Script.POLISH,
            Script.ROMANIAN, Script.SWEDISH, Script.THAI, Script.TURKISH,
            Script.UKRAINIAN, Script.VIETNAMESE ->
                AppText.lookup(s.name, zh) ?: en
        }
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
