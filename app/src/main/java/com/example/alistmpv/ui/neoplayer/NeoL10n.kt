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

    fun t(context: android.content.Context, zh: String, en: String): String =
        if (isEnglish(context)) en else zh
}

@Composable
fun L(zh: String, en: String): String =
    NeoL10n.t(LocalContext.current, zh, en)
