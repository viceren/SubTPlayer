package com.example.alistmpv.domain.download

import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

internal data class DownloadAuth(val url: String, val authorization: String?)

/**
 * 提取直链 URL 中的 `user:pass@` userinfo 转为 Basic Authorization 请求头，
 * 同时从请求 URL 中剥离 userinfo，避免 OkHttp 401 后重复拦截或把凭据拼进相对路径解析。
 */
internal fun resolveDownloadAuth(rawUrl: String): DownloadAuth {
    val httpUrl = rawUrl.toHttpUrlOrNull() ?: return DownloadAuth(rawUrl, null)
    if (httpUrl.username.isEmpty() && httpUrl.password.isEmpty()) return DownloadAuth(rawUrl, null)
    val cleanUrl = httpUrl.newBuilder().username("").password("").build().toString()
    return DownloadAuth(cleanUrl, Credentials.basic(httpUrl.username, httpUrl.password, Charsets.UTF_8))
}

internal fun Request.Builder.authHeader(authorization: String?): Request.Builder = apply {
    if (authorization != null) header("Authorization", authorization)
}

/**
 * 分片直链下载引擎（对应原版 DirectChunkEngine）。
 * 使用 HTTP Range 并行下载到文件的预分配空间。
 */
class DirectChunkEngine(
    private val client: OkHttpClient,
    private val chunkCount: Int = 4
) {
    fun download(url: String, target: File, onProgress: (Long, Long) -> Unit = { _, _ -> }): Boolean {
        val auth = resolveDownloadAuth(url)
        val head = Request.Builder().url(auth.url).authHeader(auth.authorization).head().build()
        val (length, supportsRange) = runCatching {
            client.newCall(head).execute().use { resp ->
                val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                val range = resp.header("Accept-Ranges")?.contains("bytes", true) == true
                len to range
            }
        }.getOrDefault(-1L to false)

        if (length <= 0 || !supportsRange || chunkCount <= 1) {
            val req = Request.Builder().url(auth.url).authHeader(auth.authorization).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                val total = if (length > 0) length else body.contentLength().coerceAtLeast(0L)
                body.byteStream().use { input -> target.outputStream().use { input.copyTo(it) } }
                onProgress(target.length(), total)
            }
            return true
        }

        RandomAccessFile(target, "rw").use { it.setLength(length) }
        val chunkSize = (length + chunkCount - 1) / chunkCount
        val downloaded = AtomicLong(0)
        val pool = Executors.newFixedThreadPool(chunkCount)
        val failures = AtomicLong(0)
        val latch = java.util.concurrent.CountDownLatch(chunkCount)
        for (i in 0 until chunkCount) {
            val start = i * chunkSize
            val end = minOf(length - 1, start + chunkSize - 1)
            if (start > end) { latch.countDown(); continue }
            pool.execute {
                try {
                    val request = Request.Builder().url(auth.url)
                        .authHeader(auth.authorization)
                        .header("Range", "bytes=$start-$end")
                        .build()
                    client.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) { failures.incrementAndGet(); return@use }
                        val bytes = resp.body?.bytes() ?: return@use
                        RandomAccessFile(target, "rw").use { raf ->
                            raf.seek(start)
                            raf.write(bytes)
                        }
                        val total = downloaded.addAndGet(bytes.size.toLong())
                        onProgress(total, length)
                    }
                } catch (t: Throwable) {
                    failures.incrementAndGet()
                } finally {
                    latch.countDown()
                }
            }
        }
        latch.await()
        pool.shutdown()
        return failures.get() == 0L && target.length() == length
    }
}

/** HLS m3u8 下载引擎（对应原版 HlsM3u8Engine）：解析 master/media 播放列表并合并切片。 */
class HlsM3u8Engine(private val client: OkHttpClient) {
    fun download(m3u8Url: String, target: File, onProgress: (Int, Int) -> Unit = { _, _ -> }): Boolean {
        val auth = resolveDownloadAuth(m3u8Url)
        val playlist = fetchText(auth.url, auth.authorization) ?: return false
        val lines = playlist.lines()
        // master playlist → 选第一个变体
        val variant = lines.firstOrNull { it.isNotBlank() && !it.startsWith("#") && it.trim().endsWith(".m3u8") }
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") } && variant != null) {
            return downloadVariant(resolve(auth.url, variant.trim()), auth.authorization, target, onProgress)
        }
        val segments = lines.map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }
        if (segments.isEmpty()) return false
        target.outputStream().use { out ->
            segments.forEachIndexed { index, seg ->
                val segAuth = resolveDownloadAuth(resolve(auth.url, seg))
                val req = Request.Builder().url(segAuth.url)
                    .authHeader(segAuth.authorization ?: auth.authorization)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return false
                    resp.body?.byteStream()?.copyTo(out)
                }
                onProgress(index + 1, segments.size)
            }
        }
        return true
    }

    private fun downloadVariant(url: String, parentAuth: String?, target: File, onProgress: (Int, Int) -> Unit): Boolean {
        val auth = resolveDownloadAuth(url)
        val playlist = fetchText(auth.url, auth.authorization ?: parentAuth) ?: return false
        val segments = playlist.lines().map { it.trim() }.filter { it.isNotBlank() && !it.startsWith("#") }
        if (segments.isEmpty()) return false
        target.outputStream().use { out ->
            segments.forEachIndexed { index, seg ->
                val segAuth = resolveDownloadAuth(resolve(auth.url, seg))
                val req = Request.Builder().url(segAuth.url)
                    .authHeader(segAuth.authorization ?: auth.authorization ?: parentAuth)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return false
                    resp.body?.byteStream()?.copyTo(out)
                }
                onProgress(index + 1, segments.size)
            }
        }
        return true
    }

    private fun fetchText(url: String, authorization: String?): String? {
        val req = Request.Builder().url(url).authHeader(authorization).build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }

    private fun resolve(base: String, ref: String): String =
        runCatching { java.net.URI(base).resolve(ref).toString() }.getOrDefault(ref)
}

/**
 * 本地 HTTP 代理（对应原版 LocalStreamProxy）：把远端 URL 代理到 127.0.0.1 随机端口，
 * 播放器只需读本地地址，便于携带自定义 header / 解决防盗链。
 */
class LocalStreamProxy(
    private val client: OkHttpClient,
    private val upstreamUrl: String,
    private val headers: Map<String, String> = emptyMap()
) {
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    val port: Int get() = serverSocket?.localPort ?: -1
    val localUrl: String get() = "http://127.0.0.1:$port/stream"

    fun start(): Int {
        if (serverSocket != null) return port
        val ss = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        serverSocket = ss
        acceptThread = Thread {
            while (!ss.isClosed) {
                val socket = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching { handle(socket) }
            }
        }.apply { name = "LocalStreamProxy"; isDaemon = true; start() }
        return ss.localPort
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 30_000
            val reader = s.getInputStream().bufferedReader()
            val requestLine = reader.readLine() ?: return
            val method = requestLine.substringBefore(" ").uppercase()
            var range: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(":").trim()
            }
            val auth = resolveDownloadAuth(upstreamUrl)
            val reqBuilder = Request.Builder().url(auth.url).apply {
                headers.forEach { (k, v) -> header(k, v) }
                if (auth.authorization != null && headers.keys.none { it.equals("Authorization", ignoreCase = true) }) {
                    header("Authorization", auth.authorization)
                }
                if (range != null) header("Range", range!!)
                if (method == "HEAD") head()
            }
            val resp = client.newCall(reqBuilder.build()).execute()
            val body = resp.body
            val out = s.getOutputStream()
            val headersText = buildString {
                append("HTTP/1.1 ").append(resp.code).append(" OK\r\n")
                append("Content-Type: ").append(resp.header("Content-Type") ?: "application/octet-stream").append("\r\n")
                resp.header("Content-Length")?.let { append("Content-Length: ").append(it).append("\r\n") }
                resp.header("Content-Range")?.let { append("Content-Range: ").append(it).append("\r\n") }
                append("Accept-Ranges: bytes\r\nConnection: close\r\n\r\n")
            }
            out.write(headersText.toByteArray())
            if (method != "HEAD" && body != null) {
                body.byteStream().use { input -> input.copyTo(out, 32 * 1024) }
            }
            out.flush()
        }
    }
}
