package com.example.alistmpv

import com.example.alistmpv.ui.player.MpvConfStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MpvConfStoreTest {
    @Test
    fun savesAndReadsMpvConfUnderConfigDir() {
        val dir = java.nio.file.Files.createTempDirectory("mpv-conf").toFile()
        val configDir = File(dir, "mpv")
        assertTrue(MpvConfStore.save(configDir, "profile=gpu-hq"))
        assertTrue(MpvConfStore.fileFor(configDir).exists())
        assertEquals("profile=gpu-hq\n", MpvConfStore.read(configDir))
        val configured = MpvConfStore.summary(configDir)
        assertTrue(configured.startsWith("已配置 ") || configured.startsWith("Configured ("))
        dir.deleteRecursively()
    }

    @Test
    fun blankContentDeletesMpvConf() {
        val dir = java.nio.file.Files.createTempDirectory("mpv-conf").toFile()
        MpvConfStore.save(dir, "opengl-pbo=no")
        assertTrue(MpvConfStore.save(dir, ""))
        assertFalse(MpvConfStore.fileFor(dir).exists())
        val empty = MpvConfStore.summary(dir)
        assertTrue(empty == "未配置" || empty == "Not configured")
        dir.deleteRecursively()
    }
}
