package com.example.alistmpv.domain.network

import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.InputStream
import java.net.URLDecoder
import javax.xml.parsers.DocumentBuilderFactory

/**
 * WebDAV 客户端（M2）：PROPFIND 列目录，对应原版 NetworkProtocol.WEBDAV 的浏览能力。
 * SMB/FTP 留待后续；此处先提供可工作的 WebDAV 实现与可单元测试的 XML 解析。
 */
class WebDavClient(
    private val client: OkHttpClient,
    private val connection: NetworkConnection
) {
    fun list(path: String = connection.path): List<NetworkFile> {
        val url = buildUrl(path)
        val propfindBody = """<?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:">
              <d:prop>
                <d:displayname/>
                <d:getcontentlength/>
                <d:getlastmodified/>
                <d:resourcetype/>
              </d:prop>
            </d:propfind>""".trimIndent()
        val builder = Request.Builder()
            .url(url)
            .method("PROPFIND", propfindBody.toRequestBody("application/xml; charset=utf-8".toMediaType()))
            .header("Depth", "1")
        if (!connection.isAnonymous && connection.username.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(connection.username, connection.password))
        }
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("WebDAV HTTP ${resp.code}")
            val input = resp.body?.byteStream() ?: return emptyList()
            return parseMultistatus(input, path)
        }
    }

    private fun buildUrl(path: String): String {
        val scheme = if (connection.useHttps) "https" else "http"
        val port = connection.effectivePort()
        val portSuffix = if ((connection.useHttps && port == 443) || (!connection.useHttps && port == 80)) "" else ":$port"
        val joined = path.ifBlank { connection.path }.let { if (it.startsWith("/")) it else "/$it" }
        return "$scheme://${connection.host}$portSuffix$joined"
    }

    companion object {
        /** 解析 WebDAV PROPFIND 的 multistatus XML，返回目录项列表。 */
        fun parseMultistatus(input: InputStream, basePath: String = "/"): List<NetworkFile> {
            val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val doc = factory.newDocumentBuilder().parse(input)
            val responses = doc.getElementsByTagNameNS("*", "response")
            val result = ArrayList<NetworkFile>()
            for (i in 0 until responses.length) {
                val resp = responses.item(i) as? Element ?: continue
                val href = findFirst(resp, "href")?.textContent?.trim().orEmpty()
                if (href.isBlank()) continue
                val decodedName = runCatching {
                    URLDecoder.decode(href.trimEnd('/').substringAfterLast('/'), "UTF-8")
                }.getOrDefault(href.trimEnd('/').substringAfterLast('/'))
                if (decodedName.isBlank() || href.trimEnd('/') == basePath.trimEnd('/')) continue
                val isDir = findFirst(resp, "collection") != null
                val length = findFirst(resp, "getcontentlength")?.textContent?.trim()?.toLongOrNull() ?: 0L
                val modified = findFirst(resp, "getlastmodified")?.textContent?.trim().orEmpty()
                result.add(
                    NetworkFile(
                        name = decodedName,
                        path = href,
                        isDirectory = isDir,
                        size = length,
                        modifiedAt = parseHttpDate(modified),
                        uri = href
                    )
                )
            }
            return result
        }

        private fun parseHttpDate(s: String): Long =
            runCatching {
                java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.US)
                    .parse(s)?.time ?: 0L
            }.getOrDefault(0L)

        private fun findFirst(element: Element, localName: String): Element? {
            val children = element.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType == Node.ELEMENT_NODE) {
                    val child = node as Element
                    val ln = child.localName ?: child.nodeName.substringAfter(':')
                    if (ln.equals(localName, ignoreCase = true)) return child
                    val nested = findFirst(child, localName)
                    if (nested != null) return nested
                }
            }
            return null
        }
    }
}
