package com.example.alistmpv.dlna

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n

data class DlnaDevice(
    val name: String,
    val location: String,
    val controlUrl: String,
    val udn: String
)

/** DLNA 发送端：SSDP 搜索 MediaRenderer，本地文件经内置 HTTP 服务暴露后推送 AVTransport（M8）。 */
class DlnaCastActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent { CastScreen() } }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(android.content.Intent(context, DlnaCastActivity::class.java))
        }
    }
}

@Composable
private fun CastScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var media by remember { mutableStateOf("/sdcard/Download/flower.mp4") }
    var devices by remember { mutableStateOf<List<DlnaDevice>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var fileServer by remember { mutableStateOf<FileHttpServer?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(L("DLNA 投屏", "DLNA casting"), style = MaterialTheme.typography.titleLarge)
        Text(L("接收端: ${DlnaReceiverService.lastStatus}", "Receiver: ${DlnaReceiverService.lastStatus}"), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = media,
            onValueChange = { media = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(L("媒体路径或 URL（本地文件将启动 8766 端口 HTTP 服务）", "Media path or URL (local files start an HTTP server on port 8766)")) },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = {
                busy = true
                status = NeoL10n.t(context, "正在搜索 DLNA 设备（3s）…", "Searching DLNA devices (3s)…")
                scope.launch {
                    val list = withContext(Dispatchers.IO) { DlnaDiscovery.discover(3000) }
                    devices = list
                    status = if (list.isEmpty()) NeoL10n.t(context, "未发现 MediaRenderer 设备（需同一局域网）", "No MediaRenderer devices found (same LAN required)")
                    else NeoL10n.t(context, "发现 ${list.size} 个设备", "Found ${list.size} devices")
                    busy = false
                }
            }) { Text(L("搜索设备", "Search devices")) }
            Button(enabled = !busy, onClick = {
                DlnaReceiverService.start(context)
                status = NeoL10n.t(context, "已请求启动 DLNA 接收端（45123 端口）", "Requested DLNA receiver start (port 45123)")
            }) { Text(L("启动接收端", "Start receiver")) }
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium)
        if (devices.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(8.dp)) {
                    devices.forEach { d ->
                        Text(
                            "▶ ${d.name}\n${d.controlUrl}",
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                busy = true
                                status = NeoL10n.t(context, "正在投屏到 ${d.name}…", "Casting to ${d.name}…")
                                scope.launch {
                                    val url = withContext(Dispatchers.IO) {
                                        runCatching {
                                            if (media.startsWith("http://") || media.startsWith("https://")) {
                                                media
                                            } else {
                                                val f = File(media)
                                                if (!f.isFile) return@runCatching ""
                                                val srv = fileServer ?: FileHttpServer(8766, f).also {
                                                    it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
                                                    fileServer = it
                                                }
                                                "http://${localIpv4() ?: "127.0.0.1"}:8766/${URLEncoder.encode(f.name, "UTF-8").replace("+", "%20")}"
                                            }
                                        }.getOrDefault("")
                                    }
                                    if (url.isBlank()) {
                                        status = NeoL10n.t(context, "媒体文件不存在: $media", "Media file not found: $media")
                                    } else {
                                        status = withContext(Dispatchers.IO) { DlnaDiscovery.cast(d, url, File(media).name) }
                                    }
                                    busy = false
                                }
                            }.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

object DlnaDiscovery {
    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900

    fun discover(timeoutMs: Long = 3000): List<DlnaDevice> {
        val found = LinkedHashMap<String, DlnaDevice>()
        val sock = runCatching { DatagramSocket() }.getOrNull() ?: return emptyList()
        try {
            sock.soTimeout = 500
            val msg = "M-SEARCH * HTTP/1.1\r\n" +
                "HOST: $SSDP_ADDR:$SSDP_PORT\r\n" +
                "MAN: \"ssdp:discover\"\r\n" +
                "MX: 1\r\n" +
                "ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n\r\n"
            val addr = InetAddress.getByName(SSDP_ADDR)
            repeat(2) {
                val bytes = msg.toByteArray(Charsets.UTF_8)
                runCatching { sock.send(DatagramPacket(bytes, bytes.size, addr, SSDP_PORT)) }
            }
            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(8192)
            val client = OkHttpClient.Builder()
                .connectTimeout(2, TimeUnit.SECONDS).readTimeout(2, TimeUnit.SECONDS).build()
            while (System.currentTimeMillis() < deadline) {
                val p = DatagramPacket(buf, buf.size)
                try {
                    sock.receive(p)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val text = String(p.data, 0, p.length, Charsets.UTF_8)
                android.util.Log.d("DlnaDiscovery", "recv from ${p.address}:${p.port} [${text.length}]")
                val loc = text.lines()
                    .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
                    ?.substringAfter(":", "")
                    ?.trim()
                    .orEmpty()
                if (loc.isBlank() || found.values.any { it.location == loc }) continue
                val dev = fetchDevice(client, loc) ?: continue
                found[dev.udn.ifBlank { loc }] = dev
            }
        } catch (t: Throwable) {
            android.util.Log.w("DlnaDiscovery", "discover error", t)
        } finally {
            runCatching { sock.close() }
        }
        android.util.Log.d("DlnaDiscovery", "discover result=${found.size}")
        return found.values.toList()
    }

    private fun fetchDevice(client: OkHttpClient, location: String): DlnaDevice? = runCatching {
        val xml = client.newCall(Request.Builder().url(location).build()).execute().use {
            it.body.string()
        }
        val name = tag(xml, "friendlyName").ifBlank { AppText.t("DLNA 设备", "DLNA device") }
        val udn = tag(xml, "UDN")
        val block = Regex(
            "<service>(?:(?!</service>).)*AVTransport(?:(?!</service>).)*</service>",
            RegexOption.DOT_MATCHES_ALL
        ).find(xml)?.value.orEmpty()
        val ctrl = tag(block, "controlURL").ifBlank { "/upnp/control/AVTransport" }
        val resolved = if (ctrl.startsWith("http://") || ctrl.startsWith("https://")) ctrl
        else URL(URL(location), ctrl).toString()
        DlnaDevice(name, location, resolved, udn)
    }.onFailure { android.util.Log.w("DlnaDiscovery", "fetch $location failed", it) }.getOrNull()

    fun cast(device: DlnaDevice, mediaUrl: String, title: String): String = runCatching {
        val client = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).build()
        val didl = "<DIDL-Lite xmlns=\"urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/\" " +
            "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" " +
            "xmlns:upnp=\"urn:schemas-upnp-org:metadata-1-0/upnp/\">" +
            "<item id=\"0\" parentID=\"-1\" restricted=\"1\"><dc:title>${escapeXml(title)}</dc:title>" +
            "<upnp:class>object.item.videoItem</upnp:class>" +
            "<res protocolInfo=\"http-get:*:video/mp4:*\">${escapeXml(mediaUrl)}</res></item></DIDL-Lite>"
        val setUri = soap("SetAVTransportURI",
            "<InstanceID>0</InstanceID><CurrentURI>${escapeXml(mediaUrl)}</CurrentURI>" +
                "<CurrentURIMetaData>${escapeXml(didl)}</CurrentURIMetaData>")
        postSoap(client, device.controlUrl, "urn:schemas-upnp-org:service:AVTransport:1#SetAVTransportURI", setUri)
        val play = soap("Play", "<InstanceID>0</InstanceID><Speed>1</Speed>")
        postSoap(client, device.controlUrl, "urn:schemas-upnp-org:service:AVTransport:1#Play", play)
        AppText.t("已投屏到 ${device.name}: $mediaUrl", "Casting to ${device.name}: $mediaUrl")
    }.getOrElse { AppText.t("投屏失败: ${it.message}", "Cast failed: ${it.message}") }

    private fun soap(action: String, args: String): String =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body><u:$action xmlns:u=\"urn:schemas-upnp-org:service:AVTransport:1\">$args</u:$action></s:Body></s:Envelope>"

    private fun postSoap(client: OkHttpClient, controlUrl: String, action: String, body: String) {
        val req = Request.Builder()
            .url(controlUrl)
            .header("Content-Type", "text/xml; charset=utf-8")
            .header("SOAPACTION", "\"$action\"")
            .post(body.toRequestBody("text/xml; charset=utf-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("SOAP ${action.substringAfterLast('#')} HTTP ${resp.code}")
            }
        }
    }
}

/** 供接收端拉取本地媒体文件的单文件 HTTP 服务（支持 Range）。 */
class FileHttpServer(port: Int, private val file: File) : NanoHTTPD(port) {
    override fun serve(session: IHTTPSession): Response {
        if (session.method != Method.GET && session.method != Method.HEAD) {
            return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, "text/plain", "")
        }
        val mime = mimeOf(file.name)
        val len = file.length()
        val range = session.headers["range"]
        if (range != null && range.startsWith("bytes=")) {
            val parts = range.removePrefix("bytes=").split("-")
            val start = parts.getOrNull(0)?.toLongOrNull() ?: 0L
            val endRaw = parts.getOrNull(1)?.toLongOrNull()
            val end = (endRaw ?: (len - 1)).coerceAtMost(len - 1)
            if (start in 0..end) {
                val stream = FileInputStream(file).apply { skip(start) }
                val resp = newFixedLengthResponse(
                    Response.Status.PARTIAL_CONTENT, mime, stream, end - start + 1
                )
                resp.addHeader("Content-Range", "bytes $start-$end/$len")
                resp.addHeader("Accept-Ranges", "bytes")
                return resp
            }
        }
        val resp = newFixedLengthResponse(Response.Status.OK, mime, FileInputStream(file), len)
        resp.addHeader("Accept-Ranges", "bytes")
        return resp
    }

    private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "webm" -> "video/webm"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "ts" -> "video/mp2t"
        "mp3" -> "audio/mpeg"
        "flac" -> "audio/flac"
        "m4a", "aac" -> "audio/mp4"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        else -> "application/octet-stream"
    }
}
