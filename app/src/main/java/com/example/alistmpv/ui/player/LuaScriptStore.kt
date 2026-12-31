package com.example.alistmpv.ui.player

import java.io.File

/** mpv Lua 脚本目录管理（filesDir/mpv/scripts 下的 .lua 文件，mpv 启动时自动加载）。 */
object LuaScriptStore {
    const val DIR_NAME = "scripts"

    fun dirFor(configDir: File): File = File(configDir, DIR_NAME)

    fun safeName(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_")
            .trim()
        val withExt = when {
            base.isBlank() -> "script.lua"
            base.endsWith(".lua", ignoreCase = true) -> base
            else -> "$base.lua"
        }
        return withExt.take(80)
    }

    fun list(configDir: File): List<File> {
        val dir = dirFor(configDir)
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".lua", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
    }

    fun summary(configDir: File): String = when (val n = list(configDir).size) {
        0 -> com.example.alistmpv.prefs.AppText.t("未添加 Lua 脚本", "No Lua scripts")
        1 -> com.example.alistmpv.prefs.AppText.t("已启用 1 个 Lua 脚本", "1 Lua script enabled")
        else -> com.example.alistmpv.prefs.AppText.t("已启用 $n 个 Lua 脚本", "$n Lua scripts enabled")
    }

    fun import(configDir: File, rawName: String, content: String): File? = runCatching {
        val dir = dirFor(configDir).apply { mkdirs() }
        val file = File(dir, safeName(rawName))
        file.writeText(content)
        file
    }.getOrNull()

    fun delete(configDir: File, file: File): Boolean = runCatching {
        val dir = dirFor(configDir).canonicalFile
        val target = file.canonicalFile
        if (target.parentFile == dir && target.name.endsWith(".lua", ignoreCase = true)) target.delete() else false
    }.getOrDefault(false)
}
