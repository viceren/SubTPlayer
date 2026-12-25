package com.example.alistmpv.music

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 在线歌词搜索（对应原版 api.lrc.cx / 网易云 / 酷狗接口线索）：
 * 优先公开歌词库 api.lrc.cx，无需 API key；纯网络解析，失败返回空列表。
 */
object OnlineLyrics {

    data class LyricHit(val title: String, val artist: String, val lrc: String)

    suspend fun search(title: String, artist: String = ""): List<LyricHit> = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext emptyList()
        val q = if (artist.isNotBlank()) "$title $artist" else title
        val encoded = URLEncoder.encode(q, "UTF-8")
        val endpoints = listOf(
            "https://api.lrc.cx/lyrics?title=$encoded",
            "https://api.lrc.cx/search?q=$encoded"
        )
        for (url in endpoints) {
            val resp = runCatching { httpGet(url) }.getOrNull() ?: continue
            val hits = parseResponse(resp, title)
            if (hits.isNotEmpty()) return@withContext hits
        }
        emptyList()
    }

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 8_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    /** 兼容 {code:200,data:[{title,artist,lrc}]}、[{...}] 与 {lyrics:"..."} 形式；纯文本响应按行生成伪时间轴 LRC。 */
    fun parseResponse(body: String, fallbackTitle: String): List<LyricHit> {
        if (body.isBlank()) return emptyList()
        val trimmed = body.trim()
        // api.lrc.cx/lyrics 返回纯文本歌词：首行以 [!text] 开头（以 [ 开头但不是 JSON 数组）
        if (trimmed.startsWith("[!")) return plainTextHits(trimmed, fallbackTitle)
        val jsonHits = runCatching {
            val root = org.json.JSONTokener(body).nextValue()
            val items = when (root) {
                is org.json.JSONArray -> root
                is JSONObject -> root.optJSONArray("data")
                    ?: root.optJSONArray("lyrics")
                    ?: root.optJSONArray("result")
                    ?: return listOfNotNull(
                        root.optString("lrc").takeIf { it.isNotBlank() }?.let { LyricHit(fallbackTitle, "", it) }
                    )
                else -> return emptyList()
            }
            (0 until items.length()).mapNotNull { i ->
                val o = items.optJSONObject(i) ?: return@mapNotNull null
                val lrc = o.optString("lrc").ifBlank { o.optString("content") }
                if (lrc.isBlank()) return@mapNotNull null
                LyricHit(
                    title = o.optString("title").ifBlank { fallbackTitle },
                    artist = o.optString("artist"),
                    lrc = lrc
                )
            }
        }.getOrDefault(emptyList())
        if (jsonHits.isNotEmpty()) return jsonHits
        // 非 JSON 文本兜底：按纯文本歌词处理
        if (!trimmed.startsWith("{") && !trimmed.startsWith("[{")) return plainTextHits(trimmed, fallbackTitle)
        return emptyList()
    }

    private fun plainTextHits(body: String, fallbackTitle: String): List<LyricHit> {
        val lines = body.lines()
            .map { it.removePrefix("[!text]").trim() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val pseudoLrc = lines.mapIndexed { i, line ->
            val sec = i * 4
            "[%02d:%02d.00]%s".format(sec / 60, sec % 60, line)
        }.joinToString("\n")
        return listOf(LyricHit(fallbackTitle, "", pseudoLrc))
    }
}
