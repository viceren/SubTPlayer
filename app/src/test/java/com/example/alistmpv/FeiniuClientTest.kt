package com.example.alistmpv

import com.example.alistmpv.domain.library.FeiniuClient
import com.example.alistmpv.domain.library.FeiniuSigning
import com.example.alistmpv.domain.library.parseFeiniuItems
import com.example.alistmpv.domain.library.parseFeiniuLibraries
import com.example.alistmpv.domain.library.parseFeiniuStreamUrl
import com.example.alistmpv.domain.library.parseFeiniuToken
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress

class FeiniuClientTest {
    private lateinit var server: HttpServer
    private var port: Int = 0

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun authxMatchesOriginalSigningAlgorithm() {
        val path = "/v/api/v1/login"
        val body = """{"username":"demo"}"""
        val authx = FeiniuSigning.authx(path, body, nonce = "123456", timestamp = "1700000000000")
        val contentHash = FeiniuSigning.md5Hex(body)
        val expectedSign = FeiniuSigning.md5Hex(
            "NDzZTVxnRKP8Z0jXg1VAMonaG8akvh_${path}_123456_1700000000000_${contentHash}_16CCEB3D-AB42-077D-36A1-F355324E4237"
        )
        assertEquals("nonce=123456&timestamp=1700000000000&sign=$expectedSign", authx)
        assertTrue(FeiniuSigning.md5Hex("") == "d41d8cd98f00b204e9800998ecf8427e")
        assertTrue(FeiniuSigning.newNonce().toInt() in 100_000..1_000_000)
    }

    @Test
    fun parsesTokenLibrariesItemsAndStreamUrl() {
        assertEquals("tok-123", parseFeiniuToken("""{"code":0,"data":{"token":"tok-123"}}"""))
        assertNull(parseFeiniuToken("""{"code":1,"msg":"bad"}"""))

        val libs = parseFeiniuLibraries(
            """{"code":0,"data":[{"guid":"g1","title":"电影","category":"movie"},{"guid":"g2","title":"剧集"}]}"""
        )
        assertEquals(2, libs.size)
        assertEquals("电影", libs[0].name)
        assertEquals("movie", libs[0].type)

        val items = parseFeiniuItems(
            """{"code":0,"data":{"list":[
                {"guid":"i1","title":"测试影片","type":"movie","duration":120,"media_guid":"m1"},
                {"guid":"i2","title":"无媒体","type":"episode","play_item_guid":"p2"}
            ]}}""",
            "http://nas.local:5666/"
        )
        assertEquals(2, items.size)
        assertEquals("测试影片", items[0].name)
        assertEquals(120_000L, items[0].durationMs)
        assertEquals("http://nas.local:5666/v/api/v1/media/range/m1", items[0].streamUrl)
        assertEquals("http://nas.local:5666/v/api/v1/media/range/p2", items[1].streamUrl)

        assertEquals(
            "http://nas.local:5666/v/api/v1/media/range/file-9",
            parseFeiniuStreamUrl("""{"code":0,"data":{"files":[{"guid":"file-9","path":null}]}}""", "http://nas.local:5666", "m1")
        )
        assertEquals(
            "http://nas.local:5666/media/abc.mkv",
            parseFeiniuStreamUrl("""{"code":0,"data":{"files":[{"guid":"file-9","path":"/media/abc.mkv"}]}}""", "http://nas.local:5666", "m1")
        )
        assertEquals(
            "http://nas.local:5666/v/api/v1/media/range/m1",
            parseFeiniuStreamUrl("not json", "http://nas.local:5666", "m1")
        )
    }

    @Test
    fun clientSignsRequestsAndParsesMockServer() = runBlocking {
        server.createContext("/v/api/v1/login") { ex ->
            val body = ex.requestBody.readBytes().decodeToString()
            assertTrue(body.contains("\"app_name\":\"trimemedia-web\""))
            assertTrue(ex.requestHeaders.getFirst("Authx").orEmpty().startsWith("nonce="))
            assertTrue(ex.requestHeaders.getFirst("X-Trim-Client") == "android-media")
            val resp = """{"code":0,"data":{"token":"server-token"}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong()); ex.responseBody.use { it.write(resp) }; ex.close()
        }
        server.createContext("/v/api/v1/mediadb/list") { ex ->
            assertTrue(ex.requestHeaders.getFirst("Authorization") == "server-token")
            assertTrue(ex.requestHeaders.getFirst("Cookie").orEmpty().contains("Trim-MC-token=server-token"))
            val resp = """{"code":0,"data":[{"guid":"lib1","title":"电影"}]}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong()); ex.responseBody.use { it.write(resp) }; ex.close()
        }
        server.createContext("/v/api/v1/item/list") { ex ->
            assertTrue(ex.requestHeaders.getFirst("Authorization") == "server-token")
            val resp = """{"code":0,"data":{"list":[{"guid":"i1","title":"影片","duration":60,"media_guid":"m1"}]}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong()); ex.responseBody.use { it.write(resp) }; ex.close()
        }
        server.createContext("/v/api/v1/stream/list/m1") { ex ->
            val resp = """{"code":0,"data":{"files":[{"guid":"f1","path":null}]}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong()); ex.responseBody.use { it.write(resp) }; ex.close()
        }
        server.createContext("/v/api/v1/sys/config") { ex ->
            val resp = """{"code":0,"data":{"name":"fnOS"}}""".toByteArray()
            ex.sendResponseHeaders(200, resp.size.toLong()); ex.responseBody.use { it.write(resp) }; ex.close()
        }
        server.start()
        val base = "http://127.0.0.1:$port"
        val client = FeiniuClient(OkHttpClient())

        val token = client.login(base, "demo", "pass")
        assertEquals("server-token", token)
        assertEquals(listOf("电影"), client.libraries(base, token).map { it.name })
        val items = client.items(base, token, "lib1")
        assertEquals(1, items.size)
        assertEquals(60_000L, items[0].durationMs)
        assertEquals("$base/v/api/v1/media/range/f1", client.resolveStreamUrl(base, token, "m1"))

        val headers = client.playbackHeaders(base, token, items[0].streamUrl)
        assertEquals("server-token", headers["Authorization"])
        assertTrue(headers["Authx"].orEmpty().contains("sign="))
        assertTrue(client.probe(base))
    }
}
