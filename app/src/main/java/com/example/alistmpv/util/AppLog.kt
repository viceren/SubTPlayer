package com.example.alistmpv.util

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 应用内环形日志缓冲 + 持久化（记录 mpv / 诊断事件，供设置页「导出日志」汇总）。 */
object AppLog {
    private const val MAX_LINES = 1000
    private const val FILE_NAME = "applog.txt"
    private val lock = Any()
    private val lines = ArrayDeque<String>()
    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private var storeFile: java.io.File? = null

    fun init(context: Context) {
        storeFile = java.io.File(context.filesDir, FILE_NAME)
        synchronized(lock) {
            runCatching {
                storeFile?.takeIf { it.isFile }?.readLines()?.takeLast(MAX_LINES)?.let { saved ->
                    lines.clear()
                    lines.addAll(saved)
                }
            }
        }
    }

    fun append(tag: String, message: String) {
        val entry = "${stamp.format(Date())} [$tag] $message"
        synchronized(lock) {
            lines.addLast(entry)
            while (lines.size > MAX_LINES) lines.removeFirst()
            storeFile?.let { f ->
                runCatching { f.writeText(lines.joinToString("\n") + "\n") }
            }
        }
    }

    fun appendLine(raw: String) = append("App", raw)

    fun snapshot(): String = synchronized(lock) { lines.joinToString("\n") }

    fun clear() = synchronized(lock) { lines.clear() }

    fun size(): Int = synchronized(lock) { lines.size }
}
