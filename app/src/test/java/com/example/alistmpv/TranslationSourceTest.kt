package com.example.alistmpv

import com.example.alistmpv.repository.ai.TranslationEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationSourceTest {
    @Test
    fun autoUsesDetectedLanguageWhenSupported() {
        assertEquals("fr", TranslationEngine.resolveOfflineSource("auto", "zh", "fr"))
        assertEquals("ja", TranslationEngine.resolveOfflineSource("auto", "zh", "ja"))
        assertEquals("zh", TranslationEngine.resolveOfflineSource("auto", "en", "zh"))
    }

    @Test
    fun autoFallsBackToChineseEnglishPair() {
        // 未检测出语言 / 检测为不支持语言 / 检测结果与目标相同
        assertEquals("en", TranslationEngine.resolveOfflineSource("auto", "zh", null))
        assertEquals("en", TranslationEngine.resolveOfflineSource("auto", "zh", "th"))
        assertEquals("en", TranslationEngine.resolveOfflineSource("auto", "zh", "zh"))
        assertEquals("zh", TranslationEngine.resolveOfflineSource("auto", "en", "en"))
    }

    @Test
    fun explicitSourceOverridesDetection() {
        assertEquals("ja", TranslationEngine.resolveOfflineSource("日语", "zh", "fr"))
        // 显式源语言与目标相同视为无效，继续按检测结果/回退
        assertEquals("fr", TranslationEngine.resolveOfflineSource("中文", "zh", "fr"))
        assertEquals("en", TranslationEngine.resolveOfflineSource("中文", "zh", null))
    }
}
