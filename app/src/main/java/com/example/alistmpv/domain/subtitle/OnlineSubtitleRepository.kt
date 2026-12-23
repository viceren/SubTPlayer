package com.example.alistmpv.domain.subtitle

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/**
 * 在线字幕搜索（M5）：Subdl / OpenSubtitles / Wyzie / 迅雷。
 * DTO 字段结构对齐原版（逆向 dex-dump 得到）：
 *   SubdlSearchResponse(status, results:List<SubdlResult>, subtitles:List<SubdlSubtitle>, error)
 *   SubdlSubtitle(sdId, lang, name, url, author, rating, downloadCount, seasonNumber, episodeNumber, ...)
 *   OpenSubtitlesSearchResponse(data:List<Data>, page, perPage, totalCount, totalPages)
 *   Data(id, type, attributes:Attributes(subtitleId, language, url, files:List<File>, ratings, downloadCount, hd))
 *   XunleiSearchResponse(...)
 */
class OnlineSubtitleRepository(
    private val client: OkHttpClient,
    private val subdlKey: () -> String = { "" },
    private val openSubtitlesKey: () -> String = { "" },
    private val wyzieKey: () -> String = { "" }
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    sealed interface Source {
        val label: String
        data object Subdl : Source { override val label = "Subdl" }
        data object OpenSubtitles : Source { override val label = "OpenSubtitles" }
        data object Wyzie : Source { override val label = "Wyzie" }
        data object Xunlei : Source { override val label = "Xunlei" }
    }

    suspend fun search(source: Source, query: String, lang: String = ""): List<SubtitleSearchResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (source) {
                    Source.Subdl -> searchSubdl(query, lang)
                    Source.OpenSubtitles -> searchOpenSubtitles(query, lang)
                    Source.Wyzie -> searchWyzie(query)
                    Source.Xunlei -> searchXunlei(query)
                }
            }.getOrDefault(emptyList())
        }

    private fun getJson(url: String, apiKey: String? = null, extraHeaders: Map<String, String> = emptyMap()): JsonElement? {
        val req = Request.Builder().url(url)
        apiKey?.takeIf { it.isNotBlank() }?.let { req.header("Authorization", it) }
        extraHeaders.forEach { (k, v) -> req.header(k, v) }
        return client.newCall(req.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string() ?: return null
            json.parseToJsonElement(body)
        }
    }

    private fun searchSubdl(query: String, lang: String): List<SubtitleSearchResult> {
        val url = SubtitleEndpoints.SUBDL_API.toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .apply { if (lang.isNotBlank()) addQueryParameter("languages", lang) }
            .build().toString()
        val root = getJson(url, subdlKey().ifBlank { null })?.jsonObject ?: return emptyList()
        val subs = root["subtitles"]?.jsonArray ?: return emptyList()
        return subs.mapNotNull { el ->
            val o = el.jsonObject
            val id = o["sd_id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            SubtitleSearchResult(
                source = Source.Subdl.label,
                id = id,
                name = o["name"]?.jsonPrimitive?.content.orEmpty(),
                language = o["lang"]?.jsonPrimitive?.content.orEmpty(),
                downloadUrl = o["url"]?.jsonPrimitive?.content.orEmpty()
            )
        }
    }

    private fun searchOpenSubtitles(query: String, lang: String): List<SubtitleSearchResult> {
        val url = SubtitleEndpoints.OPENSUBTITLES_API.toHttpUrl().newBuilder()
            .addPathSegment("api/v1/subtitles")
            .addQueryParameter("query", query)
            .apply { if (lang.isNotBlank()) addQueryParameter("languages", lang) }
            .build().toString()
        val root = getJson(url, openSubtitlesKey().ifBlank { null })?.jsonObject ?: return emptyList()
        val data = root["data"]?.jsonArray ?: return emptyList()
        return data.mapNotNull { el ->
            val o = el.jsonObject
            val attr = o["attributes"]?.jsonObject ?: return@mapNotNull null
            val id = attr["subtitle_id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val files = attr["files"]?.jsonArray
            val fileId = files?.firstOrNull()?.jsonObject?.get("file_id")?.jsonPrimitive?.content.orEmpty()
            SubtitleSearchResult(
                source = Source.OpenSubtitles.label,
                id = id,
                name = "${attr["language"]?.jsonPrimitive?.content.orEmpty()} #$id",
                language = attr["language"]?.jsonPrimitive?.content.orEmpty(),
                downloadUrl = fileId
            )
        }
    }

    private fun searchWyzie(query: String): List<SubtitleSearchResult> {
        val url = SubtitleEndpoints.WYZIE_BASE.toHttpUrl().newBuilder()
            .addPathSegment("api/tmdb/search")
            .addQueryParameter("q", query)
            .build().toString()
        val root = getJson(url, wyzieKey().ifBlank { null }) ?: return emptyList()
        // Wyzie 响应可能是数组或对象
        val arr = root.jsonArrayOrNull() ?: root.jsonObject["results"]?.jsonArray ?: return emptyList()
        return arr.mapIndexedNotNull { i, el ->
            val o = el.jsonObjectOrNull() ?: return@mapIndexedNotNull null
            SubtitleSearchResult(
                source = Source.Wyzie.label,
                id = o["id"]?.jsonPrimitive?.content ?: i.toString(),
                name = o["name"]?.jsonPrimitive?.content.orEmpty().ifBlank { o["title"]?.jsonPrimitive?.content.orEmpty() },
                language = o["language"]?.jsonPrimitive?.content.orEmpty(),
                downloadUrl = o["url"]?.jsonPrimitive?.content.orEmpty()
            )
        }
    }

    private fun searchXunlei(query: String): List<SubtitleSearchResult> {
        val url = SubtitleEndpoints.XUNLEI_API.toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .build().toString()
        val root = getJson(url)?.jsonObject ?: return emptyList()
        val arr = root["results"]?.jsonArray ?: root["data"]?.jsonArray ?: return emptyList()
        return arr.mapIndexedNotNull { i, el ->
            val o = el.jsonObjectOrNull() ?: return@mapIndexedNotNull null
            SubtitleSearchResult(
                source = Source.Xunlei.label,
                id = o["cid"]?.jsonPrimitive?.content ?: i.toString(),
                name = o["name"]?.jsonPrimitive?.content.orEmpty(),
                language = o["languages"]?.toString().orEmpty(),
                downloadUrl = o["url"]?.jsonPrimitive?.content.orEmpty()
            )
        }
    }

    /** 下载字幕到 files/subtitles/，返回本地文件；支持 ZIP 解压与明文字幕。 */
    suspend fun download(result: SubtitleSearchResult, outDir: File, title: String): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = result.downloadUrl.ifBlank { return@runCatching null }
                val full = if (url.startsWith("http")) url else SubtitleEndpoints.SUBDL_DOWNLOAD_BASE + "/" + url.trimStart('/')
                outDir.mkdirs()
                val req = Request.Builder().url(full)
                if (result.source == Source.OpenSubtitles.label && openSubtitlesKey().isNotBlank()) {
                    req.header("Authorization", openSubtitlesKey())
                    req.header("X-API-KEY", openSubtitlesKey())
                }
                client.newCall(req.build()).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val bytes = resp.body?.bytes() ?: return@use null
                    val safeName = title.replace(Regex("""[\\/:*?"<>|]"""), "_")
                    if (bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                        val sub = SubdlRepository(client, subdlKey())
                            .extractSubtitleFromZip(bytes.inputStream(), outDir, safeName)
                        sub
                    } else {
                        val ext = when {
                            result.source == Source.OpenSubtitles.label -> "srt"
                            else -> "srt"
                        }
                        File(outDir, "$safeName.$ext").apply { writeBytes(bytes) }
                    }
                }
            }.getOrNull()
        }
}

private fun JsonElement.jsonArrayOrNull() = runCatching { jsonArray }.getOrNull()
private fun JsonElement.jsonObjectOrNull() = runCatching { jsonObject }.getOrNull()
