package com.example.alistmpv

import com.example.alistmpv.ui.player.LuaScriptStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LuaScriptStoreTest {
    @Test
    fun safeNameStripsPathsAndAddsLuaExtension() {
        assertEquals("evil.lua", LuaScriptStore.safeName("../evil"))
        assertEquals("my_script.lua", LuaScriptStore.safeName("my:script"))
        assertEquals("demo.lua", LuaScriptStore.safeName("demo.lua"))
        assertEquals("script.lua", LuaScriptStore.safeName("  "))
    }

    @Test
    fun importListSummaryAndDeleteScript() {
        val dir = java.nio.file.Files.createTempDirectory("lua-store").toFile()
        val configDir = File(dir, "mpv")
        assertEquals("未添加 Lua 脚本", LuaScriptStore.summary(configDir))
        val file = LuaScriptStore.import(configDir, "test", "local mp = require 'mp'")
        assertNotNull(file)
        assertEquals("test.lua", file!!.name)
        assertEquals(1, LuaScriptStore.list(configDir).size)
        assertEquals("已启用 1 个 Lua 脚本", LuaScriptStore.summary(configDir))
        assertTrue(LuaScriptStore.delete(configDir, file))
        assertFalse(file.exists())
        assertEquals("未添加 Lua 脚本", LuaScriptStore.summary(configDir))
        dir.deleteRecursively()
    }

    @Test
    fun deleteRejectsFilesOutsideScriptsDir() {
        val dir = java.nio.file.Files.createTempDirectory("lua-store").toFile()
        val outside = File(dir, "outside.lua").apply { writeText("x") }
        assertFalse(LuaScriptStore.delete(File(dir, "mpv"), outside))
        assertTrue(outside.exists())
        dir.deleteRecursively()
    }
}
