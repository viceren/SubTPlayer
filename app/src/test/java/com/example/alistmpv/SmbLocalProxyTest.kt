package com.example.alistmpv

import com.example.alistmpv.domain.network.NetworkConnection
import com.example.alistmpv.domain.network.NetworkProtocol
import com.example.alistmpv.domain.network.SmbLocalProxy
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class SmbLocalProxyTest {

    @Test
    fun splitSharePathHandlesShareRootedPaths() {
        assertEquals("testshare" to "videos\\flower.mp4", SmbLocalProxy.splitSharePath("/testshare/videos/flower.mp4"))
        assertEquals("testshare" to "flower.mp4", SmbLocalProxy.splitSharePath("testshare/flower.mp4"))
        assertEquals("testshare" to "a\\b\\c.mkv", SmbLocalProxy.splitSharePath("/testshare/a/b/c.mkv"))
        try {
            SmbLocalProxy.splitSharePath("/")
            fail("root without share must fail")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun parseByteRangeVariants() {
        assertNull(SmbLocalProxy.parseByteRange(null, 1000))
        assertEquals(0L to 999L, SmbLocalProxy.parseByteRange("bytes=0-", 1000))
        assertEquals(10L to 19L, SmbLocalProxy.parseByteRange("bytes=10-19", 1000))
        assertEquals(990L to 999L, SmbLocalProxy.parseByteRange("bytes=-10", 1000))
        assertEquals(990L to 999L, SmbLocalProxy.parseByteRange("bytes=990-2000", 1000))
        assertEquals("video/mp4", SmbLocalProxy.contentTypeFor("/testshare/videos/flower.mp4"))
        for (bad in listOf("bytes=1000-", "bytes=50-20", "bytes=abc-def")) {
            try {
                SmbLocalProxy.parseByteRange(bad, 1000)
                fail("expected IllegalArgumentException for $bad")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }

    /**
     * 需要本机 SMB 测试服时通过环境变量启用：
     * SMB_TEST_PORT=1445 SMB_TEST_SHARE=testshare SMB_TEST_FILE=videos/flower.mp4 SMB_TEST_LOCAL=D:/A - neo/apk/webdav-root/videos/flower.mp4
     */
    @Test
    fun smbLocalProxyEndToEndWhenEnvProvided() {
        val portEnv = System.getenv("SMB_TEST_PORT")
        assumeTrue("set SMB_TEST_PORT to run SMB proxy integration test", !portEnv.isNullOrBlank())
        val port = portEnv!!.toInt()
        val share = System.getenv("SMB_TEST_SHARE") ?: "testshare"
        val rel = System.getenv("SMB_TEST_FILE") ?: "videos/flower.mp4"
        val localPath = System.getenv("SMB_TEST_LOCAL") ?: "D:/A - neo/apk/webdav-root/$rel"
        val expected = File(localPath).readBytes()

        val conn = NetworkConnection(
            id = 1L, name = "smb-it", protocol = NetworkProtocol.SMB,
            host = "127.0.0.1", port = port, path = "/$share", isAnonymous = true
        )
        val proxy = SmbLocalProxy(conn, "/$share/$rel", Any())
        proxy.start()
        try {
            // 1) 全量 GET 200，字节与源文件完全一致
            val full = http(proxy.localUrl, null)
            assertEquals(200, full.first)
            assertArrayEquals(expected, full.second)

            // 2) 中段 Range 206
            val mid = http(proxy.localUrl, "bytes=1000-1999")
            assertEquals(206, mid.first)
            assertArrayEquals(expected.copyOfRange(1000, 2000), mid.second)

            // 3) 末尾 Range（mpv 探测 moov 常用）
            val tail = http(proxy.localUrl, "bytes=${expected.size - 512}-")
            assertEquals(206, tail.first)
            assertArrayEquals(expected.copyOfRange(expected.size - 512, expected.size), tail.second)

            // 4) 越界 Range → 416
            assertEquals(416, http(proxy.localUrl, "bytes=${expected.size + 100}-").first)

            // 5) HEAD 请求不带 body
            assertEquals(0, http(proxy.localUrl, null, method = "HEAD").second.size)

            // 6) 并发 Range 请求（确保 accept 循环并发，不被单个长连接阻塞）
            val pool = Executors.newFixedThreadPool(4)
            try {
                val tasks = (0 until 6).map { i ->
                    val start = i * 100_000
                    Callable {
                        val r = http(proxy.localUrl, "bytes=$start-${start + 99_999}")
                        assertEquals(206, r.first)
                        assertArrayEquals(expected.copyOfRange(start, start + 100_000), r.second)
                    }
                }
                val futures = pool.invokeAll(tasks, 60, TimeUnit.SECONDS)
                futures.forEach { it.get(1, TimeUnit.SECONDS) }
            } finally {
                pool.shutdownNow()
            }
        } finally {
            proxy.stop()
        }
    }

    private fun http(urlStr: String, range: String?, method: String = "GET"): Pair<Int, ByteArray> {
        val c = URL(urlStr).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 30_000
        c.requestMethod = method
        c.instanceFollowRedirects = false
        if (range != null) c.setRequestProperty("Range", range)
        c.connect()
        val code = c.responseCode
        val bytes = if (method == "HEAD" || code == 416) {
            c.errorStream?.readBytes() ?: ByteArray(0)
        } else {
            (if (code in 200..299) c.inputStream else c.errorStream)?.readBytes() ?: ByteArray(0)
        }
        c.disconnect()
        return code to bytes
    }
}
