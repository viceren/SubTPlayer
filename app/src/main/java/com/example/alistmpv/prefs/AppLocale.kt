package com.example.alistmpv.prefs

import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

/** 应用内语言切换（设置 → 切换语言）：在 Activity.attachBaseContext 中包裹首选语言。 */
object AppLocale {
    /** 同步读取已保存语言标签（DataStore 首值），失败/未设置时返回 ""（跟随系统）。 */
    fun savedTag(context: Context): String = runCatching {
        runBlocking { UiPreferences(context.applicationContext).appLocale.first() }
    }.getOrDefault("")

    fun wrap(context: Context, tag: String): Context {
        AppText.update(tag)
        if (tag.isBlank()) return context
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}
