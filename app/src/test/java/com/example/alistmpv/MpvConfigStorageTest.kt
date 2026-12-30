package com.example.alistmpv

import com.example.alistmpv.ui.player.MpvConfigStorage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class MpvConfigStorageTest {
    @Test
    fun localConfigFilesCollectsMpvInputAndLuaScripts() {
        val root = java.nio.file.Files.createTempDirectory("mpv-storage").toFile()
        val configDir = File(root, "mpv").apply { mkdirs() }
        File(configDir, "mpv.conf").writeText("profile=gpu-hq")
        File(configDir, "input.conf").writeText("MBTN_RIGHT_DBL seek 10")
        File(configDir, "notes.txt").writeText("ignore")
        val scripts = File(configDir, "scripts").apply { mkdirs() }
        File(scripts, "a.lua").writeText("-- a")
        File(scripts, "b.lua").writeText("-- b")
        File(scripts, "readme.txt").writeText("ignore")

        val names = MpvConfigStorage.localConfigFiles(configDir).map { it.name }
        assertEquals(listOf("mpv.conf", "input.conf", "a.lua", "b.lua"), names)
        root.deleteRecursively()
    }
}
