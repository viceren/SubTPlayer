package com.example.alistmpv.domain.danmu

import java.util.Locale

/**
 * 从文件名 / 路径解析番剧标题与集数
 * （对应原版 live.alist.mpv.domain.danmu.dandanplay.AnimeEpisodeParser）。
 */
object AnimeEpisodeParser {
    private val episodePatterns = listOf(
        Regex("""(?i)\bEP?\s*(\d{1,4})\b"""),
        Regex("""第\s*(\d{1,4})\s*[话話集]"""),
        Regex("""[\[【(（]\s*(\d{1,4})(?:\s*[话話集])?\s*(?:v\d)?\s*[\]】)）]"""),
        Regex("""(?i)[\s._-](?:ep?)?\s*(\d{1,4})(?=\s|[\[【(（._-]|$)"""),
        Regex("""[\s._-](\d{1,4})(?:\s*v\d)?\s*(?:\.[A-Za-z0-9]+)?$""")
    )

    private val fansubKeywords = listOf(
        "字幕组", "字幕組", "fansub", "sub", "raw", "rip", "bd", "web", "webrip", "web-dl",
        "1080p", "720p", "2160p", "hevc", "x264", "x265", "aac", "flac", "10bit"
    )

    private val bracketRegex = Regex("""[\[【(（][^\]】)）]*[\]】)）]""")
    private val seasonFolderRegex = Regex("""(?i)^(season\s*\d+|s\d+|第?\d+季|sp|specials|extras)$""")
    private val extensionRegex = Regex("""\.[A-Za-z0-9]{2,5}$""")

    fun extractEpisodeNumber(fileName: String): Int? {
        for (regex in episodePatterns) {
            val match = regex.find(fileName) ?: continue
            return match.groupValues[1].toIntOrNull()
        }
        return null
    }

    fun extractTitle(fileName: String): String {
        val noExt = extensionRegex.replace(fileName, "")
        val noBrackets = bracketRegex.replace(noExt, " ")
        val cut = noBrackets.split(Regex("""(?i)\bEP?\d|\b第\s*\d+\s*[话話集]|\s-\s*\d+""")).firstOrNull().orEmpty()
        val cleaned = cut.replace(Regex("""[._]+"""), " ").replace(Regex("""\s+"""), " ").trim()
        return cleaned.ifBlank { noExt.trim() }
    }

    fun cleanTitle(raw: String): String =
        bracketRegex.replace(raw, " ").replace(Regex("""[._]+"""), " ").replace(Regex("""\s+"""), " ").trim()

    fun normalizeTitle(title: String): String =
        cleanTitle(title).lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ")

    fun isPossibleTitle(s: String): Boolean {
        val t = s.trim()
        if (t.length < 2) return false
        if (t.lowercase(Locale.ROOT) in fansubKeywords) return false
        if (t.toIntOrNull() != null) return false
        return true
    }

    fun isSeasonOrIgnorableFolder(name: String): Boolean =
        seasonFolderRegex.matches(name.trim())

    fun resolveMediaTitle(path: String): String {
        val segments = path.replace('\\', '/').split('/').filter { it.isNotBlank() }
        val fileName = segments.lastOrNull().orEmpty()
        val parent = segments.getOrNull(segments.size - 2).orEmpty()
        val fromFile = extractTitle(fileName)
        if (isPossibleTitle(fromFile)) return fromFile
        if (isPossibleTitle(parent) && !isSeasonOrIgnorableFolder(parent)) return cleanTitle(parent)
        return fromFile
    }
}
