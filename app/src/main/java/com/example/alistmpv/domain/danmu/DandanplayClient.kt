package com.example.alistmpv.domain.danmu

import com.example.alistmpv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * dandanplay 弹幕客户端（对应原版 live.alist.mpv.domain.danmu.dandanplay.DandanplayClient）。
 *
 * 鉴权协议（由逆向得到）:
 *   X-AppId      = appId
 *   X-Timestamp  = unix 秒
 *   X-Signature  = hex(SHA-256(appId + timestamp + path + appSecret))
 * 凭据不复用原 APK 的内嵌值，改由 BuildConfig 注入（-PdandanplayAppId / -PdandanplayAppSecret）。
 */
class DandanplayClient(
    private val client: OkHttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val appId: String = BuildConfig.DANDANPLAY_APP_ID,
    private val appSecret: String = BuildConfig.DANDANPLAY_APP_SECRET
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun generateSignature(appId: String, timestampSec: Long, path: String, appSecret: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$appId$timestampSec$path$appSecret".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun requestBuilder(url: String): Request.Builder {
        val httpUrl = url.toHttpUrl()
        val timestamp = System.currentTimeMillis() / 1000
        return Request.Builder()
            .url(httpUrl)
            .header("X-AppId", appId)
            .header("X-Timestamp", timestamp.toString())
            .header("X-Signature", generateSignature(appId, timestamp, httpUrl.encodedPath, appSecret))
            .header("Accept", "application/json")
    }

    private suspend fun executeJson(url: String): String = withContext(Dispatchers.IO) {
        if (appId.isBlank() || appSecret.isBlank()) {
            error(com.example.alistmpv.prefs.AppText.t("未配置 dandanplay 凭据（-PdandanplayAppId / -PdandanplayAppSecret）", "dandanplay credentials not configured (-PdandanplayAppId / -PdandanplayAppSecret)"))
        }
        val response = client.newCall(requestBuilder(url).build()).execute()
        response.use {
            if (!it.isSuccessful) error("HTTP ${it.code}")
            it.body?.string() ?: ""
        }
    }

    suspend fun searchEpisode(anime: String, episode: String): DandanplaySearchEpisodeResponse {
        val url = "$baseUrl/api/v2/search/episodes".toHttpUrl().newBuilder()
            .addQueryParameter("anime", anime)
            .addQueryParameter("episode", episode)
            .build()
            .toString()
        return json.decodeFromString(executeJson(url))
    }

    suspend fun searchEpisodeAll(anime: String): DandanplaySearchEpisodeResponse {
        val url = "$baseUrl/api/v2/search/episodes".toHttpUrl().newBuilder()
            .addQueryParameter("anime", anime)
            .build()
            .toString()
        return json.decodeFromString(executeJson(url))
    }

    suspend fun getDanmakuList(episodeId: Long): List<DandanplayDanmaku> {
        val url = "$baseUrl/api/v2/comment/$episodeId".toHttpUrl().newBuilder()
            .addQueryParameter("chConvert", "0")
            .addQueryParameter("withRelated", "true")
            .build()
            .toString()
        val body = executeJson(url)
        val parsed = runCatching { json.decodeFromString<DandanplayDanmakuListResponse>(body) }.getOrNull()
        return parsed?.comments
            ?: runCatching { json.decodeFromString<List<DandanplayDanmaku>>(body) }.getOrDefault(emptyList())
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.dandanplay.net"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
