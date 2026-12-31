package com.example.alistmpv.domain.network

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.EnumSet
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * SMB 本地 HTTP 代理：把 SMB 远程文件暴露为 http://127.0.0.1:<port>/stream，
 * 支持 HTTP Range（利用 smbj 的 read(byte[], fileOffset, offsetInBuf, length) 定位读取），
 * 使 libmpv 能直接拖动进度播放 SMB 视频，无需把整个文件下载到本地。
 *
 * @param remotePath 带共享名的完整路径（如 `/testshare/videos/flower.mp4`，首段必须是 SMB 共享名）。
 */
class SmbLocalProxy(
    private val connection: NetworkConnection,
    private val remotePath: String,
    @Suppress("UNUSED_PARAMETER") client: Any
) {
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private val pool = Executors.newCachedThreadPool { r ->
        Thread(r, "SmbLocalProxy-worker").apply { isDaemon = true }
    }
    val port: Int get() = serverSocket?.localPort ?: -1
    val localUrl: String get() = "http://127.0.0.1:$port/stream"

    fun start(): Int {
        if (serverSocket != null) return port
        val ss = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        serverSocket = ss
        acceptThread = Thread {
            while (!ss.isClosed) {
                val socket = runCatching { ss.accept() }.getOrNull() ?: break
                // 每个 HTTP 连接独立线程处理：mpv 会并发探测 moov 尾部与分段 Range，串行会被长连接卡死
                pool.execute { runCatching { handle(socket) } }
            }
        }.apply { name = "SmbLocalProxy-accept"; isDaemon = true; start() }
        return ss.localPort
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { pool.shutdownNow() }
    }

    private fun auth(): AuthenticationContext = if (connection.isAnonymous || connection.username.isBlank()) {
        AuthenticationContext.anonymous()
    } else {
        val domain = connection.username.substringBefore('\\').takeIf { it != connection.username }
        AuthenticationContext(connection.username.substringAfter('\\'), connection.password.toCharArray(), domain)
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 30_000
            s.tcpNoDelay = true
            val reader = s.getInputStream().bufferedReader()
            val requestLine = reader.readLine() ?: return
            if (requestLine.isBlank()) return
            val method = requestLine.substringBefore(' ').uppercase()
            var range: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(":").trim()
            }

            val (share, subPath) = try {
                splitSharePath(remotePath)
            } catch (t: Throwable) {
                writeSimpleError(s.getOutputStream(), "400 Bad Request")
                return
            }

            val smbClient = SMBClient(
                SmbConfig.builder().withSoTimeout(30_000).withTimeout(15_000, TimeUnit.MILLISECONDS).build()
            )
            var headerSent = false
            try {
                smbClient.connect(connection.host, connection.effectivePort()).use { conn ->
                    val session = conn.authenticate(auth())
                    val disk = session.connectShare(share) as? DiskShare
                    if (disk == null) {
                        logError("SMB share not available: $share")
                        writeSimpleError(s.getOutputStream(), "404 Not Found")
                        return
                    }
                    val file = try {
                        disk.openFile(
                            subPath, EnumSet.of(AccessMask.GENERIC_READ),
                            EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
                            SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN,
                            EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)
                        )
                    } catch (t: Throwable) {
                        logError("SMB openFile failed: $share/$subPath", t)
                        writeSimpleError(s.getOutputStream(), "404 Not Found")
                        return
                    }
                    file.use { f ->
                        val total = f.getLength()
                        val parsed = try {
                            parseByteRange(range, total)
                        } catch (t: IllegalArgumentException) {
                            s.getOutputStream().write(
                                "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$total\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()
                            )
                            s.getOutputStream().flush()
                            return
                        }
                        val start = parsed?.first ?: 0L
                        val end = parsed?.second ?: (total - 1).coerceAtLeast(0L)
                        val len = if (total > 0) (end - start + 1).coerceAtLeast(0L) else 0L
                        val status = if (parsed != null) "206 Partial Content" else "200 OK"
                        val hdr = buildString {
                            append("HTTP/1.1 $status\r\n")
                            append("Content-Type: ").append(contentTypeFor(remotePath)).append("\r\n")
                            append("Content-Length: $len\r\n")
                            if (parsed != null) append("Content-Range: bytes $start-$end/$total\r\n")
                            append("Accept-Ranges: bytes\r\nConnection: close\r\n\r\n")
                        }
                        val out = s.getOutputStream()
                        out.write(hdr.toByteArray())
                        out.flush()
                        headerSent = true
                        if (method != "HEAD" && total > 0 && len > 0) {
                            val buf = ByteArray(64 * 1024)
                            var pos = start
                            while (pos <= end) {
                                val want = (end - pos + 1).coerceAtMost(buf.size.toLong()).toInt()
                                val n = f.read(buf, pos, 0, want)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                                pos += n
                            }
                            out.flush()
                        }
                    }
                }
            } catch (t: SocketException) {
                // mpv 切换 Range / seek 时主动断开旧连接属于正常现象
            } catch (t: Throwable) {
                logError("SMB proxy error for $remotePath (headerSent=$headerSent)", t)
                if (!headerSent) {
                    runCatching { writeSimpleError(s.getOutputStream(), "500 Internal Server Error") }
                }
            } finally {
                runCatching { smbClient.close() }
            }
        }
    }

    private fun writeSimpleError(out: OutputStream, status: String) {
        out.write("HTTP/1.1 $status\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
        out.flush()
    }

    private fun logError(msg: String, t: Throwable? = null) {
        runCatching { android.util.Log.e(TAG, msg, t) }
        if (t != null) t.printStackTrace()
    }

    companion object {
        private const val TAG = "SmbLocalProxy"

        /** 把 `/share/dir/file`（或 `share/dir/file`）拆成共享名与相对共享的路径（反斜杠分隔）。 */
        fun splitSharePath(remotePath: String): Pair<String, String> {
            val clean = remotePath.replace('\\', '/').trim('/')
            require(clean.isNotBlank()) { com.example.alistmpv.prefs.AppText.t("SMB 路径为空", "SMB path is empty") }
            val share = clean.substringBefore('/')
            val sub = clean.substringAfter('/', "").replace('/', '\\')
            require(share.isNotBlank() && sub.isNotBlank()) { com.example.alistmpv.prefs.AppText.t("SMB 路径缺少共享名或文件子路径：$remotePath", "SMB path is missing share or file subpath: $remotePath") }
            return share to sub
        }

        /**
         * 解析 `Range: bytes=start-end` / `bytes=start-` / `bytes=-suffix`。
         * 返回 null 表示请求全量；返回闭区间 `start..end`。不可满足时抛 [IllegalArgumentException]。
         */
        fun parseByteRange(range: String?, total: Long): Pair<Long, Long>? {
            if (range.isNullOrBlank()) return null
            if (total <= 0L || !range.startsWith("bytes=", ignoreCase = true)) {
                throw IllegalArgumentException("bad range: $range (total=$total)")
            }
            val spec = range.substringAfter('=').substringBefore(',').trim()
            val dash = spec.indexOf('-')
            if (dash < 0) throw IllegalArgumentException("bad range spec: $spec")
            val sPart = spec.substring(0, dash).trim()
            val ePart = spec.substring(dash + 1).trim()
            if (sPart.isEmpty()) {
                val suffix = ePart.toLongOrNull() ?: throw IllegalArgumentException("bad suffix: $ePart")
                if (suffix <= 0L) throw IllegalArgumentException("non-positive suffix")
                val start = (total - suffix).coerceAtLeast(0L)
                return start to (total - 1L)
            }
            val start = sPart.toLongOrNull() ?: throw IllegalArgumentException("bad start: $sPart")
            if (start < 0L || start >= total) throw IllegalArgumentException("start out of range: $start/$total")
            val end = if (ePart.isEmpty()) total - 1L else (ePart.toLongOrNull() ?: throw IllegalArgumentException("bad end: $ePart")).coerceAtMost(total - 1L)
            if (end < start) throw IllegalArgumentException("end < start")
            return start to end
        }

        fun contentTypeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "mp4", "m4v", "mov" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "ts", "m2ts" -> "video/mp2t"
            "flv" -> "video/x-flv"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg" -> "audio/ogg"
            "srt", "ass", "ssa", "vtt" -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
    }
}
