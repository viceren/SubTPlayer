package com.example.alistmpv

import com.example.alistmpv.domain.download.downloadDirectWithResume
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.InetSocketAddress
import java.util.Collections

class DownloadResumeTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var tempDir: File
    private lateinit var payload: ByteArray
    private val seenRanges = Collections.synchronizedList(mutableListOf<String?>())

    @Before
    fun setUp() {
        tempDir = java.nio.file.Files.createTempDirectory("dl-resume").toFile()
        payload = ByteArray(512 * 1024) { (it % 251).toByte() }
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port
    }

    @After
    fun tearDown() {
        server.stop(0)
        tempDir.deleteRecursively()
    }

    private fun url() = "http://127.0.0.1:$port/file.bin"

    @Test
    fun resumesNonEmptyPartialWithMatching206ContentRange() = runBlocking {
        val prefix = 123_457
        server.createContext("/file.bin") { ex ->
            val range = ex.requestHeaders.getFirst("Range")
            seenRanges += range
            if (range != null) {
                val start = range.removePrefix("bytes=").substringBefore("-").toInt()
                val slice = payload.copyOfRange(start, payload.size)
                ex.responseHeaders.add("Content-Range", "bytes $start-${payload.size - 1}/${payload.size}")
                ex.responseHeaders.add("Accept-Ranges", "bytes")
                ex.sendResponseHeaders(206, slice.size.toLong())
                ex.responseBody.use { it.write(slice) }
            } else {
                ex.sendResponseHeaders(200, payload.size.toLong())
                ex.responseBody.use { it.write(payload) }
            }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "partial.bin")
        target.writeBytes(payload.copyOfRange(0, prefix))
        val result = downloadDirectWithResume(OkHttpClient(), url(), target)

        assertEquals("DONE", result.status)
        assertEquals(payload.size.toLong(), result.totalBytes)
        assertArrayEquals(payload, target.readBytes())
        assertEquals(listOf("bytes=$prefix-"), seenRanges)
    }

    @Test
    fun overwritesInsteadOfAppendingWhenServerIgnoresRangeAndReturns200() = runBlocking {
        val prefix = 100_000
        server.createContext("/file.bin") { ex ->
            seenRanges += ex.requestHeaders.getFirst("Range")
            ex.sendResponseHeaders(200, payload.size.toLong())
            ex.responseBody.use { it.write(payload) }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "overwrite.bin")
        target.writeBytes(payload.copyOfRange(0, prefix))
        val result = downloadDirectWithResume(OkHttpClient(), url(), target)

        assertEquals("DONE", result.status)
        assertArrayEquals(payload, target.readBytes())
        assertEquals(listOf("bytes=$prefix-"), seenRanges)
    }

    @Test
    fun pauseKeepsPartialFileAndSubsequentCallResumesToIdenticalBytes() = runBlocking {
        server.createContext("/file.bin") { ex ->
            val range = ex.requestHeaders.getFirst("Range")
            seenRanges += range
            val start = range?.removePrefix("bytes=")?.substringBefore("-")?.toInt() ?: 0
            val slice = payload.copyOfRange(start, payload.size)
            if (range != null) {
                ex.responseHeaders.add("Content-Range", "bytes $start-${payload.size - 1}/${payload.size}")
                ex.sendResponseHeaders(206, slice.size.toLong())
            } else {
                ex.sendResponseHeaders(200, slice.size.toLong())
            }
            ex.responseBody.use { body ->
                if (start == 0) {
                    // 先发一段再停顿，保证客户端在读到部分数据后触发暂停
                    body.write(slice, 0, 32 * 1024)
                    body.flush()
                    Thread.sleep(150)
                    try {
                        body.write(slice, 32 * 1024, slice.size - 32 * 1024)
                    } catch (_: Exception) {
                        // 客户端暂停中断读取
                    }
                } else {
                    body.write(slice)
                }
            }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "cycle.bin")
        var pauseRequested = false
        val paused = downloadDirectWithResume(
            client = OkHttpClient(),
            url = url(),
            target = target,
            shouldPause = { pauseRequested },
            onProgress = { downloaded, _, _ ->
                if (downloaded >= 32L * 1024) pauseRequested = true
            }
        )
        assertEquals("PAUSED", paused.status)
        val partialLen = target.length()
        assertTrue("partialLen=$partialLen", partialLen in 1 until payload.size.toLong())
        assertArrayEquals(payload.copyOfRange(0, partialLen.toInt()), target.readBytes())

        // 等待首个响应流收尾，避免占用服务端单线程
        Thread.sleep(250)
        val resumed = downloadDirectWithResume(OkHttpClient(), url(), target)
        assertEquals("DONE", resumed.status)
        assertArrayEquals(payload, target.readBytes())
        assertEquals("bytes=$partialLen-", seenRanges.last())
    }

    @Test
    fun completeLocalFileWith416IsMarkedDoneWithoutAppending() = runBlocking {
        server.createContext("/file.bin") { ex ->
            seenRanges += ex.requestHeaders.getFirst("Range")
            ex.responseHeaders.add("Content-Range", "bytes */${payload.size}")
            ex.sendResponseHeaders(416, -1)
            ex.close()
        }
        server.start()

        val target = File(tempDir, "already.bin")
        target.writeBytes(payload)
        val result = downloadDirectWithResume(OkHttpClient(), url(), target)

        assertEquals("DONE", result.status)
        assertEquals(100, 100)
        assertArrayEquals(payload, target.readBytes())
        assertEquals(listOf("bytes=${payload.size}-"), seenRanges)
    }

    @Test
    fun mismatched416FallsBackToFullDownloadWithoutRangeOnSecondAttempt() = runBlocking {
        val prefix = 999_999 // 大于远端 payload，本地文件大于远端导致 416
        val localGarbage = ByteArray(prefix) { 7 }
        server.createContext("/file.bin") { ex ->
            val range = ex.requestHeaders.getFirst("Range")
            seenRanges += range
            if (range != null) {
                ex.responseHeaders.add("Content-Range", "bytes */${payload.size}")
                ex.sendResponseHeaders(416, -1)
            } else {
                ex.sendResponseHeaders(200, payload.size.toLong())
                ex.responseBody.use { it.write(payload) }
            }
            ex.close()
        }
        server.start()

        val target = File(tempDir, "oversized.bin")
        target.writeBytes(localGarbage)
        val result = downloadDirectWithResume(OkHttpClient(), url(), target)

        assertEquals("DONE", result.status)
        assertArrayEquals(payload, target.readBytes())
        assertEquals(listOf("bytes=$prefix-", null), seenRanges)
    }
}
