package com.example.alistmpv.ui.player

import java.io.File

/** mpv 自定义配置 mpv.conf 读写（位于 mpv configDir 下，播放器启动时自动加载）。 */
object MpvConfStore {
    const val FILE_NAME = "mpv.conf"

    const val TEMPLATE = "# mpv 自定义配置示例（取消注释后保存，重启播放器生效）\n" +
        "# vo=gpu\n" +
        "# hwdec=mediacodec\n" +
        "# profile=gpu-hq\n"

    fun fileFor(configDir: File): File = File(configDir, FILE_NAME)

    fun read(configDir: File): String = runCatching {
        fileFor(configDir).takeIf { it.exists() }?.readText().orEmpty()
    }.getOrDefault("")

    /** 保存内容；内容为空时删除 mpv.conf 以恢复默认配置。 */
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
