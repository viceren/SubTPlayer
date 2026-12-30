package com.example.alistmpv.util

import java.io.File

/** 汇总应用内环形日志与最近 logcat，生成可分享的诊断文本。 */
object LogDumper {
    fun collect(appLog: String, logcat: String = "", maxLogcatBytes: Int = 512 * 1024): String {
        val header = buildString {
            append("SubTPlayer Replica diagnostic dump\n")
            append("generated_at=${System.currentTimeMillis()}\n")
            append("app_log_lines=${appLog.lineSequence().count { it.isNotBlank() }}\n")
            append("\n===== APP LOG =====\n")
        }
        val trimmedLogcat = if (logcat.length <= maxLogcatBytes) logcat
        else logcat.takeLast(maxLogcatBytes)
        return header + appLog + "\n\n===== LOGCAT (tail) =====\n" + trimmedLogcat + "\n"
    }

    fun dumpTo(file: File, appLog: String, logcat: String): File {
        file.parentFile?.mkdirs()
        file.writeText(collect(appLog, logcat))
        return file
    }
}
