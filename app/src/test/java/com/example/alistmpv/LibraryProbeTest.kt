package com.example.alistmpv

import com.example.alistmpv.domain.library.LibraryClient
import com.example.alistmpv.domain.library.LibraryKind
import com.example.alistmpv.domain.library.looksLikePlexIdentity
import com.example.alistmpv.domain.library.parsePublicServerKind
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress

class LibraryProbeTest {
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
    fun pureParsersRecognizePlexAndEmbyCompatibleServers() {
        assertTrue(looksLikePlexIdentity("""<MediaContainer machineIdentifier="abc"/>"""))
        assertFalse(looksLikePlexIdentity("""<html>not plex</html>"""))
        assertEquals(LibraryKind.JELLYFIN, parsePublicServerKind("""{"ProductName":"Jellyfin Server"}"""))
        assertEquals(LibraryKind.JELLYFIN, parsePublicServerKind("""{"ProductName":"Emby Server"}"""))
        assertEquals(LibraryKind.FEINIU, parsePublicServerKind("""{"ProductName":"fnOS Media"}"""))
        assertEquals(LibraryKind.JELLYFIN, parsePublicServerKind("""{"ProductName":"UGREEN"}"""))
        assertEquals(LibraryKind.PLEX, parsePublicServerKind("""{"ProductName":"Plex Media Server"}"""))
        assertNull(parsePublicServerKind(""))
    }

    @Test
    fun probeDetectsJellyfinAndPlexOverHttp() = runBlocking {
        server.createContext("/jellyfin/identity") { ex ->
            ex.sendResponseHeaders(404, -1); ex.close()
        }
        server.createContext("/jellyfin/System/Info/Public") { ex ->
            val b = """{"ProductName":"Jellyfin Server"}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong()); ex.responseBody.use { it.write(b) }; ex.close()
        }
        server.createContext("/plex/identity") { ex ->
            val b = """<MediaContainer machineIdentifier="abc"/>""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong()); ex.responseBody.use { it.write(b) }; ex.close()
        }
        server.start()
        val client = LibraryClient(OkHttpClient())
        assertEquals(LibraryKind.JELLYFIN, client.probeLibraryKind("http://127.0.0.1:$port/jellyfin"))
        assertEquals(LibraryKind.PLEX, client.probeLibraryKind("http://127.0.0.1:$port/plex"))
        assertNull(client.probeLibraryKind("not a url"))
    }

    @Test
    fun probeDetectsFeiniuOverSignedSysConfig() = runBlocking {
        server.createContext("/fn/identity") { ex -> ex.sendResponseHeaders(404, -1); ex.close() }
        server.createContext("/fn/v/api/v1/sys/config") { ex ->
            val authx = ex.requestHeaders.getFirst("Authx").orEmpty()
            val b = """{"code":0,"data":{"name":"fnOS"},"authx":"$authx"}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong()); ex.responseBody.use { it.write(b) }; ex.close()
        }
        server.start()
        val client = LibraryClient(OkHttpClient())
        assertEquals(LibraryKind.FEINIU, client.probeLibraryKind("http://127.0.0.1:$port/fn"))
    }
}
