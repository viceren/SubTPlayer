package com.example.alistmpv.ui.player

import java.io.File

/** mpv 自定义按键绑定 input.conf 读写（位于 mpv configDir 下，播放器启动时自动加载）。 */
object InputConfStore {
    const val FILE_NAME = "input.conf"

    const val TEMPLATE = "# 双击手势自定义绑定示例（取消注释后保存，重启播放器生效）\n" +
        "# MBTN_LEFT_DBL seek -10\n" +
        "# MBTN_MID_DBL cycle pause\n" +
        "# MBTN_RIGHT_DBL seek 10\n"

    fun fileFor(configDir: File): File = File(configDir, FILE_NAME)

    fun read(configDir: File): String = runCatching {
        fileFor(configDir).takeIf { it.exists() }?.readText().orEmpty()
    }.getOrDefault("")

    /** 保存内容；内容为空时删除 input.conf 以恢复 mpv 默认绑定。 */
    fun save(configDir: File, content: String): Boolean = runCatching {
        val file = fileFor(configDir)
        if (content.isBlank()) {
            if (file.exists()) file.delete()
        } else {
            file.parentFile?.mkdirs()
            file.writeText(content.trimEnd() + "\n")
        }
        true
    }.getOrDefault(false)

    fun summary(configDir: File): String {
        val f = fileFor(configDir)
        return if (f.exists() && f.length() > 0) com.example.alistmpv.prefs.AppText.t("已配置 ${f.length()} 字节", "Configured (${f.length()} bytes)") else com.example.alistmpv.prefs.AppText.t("未配置", "Not configured")
    }
}
