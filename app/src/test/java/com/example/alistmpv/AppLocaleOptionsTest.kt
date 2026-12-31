package com.example.alistmpv

import com.example.alistmpv.prefs.AppLocaleOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLocaleOptionsTest {
    @Test
    fun includesOriginalLanguagesAndDefaults() {
        assertEquals("跟随系统", AppLocaleOptions.labelFor(""))
        assertEquals("中文 (中国)", AppLocaleOptions.labelFor("zh-CN"))
        assertEquals("中文 (台灣)", AppLocaleOptions.labelFor("zh-TW"))
        assertEquals("中文 (中國香港特別行政區)", AppLocaleOptions.labelFor("zh-HK"))
        assertEquals("English", AppLocaleOptions.labelFor("en-US"))
        assertEquals("العربية", AppLocaleOptions.labelFor("ar"))
        assertEquals("বাংলা", AppLocaleOptions.labelFor("bn"))
        assertEquals("Dansk", AppLocaleOptions.labelFor("da"))
        assertEquals("Deutsch", AppLocaleOptions.labelFor("de"))
        assertTrue(AppLocaleOptions.ALL.size >= 20)
    }

    @Test
    fun allTwentySevenLocalesAreTranslated() {
        assertEquals(27, AppLocaleOptions.ALL.size)
        assertTrue(AppLocaleOptions.ALL.all { it.translated })
        assertTrue(AppLocaleOptions.isTranslated(""))
        assertTrue(AppLocaleOptions.isTranslated("zh-CN"))
        assertTrue(AppLocaleOptions.isTranslated("en-US"))
        assertTrue(AppLocaleOptions.isTranslated("zh-TW"))
        assertTrue(AppLocaleOptions.isTranslated("zh-HK"))
        assertTrue(AppLocaleOptions.isTranslated("de"))
        assertTrue(AppLocaleOptions.isTranslated("ja"))
        assertTrue(AppLocaleOptions.isTranslated("fr"))
        assertTrue(AppLocaleOptions.isTranslated("es"))
        assertTrue(AppLocaleOptions.isTranslated("ar"))
        assertTrue(AppLocaleOptions.isTranslated("pt-BR"))
        assertTrue(AppLocaleOptions.isTranslated("vi"))
        assertFalse(AppLocaleOptions.isTranslated("xx-XX"))
    }
}
