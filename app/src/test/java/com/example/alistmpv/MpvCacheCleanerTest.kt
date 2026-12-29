package com.example.alistmpv

import com.example.alistmpv.ui.player.MpvCacheCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MpvCacheCleanerTest {
    @Test
    fun dirSizeAndDeleteRecursively() {
        val root = java.nio.file.Files.createTempDirectory("mpv-cache").toFile()
        val sub = File(root, "mpv/shader").apply { mkdirs() }
        File(sub, "a.bin").writeBytes(ByteArray(1024))
        File(root, "mpv/b.txt").writeText("hello")
        assertEquals(1029L, MpvCacheCleaner.dirSize(File(root, "mpv")))
        val freed = MpvCacheCleaner.deleteRecursively(File(root, "mpv"))
        assertEquals(1029L, freed)
        assertFalse(File(root, "mpv").exists())
        assertEquals(0L, MpvCacheCleaner.dirSize(File(root, "mpv")))
        root.deleteRecursively()
    }

    @Test
    fun formatsSizes() {
        assertEquals("0 B", MpvCacheCleaner.formatSize(0))
        assertEquals("1.0 KB", MpvCacheCleaner.formatSize(1024))
        assertEquals("1.00 MB", MpvCacheCleaner.formatSize(1024L * 1024L))
        assertTrue(MpvCacheCleaner.formatSize(1024L * 1024L * 1024L).endsWith("GB"))
    }
}
