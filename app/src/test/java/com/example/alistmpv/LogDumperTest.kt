package com.example.alistmpv

import com.example.alistmpv.util.AppLog
import com.example.alistmpv.util.LogDumper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LogDumperTest {
    @Test
    fun appLogKeepsMostRecentEntriesAndClears() {
        AppLog.clear()
        repeat(1200) { AppLog.append("t", "line-$it") }
        val snap = AppLog.snapshot()
        assertEquals(1000, AppLog.size())
        assertFalse(snap.contains("line-0\n"))
        assertTrue(snap.contains("line-1199"))
        AppLog.clear()
        assertEquals("", AppLog.snapshot())
    }

    @Test
    fun dumpContainsSectionsAndTrimsLogcatTail() {
        val out = LogDumper.collect("app-line", "x".repeat(1000), maxLogcatBytes = 200)
        assertTrue(out.contains("===== APP LOG ====="))
        assertTrue(out.contains("app-line"))
        assertTrue(out.contains("===== LOGCAT (tail) ====="))
        assertEquals(200, out.substringAfter("===== LOGCAT (tail) =====\n").trimEnd('\n').length)

        val dir = java.nio.file.Files.createTempDirectory("log-dump").toFile()
        val file = File(File(dir, "logs").apply { mkdirs() }, "dump.txt")
        LogDumper.dumpTo(file, "app-line", "cat-line")
        assertTrue(file.readText().contains("cat-line"))
        dir.deleteRecursively()
    }
}
