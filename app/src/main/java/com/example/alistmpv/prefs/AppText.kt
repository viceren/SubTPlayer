package com.example.alistmpv.prefs

import java.util.Locale

/**
 * 无 Context 场景（domain / repository / service）的中英文案选择，跟随应用内语言设置。
 * 语言标签由 [AppLocale.wrap] 在 Activity 创建时写入；未写入时回退系统语言。
 */
object AppText {
    @Volatile
    private var tag: String = ""

    fun update(tag: String) {
        this.tag = tag
    }

    fun isChinese(): Boolean {
        val effective = tag.ifBlank { Locale.getDefault().toLanguageTag() }.lowercase(Locale.ROOT)
        return effective.startsWith("zh")
    }

    fun t(zh: String, en: String): String = if (isChinese()) zh else en
}
