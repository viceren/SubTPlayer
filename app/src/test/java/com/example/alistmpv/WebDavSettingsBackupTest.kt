package com.example.alistmpv

import com.example.alistmpv.prefs.WebDavSettingsBackup
import com.sun.net.httpserver.HttpServer
import okhttp3.Credentials
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference

class WebDavSettingsBackupTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private val stored = AtomicReference<String>("")
    private val authSeen = AtomicReference<String?>(null)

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
    fun uploadAndDownloadWithBasicAuth() {
        val expectedAuth = Credentials.basic("alice", "secret", StandardCharsets.UTF_8)
        server.createContext("/backup/settings.json") { ex ->
            val auth = ex.requestHeaders.getFirst("Authorization")
            authSeen.set(auth)
            if (auth != expectedAuth) {
                ex.sendResponseHeaders(401, -1)
                ex.close()
                return@createContext
            }
            if (ex.requestMethod == "PUT") {
                stored.set(ex.requestBody.readBytes().toString(StandardCharsets.UTF_8))
                ex.sendResponseHeaders(201, -1)
            } else {
                val bytes = stored.get().toByteArray(StandardCharsets.UTF_8)
                ex.sendResponseHeaders(200, bytes.size.toLong())
                ex.responseBody.use { it.write(bytes) }
            }
            ex.close()
        }
        server.start()
        val url = "http://127.0.0.1:$port/backup/settings.json"
        val json = """{"version":1,"settings":{"k":{"type":"string","value":"中文"}}}"""

        val up = WebDavSettingsBackup.upload(url, "alice", "secret", json)
        assertTrue(up.isSuccess)
        assertEquals(expectedAuth, authSeen.get())
        assertEquals(json, stored.get())

        val down = WebDavSettingsBackup.download(url, "alice", "secret")
        assertTrue(down.isSuccess)
        assertEquals(json, down.getOrThrow())
    }

    @Test
    fun badUrlAndHttpErrorReturnFailure() {
        server.createContext("/denied") { ex ->
            ex.sendResponseHeaders(403, -1)
            ex.close()
        }
        server.start()
        assertTrue(WebDavSettingsBackup.upload("ftp://invalid", json = "{}").isFailure)
        val failed = WebDavSettingsBackup.download("http://127.0.0.1:$port/denied")
        assertTrue(failed.isFailure)
        assertTrue(failed.exceptionOrNull()?.message.orEmpty().contains("HTTP 403"))
    }
}
