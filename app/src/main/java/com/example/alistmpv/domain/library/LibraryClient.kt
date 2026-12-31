package com.example.alistmpv.domain.library

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder

/** Plex PIN 登录（plex.tv/api/v2/pins）响应：未授权时 authToken 为空。 */
@Serializable
data class PlexPinResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("expiresIn") val expiresIn: Int? = null,
    @SerialName("authToken") val authToken: String? = null
)

fun parsePlexPin(body: String): PlexPinResponse =
    libraryJson.decodeFromString(PlexPinResponse.serializer(), body)

fun plexPinLink(code: String): String = "https://plex.tv/link?pin=$code"

enum class LibraryKind(val labelZh: String, val labelEn: String, val pref: String) {
    JELLYFIN("Jellyfin / Emby", "Jellyfin / Emby", "jellyfin"),
    PLEX("Plex", "Plex", "plex"),
    FEINIU("飞牛影视", "Feiniu", "feiniu");

    val label: String get() = com.example.alistmpv.prefs.AppText.t(labelZh, labelEn)

    companion object {
        fun fromPref(pref: String): LibraryKind = entries.firstOrNull { it.pref == pref } ?: JELLYFIN
    }
}

data class LibraryInfo(val id: String, val name: String, val type: String = "")

data class LibraryMediaItem(
    val id: String,
    val name: String,
    val type: String = "",
    val durationMs: Long = 0L,
    /** 直播/直连流 URL（由客户端按 token 构造）。 */
    val streamUrl: String,
    /** 播放该 URL 需要附加的 HTTP 头（飞牛影视的 Authorization/Authx 等）。 */
    val headers: Map<String, String> = emptyMap()
)

// ---------- Jellyfin / Emby DTO ----------

@Serializable
data class JellyfinAuthResponse(
    @SerialName("AccessToken") val accessToken: String? = null,
    @SerialName("User") val user: JellyfinUser? = null
)

@Serializable
data class JellyfinUser(
    @SerialName("Id") val id: String? = null,
    @SerialName("Name") val name: String? = null
)

@Serializable
data class JellyfinViewsResponse(
    @SerialName("Items") val items: List<JellyfinViewItem> = emptyList()
)

@Serializable
data class JellyfinViewItem(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("CollectionType") val collectionType: String? = null
)

@Serializable
data class JellyfinItemsResponse(
    @SerialName("Items") val items: List<JellyfinMediaItem> = emptyList()
)

@Serializable
data class JellyfinMediaItem(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("Type") val type: String? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("MediaSources") val mediaSources: List<JellyfinMediaSource>? = null
)

@Serializable
data class JellyfinMediaSource(
    @SerialName("Id") val id: String? = null,
    @SerialName("Path") val path: String? = null
)

private val libraryJson = Json { ignoreUnknownKeys = true; isLenient = true }

/** 规范化服务器地址：补 http://、去尾部斜杠。非法返回 null。 */
fun normalizeLibraryBaseUrl(raw: String): String? {
    var s = raw.trim()
    if (s.isEmpty()) return null
    if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
        s = "http://$s"
    }
    s = s.trimEnd('/')
    val host = s.substringAfter("://").substringBefore('/').substringBefore(':')
    if (host.isBlank()) return null
    return s
}

fun buildJellyfinStreamUrl(base: String, token: String, itemId: String, mediaSourceId: String? = null): String {
    val sb = StringBuilder()
    sb.append(normalizeLibraryBaseUrl(base) ?: base.trimEnd('/'))
    sb.append("/Videos/").append(itemId).append("/stream?static=true&api_key=").append(URLEncoder.encode(token, "UTF-8"))
    if (!mediaSourceId.isNullOrBlank()) {
        sb.append("&MediaSourceId=").append(URLEncoder.encode(mediaSourceId, "UTF-8"))
    }
    return sb.toString()
}

fun buildPlexStreamUrl(base: String, token: String, partKey: String): String {
    val root = normalizeLibraryBaseUrl(base) ?: base.trimEnd('/')
    val sep = if (partKey.contains('?')) "&" else "?"
    return "$root$partKey${sep}X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}"
}

fun parseJellyfinAuth(body: String): JellyfinAuthResponse =
    libraryJson.decodeFromString(JellyfinAuthResponse.serializer(), body)

fun parseJellyfinViews(body: String): List<LibraryInfo> =
    libraryJson.decodeFromString(JellyfinViewsResponse.serializer(), body).items
        .map { LibraryInfo(it.id, it.name, it.collectionType.orEmpty()) }

fun parseJellyfinItems(body: String, base: String, token: String): List<LibraryMediaItem> =
    libraryJson.decodeFromString(JellyfinItemsResponse.serializer(), body).items.map { dto ->
        val ticks = dto.runTimeTicks ?: 0L
        LibraryMediaItem(
            id = dto.id,
            name = dto.name,
            type = dto.type.orEmpty(),
            durationMs = ticks / 10_000L,
            streamUrl = buildJellyfinStreamUrl(base, token, dto.id, dto.mediaSources?.firstOrNull()?.id)
        )
    }

/** 识别 Plex `/identity` 响应（XML/JSON 均包含 MediaContainer 或 machineIdentifier）。 */
fun looksLikePlexIdentity(body: String): Boolean =
    body.contains("MediaContainer", ignoreCase = true) || body.contains("machineIdentifier", ignoreCase = true)

/** 根据 Emby 兼容 `/System/Info/Public` 响应判断服务器类型。 */
fun parsePublicServerKind(body: String): LibraryKind? {
    if (body.isBlank()) return null
    val lower = body.lowercase()
    return when {
        lower.contains("plex") -> LibraryKind.PLEX
        lower.contains("fnos") || lower.contains("feiniu") -> LibraryKind.FEINIU
        lower.contains("jellyfin") || lower.contains("emby") ||
            lower.contains("ugreen") || lower.contains("trim") || lower.contains("productname") -> LibraryKind.JELLYFIN
        else -> null
    }
}

private fun xmlAttr(tag: String, name: String): String? =
    Regex("""\b$name="([^"]*)"""").find(tag)?.groupValues?.get(1)

/** 解析 Plex /library/sections 的 <Directory> 列表。 */
fun parsePlexSections(xml: String): List<LibraryInfo> =
    Regex("""<Directory\b[^>]*>""").findAll(xml).mapNotNull { m ->
        val tag = m.value
        val title = xmlAttr(tag, "title") ?: return@mapNotNull null
        val key = xmlAttr(tag, "key") ?: return@mapNotNull null
        LibraryInfo(key, title, xmlAttr(tag, "type").orEmpty())
    }.toList()

/** 解析 Plex /library/sections/{id}/all 的 <Video> 列表（含子元素 <Part key=...> 直连地址）。 */
fun parsePlexItems(xml: String, base: String, token: String): List<LibraryMediaItem> =
    Regex("""<Video\b([^>]*)>(.*?)</Video>""", RegexOption.DOT_MATCHES_ALL).findAll(xml).mapNotNull { m ->
        val attrs = m.groupValues[1]
        val inner = m.groupValues[2]
        val title = xmlAttr(attrs, "title") ?: return@mapNotNull null
        val partKey = Regex("""<Part\b[^>]*\bkey="([^"]*)"""").find(inner)?.groupValues?.get(1)
            ?: xmlAttr(attrs, "key") ?: return@mapNotNull null
        val duration = xmlAttr(attrs, "duration")?.toLongOrNull() ?: 0L
        LibraryMediaItem(
            id = xmlAttr(attrs, "ratingKey").orEmpty(),
            name = title,
            type = xmlAttr(attrs, "type").orEmpty(),
            durationMs = duration,
            streamUrl = buildPlexStreamUrl(base, token, partKey)
        )
    }.toList()

/**
 * Jellyfin / Emby / Plex 媒体库客户端（对应原版「媒体库」连接页）：
 * - Jellyfin/Emby: POST /Users/AuthenticateByName → GET /Users/{id}/Views → GET /Users/{id}/Items → /Videos/{id}/stream
 * - Plex: GET /library/sections → GET /library/sections/{id}/all → /library/parts 直连（X-Plex-Token）
 * 飞牛/绿联影视走 Emby 兼容接口时同样可用 Jellyfin 分支登录。
 */
class LibraryClient(private val http: OkHttpClient) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun authHeaderValue(): String =
        "MediaBrowser Client=\"NeoReplica\", Device=\"Android\", DeviceId=\"neo-replica-001\", Version=\"0.1.0\""

    /** 自动探测服务器类型：先试 Plex /identity，再试 Emby 兼容 /System/Info/Public；无法判定返回 null。 */
    suspend fun probeLibraryKind(base: String): LibraryKind? = withContext(Dispatchers.IO) {
        val normalized = normalizeLibraryBaseUrl(base) ?: return@withContext null
        var detected: LibraryKind? = null
        runCatching {
            val req = Request.Builder()
                .url("$normalized/identity")
                .header("Accept", "application/xml, application/json")
                .header("X-Plex-Product", "NeoReplica")
                .header("X-Plex-Platform", "Android")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful && looksLikePlexIdentity(resp.body?.string().orEmpty())) {
                    detected = LibraryKind.PLEX
                }
            }
        }
        if (detected != null) return@withContext detected
        // 飞牛影视（fnOS）专有协议：签名探测 /v/api/v1/sys/config
        if (runCatching { FeiniuClient(http).probe(normalized) }.getOrDefault(false)) {
            return@withContext LibraryKind.FEINIU
        }
        runCatching {
            val req = Request.Builder()
                .url("$normalized/System/Info/Public")
                .header("Accept", "application/json")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    parsePublicServerKind(resp.body?.string().orEmpty())?.let { detected = it }
                }
            }
        }
        detected
    }

    suspend fun authenticateJellyfin(base: String, username: String, password: String): JellyfinAuthResponse =
        withContext(Dispatchers.IO) {
            val body = """{"Username":"${escapeJson(username)}","Pw":"${escapeJson(password)}"}"""
            val req = Request.Builder()
                .url("$base/Users/AuthenticateByName")
                .header("X-Emby-Authorization", authHeaderValue())
                .header("Authorization", authHeaderValue())
                .post(body.toRequestBody(jsonType))
                .build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("登录失败 HTTP ${resp.code}: ${text.take(200)}", "Login failed HTTP ${resp.code}: ${text.take(200)}") }
                parseJellyfinAuth(text)
            }
        }

    suspend fun jellyfinViews(base: String, token: String, userId: String): List<LibraryInfo> =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url("$base/Users/$userId/Views")
                .header("X-Emby-Token", token)
                .header("X-Emby-Authorization", authHeaderValue())
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取媒体库失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read libraries HTTP ${resp.code}: ${text.take(200)}") }
                parseJellyfinViews(text).filter { it.id.isNotBlank() }
            }
        }

    suspend fun jellyfinItems(
        base: String, token: String, userId: String, parentId: String
    ): List<LibraryMediaItem> = withContext(Dispatchers.IO) {
        val url = "$base/Users/$userId/Items?ParentId=${URLEncoder.encode(parentId, "UTF-8")}" +
            "&Recursive=true&IncludeItemTypes=Movie,Video,Episode&Fields=MediaSources&EnableImages=false"
        val req = Request.Builder()
            .url(url)
            .header("X-Emby-Token", token)
            .header("X-Emby-Authorization", authHeaderValue())
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取列表失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read items HTTP ${resp.code}: ${text.take(200)}") }
            parseJellyfinItems(text, base, token)
        }
    }

    suspend fun plexSections(base: String, token: String): List<LibraryInfo> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$base/library/sections?X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}")
            .header("Accept", "application/xml")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取 Plex 媒体库失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read Plex libraries HTTP ${resp.code}: ${text.take(200)}") }
            parsePlexSections(text)
        }
    }

    suspend fun plexItems(base: String, token: String, sectionKey: String): List<LibraryMediaItem> =
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url("$base/library/sections/$sectionKey/all?X-Plex-Token=${URLEncoder.encode(token, "UTF-8")}")
                .header("Accept", "application/xml")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取列表失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read items HTTP ${resp.code}: ${text.take(200)}") }
                parsePlexItems(text, base, token)
            }
        }

    private fun plexClientHeaders(clientId: String): Request.Builder = Request.Builder()
        .header("X-Plex-Product", "NeoReplica")
        .header("X-Plex-Platform", "Android")
        .header("X-Plex-Platform-Version", "37")
        .header("X-Plex-Device-Name", "NeoReplica Android")
        .header("X-Plex-Client-Identifier", clientId)
        .header("Accept", "application/json")

    /** Plex 一键登录第一步：创建 PIN，返回 id + code（用户在 plex.tv/link 输入 code 授权）。 */
    suspend fun plexRequestPin(
        clientId: String,
        base: String = "https://plex.tv/api/v2"
    ): PlexPinResponse = withContext(Dispatchers.IO) {
        val req = plexClientHeaders(clientId)
            .url("$base/pins?strong=true")
            .post("{}".toRequestBody(jsonType))
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("获取 PIN 失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to get PIN HTTP ${resp.code}: ${text.take(200)}") }
            parsePlexPin(text)
        }
    }

    /** Plex 一键登录第二步：轮询 PIN 状态，授权完成后返回 authToken，否则 null。 */
    suspend fun plexPollPin(
        clientId: String,
        pinId: Long,
        base: String = "https://plex.tv/api/v2"
    ): String? = withContext(Dispatchers.IO) {
        val req = plexClientHeaders(clientId)
            .url("$base/pins/$pinId")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            parsePlexPin(resp.body?.string().orEmpty()).authToken?.takeIf { it.isNotBlank() }
        }
    }

    private fun escapeJson(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
}
