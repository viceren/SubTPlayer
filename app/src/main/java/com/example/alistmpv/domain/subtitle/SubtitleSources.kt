package com.example.alistmpv.domain.subtitle

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/** 在线字幕源端点（来自逆向的 DEX 字符串）。 */
object SubtitleEndpoints {
    const val SUBDL_API = "https://api.subdl.com/"
    const val SUBDL_DOWNLOAD_BASE = "https://dl.subdl.com"
    const val OPENSUBTITLES_API = "https://api.opensubtitles.com"
    const val WYZIE_BASE = "https://sub.wyzie.io"
    const val XUNLEI_API = "http://api-shoulei-ssl.xunlei.com/"
    const val SUBTITLE_DIR = "subtitles"
    val SUBTITLE_EXTENSIONS = setOf("srt", "ass", "ssa", "vtt", "sub", "idx", "smi", "sup")
}

data class SubtitleSearchResult(
    val source: String,
    val id: String,
    val name: String,
    val language: String = "",
    val downloadUrl: String = ""
)

/**
 * Subdl 字幕库（对应原版 live.alist.mpv.domain.subtitle.repository.SubdlRepository）。
 * 复刻要点：搜索 api.subdl.com；下载 dl.subdl.com；ZIP 解压需做文件名清洗（防 zip-slip）。
 */
class SubdlRepository(
    private val client: OkHttpClient,
    private val apiKey: String = ""
) {
    private val filenameSanitizeRegex = Regex("""[\\/:*?"<>|]""")

    fun buildDownloadUrl(subtitlePath: String): String =
        if (subtitlePath.startsWith("http")) subtitlePath
        else "${SubtitleEndpoints.SUBDL_DOWNLOAD_BASE}/${subtitlePath.trimStart('/')}"

    fun searchSubtitlesUrl(query: String, languages: String = ""): String =
        SubtitleEndpoints.SUBDL_API.toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .apply { if (languages.isNotBlank()) addQueryParameter("languages", languages) }
            .build().toString()

    fun getSubtitlesDirectory(context: android.content.Context): File =
        File(context.filesDir, SubtitleEndpoints.SUBTITLE_DIR).apply { mkdirs() }

    /** 从 ZIP InputStream 中提取第一个字幕文件，文件名做清洗，避免路径穿越。 */
    fun extractSubtitleFromZip(input: InputStream, outDir: File, baseName: String): File? {
        outDir.mkdirs()
        val zip = ZipInputStream(input)
        var entry = zip.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                val ext = entry.name.substringAfterLast('.', "").lowercase()
                if (ext in SubtitleEndpoints.SUBTITLE_EXTENSIONS) {
                    val safeBase = filenameSanitizeRegex.replace(baseName, "_")
                    val target = File(outDir, "$safeBase.$ext")
                    target.outputStream().use { out -> zip.copyTo(out) }
                    return target
                }
            }
            entry = zip.nextEntry
        }
        return null
    }

    fun downloadAndExtractSubtitle(downloadUrl: String, outDir: File, baseName: String): File? {
        val request = Request.Builder().url(buildDownloadUrl(downloadUrl))
        if (apiKey.isNotBlank()) request.header("Authorization", apiKey)
        client.newCall(request.build()).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body ?: return null
            return extractSubtitleFromZip(body.byteStream(), outDir, baseName)
        }
    }

    fun buildSearchRequest(query: String, languages: String = ""): Request =
        Request.Builder().url(searchSubtitlesUrl(query, languages))
            .apply { if (apiKey.isNotBlank()) header("Authorization", apiKey) }
            .build()
}

/** OpenSubtitles / Wyzie / Xunlei 的请求构造（骨架）。 */
object SubtitleClients {
    fun openSubtitlesSearchUrl(base: String = SubtitleEndpoints.OPENSUBTITLES_API, query: String): String =
        "$base/api/v1/subtitles".toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .build().toString()

    fun wyzieSearchUrl(query: String): String =
        "${SubtitleEndpoints.WYZIE_BASE}/api/tmdb/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .build().toString()

    fun xunleiSearchUrl(query: String): String =
        "${SubtitleEndpoints.XUNLEI_API}?query=${java.net.URLEncoder.encode(query, "UTF-8")}"
}
