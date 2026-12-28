package com.example.alistmpv

import com.example.alistmpv.domain.download.DirectChunkEngine
import com.example.alistmpv.domain.download.HlsM3u8Engine
import com.sun.net.httpserver.HttpServer
import okhttp3.Credentials
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.concurrent.Executors

class DownloadAuthTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var tempDir: File
    private val seenAuth = Collections.synchronizedList(mutableListOf<String?>())
    private val seenPaths = Collections.synchronizedList(mutableListOf<String>())

    @Before
    fun setUp() {
        tempDir = java.nio.file.Files.createTempDirectory("dl-auth").toFile()
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port
    }

    @After
    fun tearDown() {
        server.stop(0)
        tempDir.deleteRecursively()
    }

    @Test
    fun chunkEngineSendsBasicAuthAndStripsUserInfoForRangeRequests() {
        val payload = ByteArray(256 * 1024) { (it % 251).toByte() }
        server.createContext("/secret.bin") { ex ->
            val ok = ex.requestHeaders.getFirst("Authorization") == Credentials.basic("alist", "alist123", StandardCharsets.UTF_8)
            if (!ok) {
                ex.sendResponseHeaders(401, -1)
                ex.close()
                return@createContext
            }
            seenAuth += ex.requestHeaders.getFirst("Authorization")
            seenPaths += ex.requestURI.toString()
            ex.responseHeaders.add("Accept-Ranges", "bytes")
            val range = ex.requestHeaders.getFirst("Range")
            if (range != null && range.startsWith("bytes=")) {
                val (s, e) = range.removePrefix("bytes=").split("-")
                val start = s.toInt()
                val end = e.toInt()
                val slice = payload.copyOfRange(start, end + 1)
                ex.responseHeaders.add("Content-Range", "bytes $start-$end/${payload.size}")
                ex.sendResponseHeaders(206, slice.size.toLong())
                ex.responseBody.use { it.write(slice) }
            } else if (ex.requestMethod == "HEAD") {
                ex.responseHeaders.add("Content-Length", payload.size.toString())
                ex.sendResponseHeaders(200, -1)
            } else {
                ex.sendResponseHeaders(200, payload.size.toLong())
                ex.responseBody.use { it.write(payload) }
            }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "out.bin")
        val ok = DirectChunkEngine(OkHttpClient(), chunkCount = 4)
            .download("http://alist:alist123@127.0.0.1:$port/secret.bin", target)
        assertTrue(ok)
        assertArrayEquals(payload, target.readBytes())
        assertTrue(seenPaths.isNotEmpty())
        assertTrue(seenPaths.all { it == "/secret.bin" })
        assertTrue("seenPaths=$seenPaths authCount=${seenAuth.size}", seenAuth.size >= 5)
    }

    @Test
    fun singleStreamFallbackSendsBasicAuthAndReportsProgress() {
        val payload = ByteArray(4096) { (it % 127).toByte() }
        server.createContext("/plain.bin") { ex ->
            if (ex.requestHeaders.getFirst("Authorization") != Credentials.basic("u", "p@ss")) {
                ex.sendResponseHeaders(401, -1)
                ex.close()
                return@createContext
            }
            ex.sendResponseHeaders(200, payload.size.toLong())
            ex.responseBody.use { it.write(payload) }
            ex.close()
        }
        server.start()

        val progress = mutableListOf<Pair<Long, Long>>()
        val target = File(tempDir, "single.bin")
        val ok = DirectChunkEngine(OkHttpClient(), chunkCount = 4)
            .download("http://u:p%40ss@127.0.0.1:$port/plain.bin", target) { done, total -> progress += done to total }
        assertTrue(ok)
        assertArrayEquals(payload, target.readBytes())
        assertEquals(payload.size.toLong() to payload.size.toLong(), progress.last())
    }

    @Test
    fun hlsEnginePassesBasicAuthToPlaylistAndSegments() {
        val seg1 = ByteArray(1000) { it.toByte() }
        val seg2 = ByteArray(1200) { (it + 1).toByte() }
        val expectedHeader = Credentials.basic("alist", "alist123", StandardCharsets.UTF_8)
        server.createContext("/") { ex ->
            if (ex.requestHeaders.getFirst("Authorization") != expectedHeader) {
                ex.sendResponseHeaders(401, -1)
                ex.close()
                return@createContext
            }
            val body = when (ex.requestURI.path) {
                "/hls/list.m3u8" -> "#EXTM3U\n#EXTINF:2,\nseg1.ts\n#EXTINF:2,\nseg2.ts\n".toByteArray()
                "/hls/seg1.ts" -> seg1
                "/hls/seg2.ts" -> seg2
                else -> { ex.sendResponseHeaders(404, -1); ex.close(); return@createContext }
            }
            seenPaths += ex.requestURI.toString()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "merged.ts")
        val ok = HlsM3u8Engine(OkHttpClient())
            .download("http://alist:alist123@127.0.0.1:$port/hls/list.m3u8", target)
        assertTrue(ok)
        assertArrayEquals(seg1 + seg2, target.readBytes())
        assertEquals(listOf("/hls/list.m3u8", "/hls/seg1.ts", "/hls/seg2.ts"), seenPaths)
    }
}
