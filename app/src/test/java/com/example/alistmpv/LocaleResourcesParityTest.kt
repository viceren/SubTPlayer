package com.example.alistmpv

import com.example.alistmpv.prefs.AppLocaleOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 校验 27 项语言列表与 res/values-* 资源目录一一对应，且每个语言文件键集与默认中文一致。 */
class LocaleResourcesParityTest {

    private fun qualifierFor(tag: String): String = when (tag) {
        "", "zh-CN" -> "values"
        "zh-TW" -> "values-zh-rTW"
        "zh-HK" -> "values-zh-rHK"
        "en-US" -> "values-en"
        "id" -> "values-in"
        "pt-BR" -> "values-pt-rBR"
        else -> "values-$tag"
    }

    private fun stringKeys(file: File): Set<String> =
        Regex("""<string\s+name="([^"]+)"""").findAll(file.readText())
            .map { it.groupValues[1] }
            .toSet()

    @Test
    fun everyLocaleHasResourceFileWithSameKeys() {
        val resDir = File("src/main/res")
        val defaultFile = File(resDir, "values/strings.xml")
        assertTrue("missing ${defaultFile.path}", defaultFile.isFile)
        val expected = stringKeys(defaultFile)
        assertTrue("default strings unexpectedly small: ${expected.size}", expected.size >= 90)

        val checked = HashSet<String>()
        for (option in AppLocaleOptions.ALL) {
            val qualifier = qualifierFor(option.tag)
            checked.add(qualifier)
            val file = File(resDir, "$qualifier/strings.xml")
            assertTrue("missing locale resource ${file.path} for tag=${option.tag}", file.isFile)
            val keys = stringKeys(file)
            assertEquals("key mismatch in $qualifier", expected, keys)
        }
        assertEquals(27, AppLocaleOptions.ALL.size)
        assertTrue("duplicate qualifier mapping", checked.size >= 25)
    }
}
