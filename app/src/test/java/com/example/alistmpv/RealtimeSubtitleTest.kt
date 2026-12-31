package com.example.alistmpv

import com.example.alistmpv.repository.ai.RealtimeSubtitle
import com.example.alistmpv.repository.ai.SubtitleTranslationCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RealtimeSubtitleTest {
    @Test
    fun modeCyclesThroughOffTranslationBilingual() {
        assertEquals(RealtimeSubtitle.Mode.TRANSLATION, RealtimeSubtitle.nextMode("off"))
        assertEquals(RealtimeSubtitle.Mode.BILINGUAL, RealtimeSubtitle.nextMode("translation"))
        assertEquals(RealtimeSubtitle.Mode.OFF, RealtimeSubtitle.nextMode("bilingual"))
        assertEquals(RealtimeSubtitle.Mode.OFF, RealtimeSubtitle.modeOf("unknown"))
    }

    @Test
    fun targetLanguageCyclesAndWraps() {
        assertEquals("English", RealtimeSubtitle.nextTarget("中文"))
        assertEquals("中文", RealtimeSubtitle.nextTarget(RealtimeSubtitle.TARGETS.last()))
        assertEquals("中文", RealtimeSubtitle.nextTarget("not-a-language"))
    }

    @Test
    fun formatCombinesOriginalAndTranslation() {
        assertEquals("", RealtimeSubtitle.format(RealtimeSubtitle.Mode.OFF, "Hello", "你好"))
        assertEquals("你好", RealtimeSubtitle.format(RealtimeSubtitle.Mode.TRANSLATION, " Hello ", " 你好 "))
        assertEquals("Hello\n你好", RealtimeSubtitle.format(RealtimeSubtitle.Mode.BILINGUAL, "Hello", "你好"))
        assertEquals("Hello", RealtimeSubtitle.format(RealtimeSubtitle.Mode.TRANSLATION, "Hello", ""))
        assertEquals("你好", RealtimeSubtitle.format(RealtimeSubtitle.Mode.BILINGUAL, "", "你好"))
        assertEquals("", RealtimeSubtitle.format(RealtimeSubtitle.Mode.BILINGUAL, "  ", ""))
    }

    @Test
    fun translationCacheNormalizesKeysAndEvictsOldEntries() {
        val cache = SubtitleTranslationCache(maxEntries = 2)
        cache.put(" Hello   world ", "你好世界")
        assertEquals("你好世界", cache.get("Hello world"))
        cache.put("one", "一")
        cache.put("two", "二")
        assertNull(cache.get("Hello world"))
        assertEquals("二", cache.get("two"))
        cache.clear()
        assertNull(cache.get("two"))
    }
}
