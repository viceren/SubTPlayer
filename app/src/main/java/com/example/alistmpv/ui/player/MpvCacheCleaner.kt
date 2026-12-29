package com.example.alistmpv.ui.player

import android.content.Context
import java.io.File

/** mpv 缓存 / 字体缓存 / SAF 导入缓存清理。 */
object MpvCacheCleaner {
    fun cacheDirs(context: Context): List<File> = listOf(
        File(context.cacheDir, "mpv"),
        File(context.cacheDir, "ext_imports"),
        File(context.filesDir, "fonts")
    )

    fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun totalSize(context: Context): Long = cacheDirs(context).sumOf { dirSize(it) }

    fun clearAll(context: Context): Long = cacheDirs(context).sumOf { deleteRecursively(it) }

    fun deleteRecursively(dir: File): Long {
        val size = dirSize(dir)
        runCatching { if (dir.exists()) dir.deleteRecursively() }
        return size
    }

    fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
