package com.example.alistmpv.prefs

import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/** WebDAV 设置备份：对单个 JSON 文件 URL 执行 PUT / GET（可选 Basic Auth）。 */
object WebDavSettingsBackup {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun auth(username: String, password: String): String? =
        if (username.isBlank()) null else Credentials.basic(username, password)

    fun upload(url: String, username: String = "", password: String = "", json: String): Result<Unit> =
        runCatching {
        require(url.startsWith("http://") || url.startsWith("https://")) { AppText.t("WebDAV 地址需以 http(s):// 开头", "WebDAV URL must start with http(s)://") }
        require(json.isNotBlank()) { AppText.t("备份内容为空", "Backup content is empty") }
            val builder = Request.Builder().url(url).put(json.toRequestBody(jsonType))
            auth(username, password)?.let { builder.header("Authorization", it) }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("WebDAV HTTP ${resp.code}")
            }
        }

    fun download(url: String, username: String = "", password: String = ""): Result<String> =
        runCatching {
        require(url.startsWith("http://") || url.startsWith("https://")) { AppText.t("WebDAV 地址需以 http(s):// 开头", "WebDAV URL must start with http(s)://") }
            val builder = Request.Builder().url(url).get()
            auth(username, password)?.let { builder.header("Authorization", it) }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("WebDAV HTTP ${resp.code}")
                val body = resp.body?.string().orEmpty()
        require(body.isNotBlank()) { AppText.t("WebDAV 返回空内容", "WebDAV returned empty content") }
                body
            }
        }
}
