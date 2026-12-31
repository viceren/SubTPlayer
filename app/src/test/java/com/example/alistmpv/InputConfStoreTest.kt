package com.example.alistmpv

import com.example.alistmpv.ui.player.InputConfStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class InputConfStoreTest {
    @Test
    fun savesAndReadsInputConfUnderConfigDir() {
        val dir = java.nio.file.Files.createTempDirectory("input-conf").toFile()
        val configDir = File(dir, "mpv")
        assertTrue(InputConfStore.save(configDir, "MBTN_RIGHT_DBL seek 10"))
        val file = InputConfStore.fileFor(configDir)
        assertTrue(file.exists())
        assertEquals("MBTN_RIGHT_DBL seek 10\n", InputConfStore.read(configDir))
        val summary = InputConfStore.summary(configDir)
        assertTrue("summary=$summary", (summary.startsWith("已配置 ") && summary.endsWith(" 字节")) || summary.startsWith("Configured ("))
        dir.deleteRecursively()
    }

    @Test
    fun blankContentDeletesInputConf() {
        val dir = java.nio.file.Files.createTempDirectory("input-conf").toFile()
        InputConfStore.save(dir, "MBTN_MID_DBL cycle pause")
        val configured = InputConfStore.summary(dir)
        assertTrue(configured.startsWith("已配置 ") || configured.startsWith("Configured ("))
        assertTrue(InputConfStore.save(dir, "   "))
        assertFalse(InputConfStore.fileFor(dir).exists())
        val empty = InputConfStore.summary(dir)
        assertTrue(empty == "未配置" || empty == "Not configured")
        dir.deleteRecursively()
    }
}
