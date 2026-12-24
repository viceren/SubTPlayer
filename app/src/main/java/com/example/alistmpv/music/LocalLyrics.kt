package com.example.alistmpv.music

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

data class LyricLine(val timeMs: Long, val text: String)

/** 本地 .lrc 歌词解析 + 按音频路径查找同目录同名 .lrc 文件。 */
object LocalLyrics {

    suspend fun loadForAudio(context: Context, audioUri: Uri?, audioTitle: String?): List<LyricLine> =
        withContext(Dispatchers.IO) {
            val candidates = mutableListOf<File>()
            val path = runCatching { audioUri?.path?.removePrefix("/document/primary:") }.getOrNull()
            if (!path.isNullOrBlank()) {
                val f = File(path)
                val base = f.nameWithoutExtension
                f.parentFile?.let { dir ->
                    candidates.add(File(dir, "$base.lrc"))
                    candidates.add(File(dir, "${audioTitle.orEmpty()}.lrc"))
                }
            }
            // 也扫描 Music / Download 下的同名 .lrc
            for (root in listOf("Music", "Download", "DCIM")) {
                val dir = File("/sdcard/$root")
                if (!audioTitle.isNullOrBlank()) {
                    candidates.add(File(dir, "$audioTitle.lrc"))
                }
            }
            candidates.firstOrNull { it.exists() && it.length() < 512 * 1024 }
                ?.let { parse(it.readText(Charsets.UTF_8)) }
                ?: emptyList()
        }

    fun parse(content: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        val tagRegex = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")
        for (line in content.lineSequence()) {
            val matches = tagRegex.findAll(line).toList()
            if (matches.isEmpty()) continue
            val text = tagRegex.replace(line, "").trim()
            for (m in matches) {
                val min = m.groupValues[1].toLongOrNull() ?: continue
                val sec = m.groupValues[2].toLongOrNull() ?: continue
                val frac = m.groupValues[3]
                val ms = when {
                    frac.isEmpty() -> 0L
                    frac.length == 1 -> frac.toLong() * 100L
                    frac.length == 2 -> frac.toLong() * 10L
                    else -> frac.take(3).toLong()
                }
                out.add(LyricLine(min * 60_000 + sec * 1000 + ms, text))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    fun activeIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var lo = 0
        var hi = lines.lastIndex
        var ans = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (lines[mid].timeMs <= positionMs) {
                ans = mid
                lo = mid + 1
            } else hi = mid - 1
        }
        return ans
    }

    fun formatStamp(ms: Long): String =
        String.format(Locale.US, "%02d:%02d", ms / 60000, (ms % 60000) / 1000)
}
