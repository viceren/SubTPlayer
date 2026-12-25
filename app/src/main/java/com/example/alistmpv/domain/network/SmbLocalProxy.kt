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
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.EnumSet
import java.util.concurrent.TimeUnit

/**
 * SMB 本地 HTTP 代理：把 SMB 远程文件暴露为 http://127.0.0.1:<port>/stream，
 * 支持 HTTP Range（利用 smbj 的 read(byte[], fileOffset, offsetInBuf, length) 定位读取），
 * 使 libmpv 能直接拖动进度播放 SMB 视频，无需把整个文件下载到本地。
 */
class SmbLocalProxy(
    private val connection: NetworkConnection,
    private val remotePath: String,
    @Suppress("UNUSED_PARAMETER") client: Any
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
        }.apply { name = "SmbLocalProxy"; isDaemon = true; start() }
        return ss.localPort
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun auth(): AuthenticationContext = if (connection.isAnonymous) {
        AuthenticationContext.anonymous()
    } else {
        val domain = connection.username.substringBefore('\\').takeIf { it != connection.username }
        AuthenticationContext(connection.username.substringAfter('\\'), connection.password.toCharArray(), domain)
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 30_000
            val reader = s.getInputStream().bufferedReader()
            val requestLine = reader.readLine() ?: return
            val method = requestLine.substringBefore(' ').uppercase()
            var range: String? = null
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(":").trim()
            }

            val smbClient = SMBClient(
                SmbConfig.builder().withSoTimeout(30_000).withTimeout(15_000, TimeUnit.MILLISECONDS).build()
            )
            try {
                smbClient.connect(connection.host, connection.effectivePort()).use { conn ->
                    val session = conn.authenticate(auth())
                    val clean = remotePath.trim('/')
                    val share = clean.substringBefore('/')
                    val subPath = clean.substringAfter('/', "").replace('/', '\\')
                    val disk = session.connectShare(share) as? DiskShare ?: run {
                        s.getOutputStream().write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n".toByteArray())
                        s.getOutputStream().flush()
                        return
                    }
                    disk.openFile(
                        subPath, EnumSet.of(AccessMask.GENERIC_READ),
                        EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
                        SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN,
                        EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)
                    ).use { f ->
                        val total = f.getLength()
                        var start = 0L
                        var end = (total - 1).coerceAtLeast(0L)
                        var status = "200 OK"
                        if (range != null && range!!.startsWith("bytes=")) {
                            val parts = range!!.removePrefix("bytes=").split("-")
                            start = parts.getOrNull(0)?.toLongOrNull() ?: 0L
                            end = (parts.getOrNull(1)?.toLongOrNull() ?: (total - 1)).coerceAtMost((total - 1).coerceAtLeast(0L))
                            if (start > end || start >= total) {
                                s.getOutputStream().write("HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$total\r\nContent-Length: 0\r\n\r\n".toByteArray())
                                s.getOutputStream().flush()
                                return
                            }
                            status = "206 Partial Content"
                        }
                        val len = if (total > 0) (end - start + 1).coerceAtLeast(0) else 0
                        val hdr = buildString {
                            append("HTTP/1.1 $status\r\n")
                            append("Content-Type: application/octet-stream\r\n")
                            if (total > 0) append("Content-Length: $len\r\n")
                            if (status.startsWith("206")) append("Content-Range: bytes $start-$end/$total\r\n")
                            append("Accept-Ranges: bytes\r\nConnection: close\r\n\r\n")
                        }
                        val out = s.getOutputStream()
                        out.write(hdr.toByteArray())
                        if (method != "HEAD" && total > 0) {
                            val buf = ByteArray(256 * 1024)
                            var pos = start
                            while (pos <= end) {
                                val want = (end - pos + 1).coerceAtMost(buf.size.toLong()).toInt()
                                val n = f.read(buf, pos, 0, want)
                                if (n <= 0) break
                                out.write(buf, 0, n)
                                out.flush()
                                pos += n
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                runCatching { s.getOutputStream().write("HTTP/1.1 500 Error\r\nContent-Length: 0\r\n\r\n".toByteArray()); s.getOutputStream().flush() }
            } finally {
                runCatching { smbClient.close() }
            }
        }
    }
}
