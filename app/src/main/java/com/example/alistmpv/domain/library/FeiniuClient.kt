package com.example.alistmpv.domain.library

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.concurrent.ThreadLocalRandom

/**
 * 飞牛影视（fnOS / trimemedia）专有协议签名：
 * - 登录 POST /v/api/v1/login（body: username/password/app_name=trimemedia-web）
 * - 每个请求带 Authx: nonce=..&timestamp=..&sign=..，sign = MD5(盐 + path + nonce + timestamp + MD5(body或规范化query) + 盐尾)
 * - 登录后带 Authorization: <token> 与 Cookie: Trim-MC-token=<token>
 * 以上均按原版 APK 反编译结果（ne5/eu5/hl0）复刻。
 */
object FeiniuSigning {
    private const val SIGN_PREFIX = "NDzZTVxnRKP8Z0jXg1VAMonaG8akvh_"
    private const val SIGN_SUFFIX = "_16CCEB3D-AB42-077D-36A1-F355324E4237"
    const val CLIENT_VERSION = "1322007"
    const val USER_AGENT = "1.32.2 (com.trim.app; build:1322007; Android 36) okHttp/4.9.0"

    fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun authx(path: String, bodyOrQuery: String, nonce: String, timestamp: String): String {
        val contentHash = md5Hex(bodyOrQuery)
        val sign = md5Hex("$SIGN_PREFIX${path}_${nonce}_${timestamp}_${contentHash}$SIGN_SUFFIX")
        return "nonce=$nonce&timestamp=$timestamp&sign=$sign"
    }

    fun newNonce(): String = ThreadLocalRandom.current().nextInt(100_000, 1_000_001).toString()

    fun timestamp(): String = System.currentTimeMillis().toString()

    fun canonicalQuery(url: HttpUrl): String =
        url.queryParameterNames.sorted().joinToString("&") { name ->
            val value = url.queryParameterValues(name).firstOrNull().orEmpty()
            "$name=$value"
        }
}

private val feiniuJson = Json { ignoreUnknownKeys = true; isLenient = true }

fun parseFeiniuToken(body: String): String? = runCatching {
    feiniuJson.parseToJsonElement(body).jsonObject["data"]?.jsonObject?.get("token")?.jsonPrimitive?.contentOrNull
}.getOrNull()?.takeIf { it.isNotBlank() }

fun parseFeiniuLibraries(body: String): List<LibraryInfo> = runCatching {
    val data = feiniuJson.parseToJsonElement(body).jsonObject["data"] as? JsonArray ?: return emptyList()
    data.mapNotNull { el ->
        val o = el.jsonObject
        val guid = o["guid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val title = o["title"]?.jsonPrimitive?.contentOrNull ?: guid
        LibraryInfo(guid, title, o["category"]?.jsonPrimitive?.contentOrNull.orEmpty())
    }
}.getOrDefault(emptyList())

fun parseFeiniuItems(body: String, base: String): List<LibraryMediaItem> = runCatching {
    val root = feiniuJson.parseToJsonElement(body).jsonObject
    val data = root["data"]?.jsonObject ?: return emptyList()
    val list = data["list"]?.jsonArray ?: return emptyList()
    val rootUrl = base.trimEnd('/')
    list.mapNotNull { el ->
        val o = el.jsonObject
        val guid = o["guid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
        val title = o["title"]?.jsonPrimitive?.contentOrNull ?: guid
        val mediaGuid = o["media_guid"]?.jsonPrimitive?.contentOrNull
            ?: o["play_item_guid"]?.jsonPrimitive?.contentOrNull
            ?: o["video_guid"]?.jsonPrimitive?.contentOrNull
            ?: guid
        val durationSec = o["duration"]?.jsonPrimitive?.longOrNull ?: 0L
        LibraryMediaItem(
            id = guid,
            name = title,
            type = o["type"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            durationMs = durationSec * 1000L,
            streamUrl = "$rootUrl/v/api/v1/media/range/$mediaGuid"
        )
    }
}.getOrDefault(emptyList())

/** 解析 /v/api/v1/stream/list/{guid}：优先 files[0].path（绝对路径/URL），否则回退 media/range/<fileGuid>。 */
fun parseFeiniuStreamUrl(body: String, base: String, mediaGuid: String): String {
    val rootUrl = base.trimEnd('/')
    return runCatching {
        val data = feiniuJson.parseToJsonElement(body).jsonObject["data"]?.jsonObject
        val file = (data?.get("files") as? JsonArray)?.firstOrNull()?.jsonObject
        val path = file?.get("path")?.jsonPrimitive?.contentOrNull
        val fileGuid = file?.get("guid")?.jsonPrimitive?.contentOrNull ?: mediaGuid
        when {
            path.isNullOrBlank() -> "$rootUrl/v/api/v1/media/range/$fileGuid"
            path.startsWith("http://", ignoreCase = true) || path.startsWith("https://", ignoreCase = true) -> path
            path.startsWith("/") -> "$rootUrl$path"
            else -> "$rootUrl/v/api/v1/media/range/$fileGuid"
        }
    }.getOrElse { "$rootUrl/v/api/v1/media/range/$mediaGuid" }
}

class FeiniuClient(private val http: OkHttpClient) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun signedBuilder(url: String, token: String?, body: String?): Request.Builder {
        val parsed = url.toHttpUrlOrNull() ?: error("invalid url: $url")
        val path = parsed.encodedPath
        val content = body ?: FeiniuSigning.canonicalQuery(parsed)
        val nonce = FeiniuSigning.newNonce()
        val timestamp = FeiniuSigning.timestamp()
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", FeiniuSigning.USER_AGENT)
            .header("X-Trim-Client", "android-media")
            .header("X-Trim-Client-Version", FeiniuSigning.CLIENT_VERSION)
            .header("Authx", FeiniuSigning.authx(path, content, nonce, timestamp))
        if (body != null) builder.header("Content-Type", "application/json; charset=utf-8")
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", token)
            builder.header("Cookie", "Trim-MC-token=$token")
        }
        return builder
    }

    private fun escapeJson(s: String): String = s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")

    /** 登录返回 token；失败抛异常（含服务端 msg）。 */
    suspend fun login(base: String, username: String, password: String): String = withContext(Dispatchers.IO) {
        val root = base.trimEnd('/')
        val url = "$root/v/api/v1/login"
        val body = """{"username":"${escapeJson(username)}","password":"${escapeJson(password)}","app_name":"trimemedia-web"}"""
        val req = signedBuilder(url, null, body)
            .post(body.toRequestBody(jsonType))
            .build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("飞牛登录失败 HTTP ${resp.code}: ${text.take(200)}", "Feiniu login failed HTTP ${resp.code}: ${text.take(200)}") }
            val code = runCatching {
                feiniuJson.parseToJsonElement(text).jsonObject["code"]?.jsonPrimitive?.contentOrNull
            }.getOrNull()
            val token = parseFeiniuToken(text)
            check(token != null) {
                val msg = runCatching {
                    feiniuJson.parseToJsonElement(text).jsonObject["msg"]?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                com.example.alistmpv.prefs.AppText.t("飞牛登录失败 code=$code msg=${msg ?: text.take(200)}", "Feiniu login failed code=$code msg=${msg ?: text.take(200)}")
            }
            token!!
        }
    }

    suspend fun libraries(base: String, token: String): List<LibraryInfo> = withContext(Dispatchers.IO) {
        val url = "${base.trimEnd('/')}/v/api/v1/mediadb/list"
        val req = signedBuilder(url, token, null).get().build()
        http.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取飞牛媒体库失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read Feiniu libraries HTTP ${resp.code}: ${text.take(200)}") }
            parseFeiniuLibraries(text)
        }
    }

    suspend fun items(base: String, token: String, ancestorGuid: String): List<LibraryMediaItem> =
        withContext(Dispatchers.IO) {
            val root = base.trimEnd('/')
            val url = "$root/v/api/v1/item/list"
            val body = """{"ancestor_guid":"${escapeJson(ancestorGuid)}","exclude_grouped_video":1,""" +
                """"sort_type":"DESC","sort_column":"create_time","page_size":100,"page":1,"tags":null}"""
            val req = signedBuilder(url, token, body).post(body.toRequestBody(jsonType)).build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                check(resp.isSuccessful) { com.example.alistmpv.prefs.AppText.t("读取飞牛列表失败 HTTP ${resp.code}: ${text.take(200)}", "Failed to read Feiniu items HTTP ${resp.code}: ${text.take(200)}") }
                parseFeiniuItems(text, root)
            }
        }

    /** 解析实际播放地址（stream/list）；失败时回退 media/range。 */
    suspend fun resolveStreamUrl(base: String, token: String, mediaGuid: String): String =
        withContext(Dispatchers.IO) {
            val root = base.trimEnd('/')
            val url = "$root/v/api/v1/stream/list/$mediaGuid"
            runCatching {
                val req = signedBuilder(url, token, null).get().build()
                http.newCall(req).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    check(resp.isSuccessful) { "HTTP ${resp.code}" }
                    parseFeiniuStreamUrl(text, root, mediaGuid)
                }
            }.getOrElse { "$root/v/api/v1/media/range/$mediaGuid" }
        }

    /** 播放地址所需的 mpv http-header-fields（每次播放时现签 Authx）。 */
    fun playbackHeaders(base: String, token: String, url: String): Map<String, String> {
        val parsed = url.toHttpUrlOrNull() ?: return emptyMap()
        val nonce = FeiniuSigning.newNonce()
        val timestamp = FeiniuSigning.timestamp()
        val authx = FeiniuSigning.authx(
            parsed.encodedPath,
            FeiniuSigning.canonicalQuery(parsed),
            nonce,
            timestamp
        )
        return linkedMapOf(
            "Authorization" to token,
            "Cookie" to "Trim-MC-token=$token",
            "X-Trim-Client" to "android-media",
            "X-Trim-Client-Version" to FeiniuSigning.CLIENT_VERSION,
            "Authx" to authx
        )
    }

    /** 探测 fnOS：签名请求 /v/api/v1/sys/config，返回 2xx 且为 JSON 对象则视为飞牛影视。 */
    suspend fun probe(base: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${base.trimEnd('/')}/v/api/v1/sys/config"
            val req = signedBuilder(url, null, null).get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val text = resp.body?.string().orEmpty()
                val obj = feiniuJson.parseToJsonElement(text) as? JsonObject
                obj != null && (obj.containsKey("code") || obj.containsKey("data"))
            }
        }.getOrDefault(false)
    }
}
