package com.example.alistmpv.domain.danmu

import kotlinx.serialization.Serializable

/** dandanplay /api/v2 DTOs（对应原版 DandanplayDanmaku 等）。 */
@Serializable
data class DandanplayDanmaku(
    val cid: Long = 0,
    val p: String = "",
    val m: String = ""
)

@Serializable
data class DandanplayDanmakuListResponse(
    val count: Int = 0,
    val comments: List<DandanplayDanmaku> = emptyList()
)

@Serializable
data class SearchEpisodeDetails(
    val episodeId: Long = 0,
    val episodeTitle: String = ""
)

@Serializable
data class SearchAnimeEpisodes(
    val animeId: Long = 0,
    val animeTitle: String = "",
    val type: String = "",
    val typeDescription: String = "",
    val episodes: List<SearchEpisodeDetails> = emptyList()
)

@Serializable
data class DandanplaySearchEpisodeResponse(
    val animes: List<SearchAnimeEpisodes> = emptyList()
)

/** 单条弹幕（对应原版 p83）。 */
data class DanmakuItem(
    val timeMs: Long,
    val mode: Int,
    val color: Int,
    val user: String,
    val text: String
)

/** 一次弹幕会话（对应原版 ua3）。 */
data class DanmakuSession(
    val episodeId: Long,
    val items: List<DanmakuItem>
)

data class DanmakuMatchedSession(
    val session: DanmakuSession,
    val animeTitle: String,
    val episodeTitle: String
)

data class DanmakuSearchResult(
    val serverUrl: String,
    val animes: List<SearchAnimeEpisodes>
)

sealed class DanmakuSessionResult {
    data class Success(val session: DanmakuSession) : DanmakuSessionResult()
    data class Error(val message: String) : DanmakuSessionResult()
}

/** 解析 dandanplay 的弹幕 `p` 字段: "time,mode,color,uid" 与文本 `m`。 */
fun parseDandanplayComment(d: DandanplayDanmaku): DanmakuItem? {
    val parts = d.p.split(',')
    if (parts.size < 3) return null
    val timeSec = parts[0].toDoubleOrNull() ?: return null
    val mode = parts[1].toIntOrNull() ?: 0
    val color = parts[2].toLongOrNull()?.toInt() ?: 0xFFFFFF
    val user = parts.getOrNull(3)?.trim().orEmpty()
    return DanmakuItem(
        timeMs = (timeSec * 1000).toLong(),
        mode = mode,
        color = color,
        user = user,
        text = d.m
    )
}

/** 解析 dandanplay 弹幕 XML 文件（`<d p="...">text</d>`，用于离线弹幕文件）。 */
fun parseDandanplayXml(xml: String): List<DanmakuItem> {
    val result = ArrayList<DanmakuItem>()
    val regex = Regex("""<d\s+p="([^"]*)"[^>]*>([^<]*)</d>""")
    regex.findAll(xml).forEach { m ->
        val p = m.groupValues[1]
        val text = m.groupValues[2]
            .replace("&lt;", "<").replace("&gt;", ">")
            .replace("&amp;", "&").replace("&quot;", "\"")
        parseDandanplayComment(DandanplayDanmaku(p = p, m = text))?.let { result.add(it) }
    }
    return result
}
