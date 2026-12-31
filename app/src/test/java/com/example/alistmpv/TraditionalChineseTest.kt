package com.example.alistmpv

import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.prefs.TraditionalChinese
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TraditionalChineseTest {
    @Test
    fun alignedOriginalResourcesCoverCurrentStaticUi() {
        assertEquals(342, TraditionalChinese.SOURCE_KEYS.size)
        TraditionalChinese.SOURCE_KEYS.forEach { key ->
            assertTrue(TraditionalChinese.convert(key, "zh-TW").isNotBlank())
            assertTrue(TraditionalChinese.convert(key, "zh-HK").isNotBlank())
        }
    }

    @Test
    fun taiwanAndHongKongUseTheirOwnOriginalTranslations() {
        assertEquals("關閉", TraditionalChinese.convert("关闭", "zh-TW"))
        assertEquals("範圍起點", TraditionalChinese.convert("范围起点", "zh-TW"))
        assertEquals("範圍開始", TraditionalChinese.convert("范围起点", "zh-HK"))
        assertEquals("版面配置", TraditionalChinese.convert("布局", "zh-TW"))
        assertEquals("WebDAV 備份與復原", TraditionalChinese.convert("WebDAV 备份与恢复", "zh-HK"))
        assertEquals("旋轉", TraditionalChinese.convert("旋转", "zh-HK"))
        assertEquals("即時字幕", TraditionalChinese.convert("实时字幕", "zh-TW"))
        assertEquals("未映射文案", TraditionalChinese.convert("未映射文案", "zh-TW"))
    }

    @Test
    fun appTextAppliesTraditionalMapForBothRegions() {
        try {
            AppText.update("zh-TW")
            assertEquals("版面配置", AppText.t("布局", "Layout"))
            assertEquals("範圍起點", AppText.t("范围起点", "Range start"))
            assertEquals("未映射文案", AppText.t("未映射文案", "Unmapped"))

            AppText.update("zh-HK")
            assertEquals("關閉", AppText.t("关闭", "Close"))
            assertEquals("範圍開始", AppText.t("范围起点", "Range start"))
        } finally {
            AppText.update("")
        }
    }
}
