package com.example.alistmpv.dlna

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.alistmpv.MainActivity
import com.example.alistmpv.R
import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.ui.player.PlayerActivity
import fi.iki.elonen.NanoHTTPD
import java.net.DatagramPacket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/**
 * DLNA 接收端（MediaRenderer，对应原版 dlna.receiver.DlnaReceiverService）。
 * 精简实现：SSDP 组播响应 + NanoHTTPD 提供设备描述 / AVTransport 控制；
 * 收到 SetAVTransportURI + Play 后以 libmpv 播放器打开该 URL。
 */
class DlnaReceiverService : Service() {

    private var ssdpThread: Thread? = null
    @Volatile
    private var running = false
    private var multicastLock: WifiManager.MulticastLock? = null
    private var httpServer: HttpServer? = null
    private val pendingUri = AtomicReference<String?>(null)
    private var uuid: String = ""

    override fun onCreate() {
        super.onCreate()
        uuid = getSharedPreferences("dlna", MODE_PRIVATE).let { sp ->
            sp.getString("uuid", null) ?: ("uuid:" + UUID.randomUUID().toString()).also {
                sp.edit().putString("uuid", it).apply()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
        nm?.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, AppText.t("DLNA 接收端", "DLNA receiver"), NotificationManager.IMPORTANCE_LOW).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
        )
        val pending = PendingIntent.getActivity(
            this, 0, Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(AppText.t("DLNA 接收端运行中", "DLNA receiver running"))
            .setContentText("http://${ip()}:$HTTP_PORT/description.xml")
            .setContentIntent(pending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startServer()
        return START_STICKY
    }

    private fun startServer() {
        if (running) return
        running = true
        runCatching {
            val lock = (getSystemService(WIFI_SERVICE) as WifiManager)
                .createMulticastLock("alistmpv-dlna")
            lock.setReferenceCounted(false)
            lock.acquire()
            multicastLock = lock
        }
        httpServer = HttpServer(HTTP_PORT).also {
            runCatching { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true) }
                .onFailure { Log.e(TAG, AppText.t("DLNA HTTP 启动失败", "DLNA HTTP start failed"), it) }
        }
        ssdpThread = Thread({ ssdpLoop() }, "dlna-ssdp").apply {
            isDaemon = true
            start()
        }
        lastStatus = AppText.t("DLNA 接收端已启动 ${ip()}:$HTTP_PORT", "DLNA receiver started ${ip()}:$HTTP_PORT")
    }

    private fun ssdpLoop() {
        var sock: MulticastSocket? = null
        try {
            sock = MulticastSocket(null).apply {
                reuseAddress = true
                bind(InetSocketAddress(1900))
                soTimeout = 1000
                joinGroup(InetSocketAddress(InetAddress.getByName(SSDP_ADDR), SSDP_PORT), null)
            }
            val buf = ByteArray(8192)
            while (running) {
                val p = DatagramPacket(buf, buf.size)
                try {
                    sock.receive(p)
                } catch (_: SocketTimeoutException) {
                    continue
                }
                val req = String(p.data, 0, p.length, Charsets.UTF_8)
                if (!req.startsWith("M-SEARCH", ignoreCase = true)) continue
                if (!req.contains("ssdp:discover", ignoreCase = true)) continue
                val location = "http://${ip()}:$HTTP_PORT/description.xml"
                val targets = listOf(
                    "upnp:rootdevice" to "$uuid::upnp:rootdevice",
                    uuid to uuid,
                    "urn:schemas-upnp-org:device:MediaRenderer:1" to "$uuid::urn:schemas-upnp-org:device:MediaRenderer:1",
                    "urn:schemas-upnp-org:service:AVTransport:1" to "$uuid::urn:schemas-upnp-org:service:AVTransport:1",
                    "urn:schemas-upnp-org:service:RenderingControl:1" to "$uuid::urn:schemas-upnp-org:service:RenderingControl:1",
                    "urn:schemas-upnp-org:service:ConnectionManager:1" to "$uuid::urn:schemas-upnp-org:service:ConnectionManager:1"
                )
                for ((st, usn) in targets) {
                    if (!req.contains(st, ignoreCase = true) && !req.contains("ssdp:all", ignoreCase = true)) continue
                    val resp = "HTTP/1.1 200 OK\r\n" +
                        "CACHE-CONTROL: max-age=1800\r\n" +
                        "EXT:\r\n" +
                        "LOCATION: $location\r\n" +
                        "SERVER: Android UPnP/1.0 AlistMpvReplica/1.0\r\n" +
                        "ST: $st\r\n" +
                        "USN: $usn\r\n\r\n"
                    val bytes = resp.toByteArray(Charsets.UTF_8)
                    runCatching { sock.send(DatagramPacket(bytes, bytes.size, p.address, p.port)) }
            lastStatus = AppText.t("已响应 SSDP 搜索 ${p.address.hostAddress} ($st)", "Responded to SSDP search ${p.address.hostAddress} ($st)")
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, AppText.t("SSDP 循环异常", "SSDP loop error"), t)
            lastStatus = AppText.t("SSDP 异常: ${t.message}", "SSDP error: ${t.message}")
        } finally {
            runCatching { sock?.close() }
        }
    }

    private fun launchPlayer(url: String) {
        runCatching {
            val intent = Intent(this, PlayerActivity::class.java)
                .putExtra(PlayerActivity.EXTRA_PATH, url)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
        lastStatus = AppText.t("DLNA 播放: $url", "DLNA play: $url")
    }.onFailure { lastStatus = AppText.t("DLNA 启动播放器失败: ${it.message}", "DLNA failed to launch player: ${it.message}") }
    }

    override fun onDestroy() {
        running = false
        runCatching { httpServer?.stop() }
        runCatching { multicastLock?.release() }
        ssdpThread?.interrupt()
        super.onDestroy()
    }

    private inner class HttpServer(port: Int) : NanoHTTPD(port) {

        override fun serve(session: IHTTPSession): Response {
            val path = session.uri ?: "/"
            return when {
                session.method == Method.GET && path == "/description.xml" ->
                    xml(descriptionXml())
                session.method == Method.GET && path == "/scpd/AVTransport.xml" ->
                    xml(SCPD_AV_TRANSPORT)
                session.method == Method.GET && path == "/scpd/RenderingControl.xml" ->
                    xml(SCPD_RENDERING)
                session.method == Method.GET && path == "/scpd/ConnectionManager.xml" ->
                    xml(SCPD_CONNECTION)
                session.method == Method.POST && path.startsWith("/upnp/control/") -> {
                    // 必须用 parseBody 读取（直接 readBytes 会等连接关闭直到超时）
                    val files = HashMap<String, String>()
                    runCatching { session.parseBody(files) }
                    val body = files["postData"].orEmpty()
                    val soap = session.headers["soapaction"]?.trim('"').orEmpty()
                    val action = soap.substringAfterLast('#').ifBlank {
                        body.substringAfter("<u:", "").substringBefore(" xmlns", "").ifBlank { "Unknown" }
                    }
                    val service = soap.substringAfter("service:").substringBefore(":").ifBlank { "AVTransport" }
                    handleSoap(service, action, body)
                }
                else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "not found")
            }
        }

        private fun xml(text: String): Response =
            newFixedLengthResponse(Response.Status.OK, "text/xml; charset=utf-8", text)

        private fun handleSoap(service: String, action: String, body: String): Response {
            val outArgs: String = when (action) {
                "SetAVTransportURI" -> {
                    val uri = unescapeXml(tag(body, "CurrentURI"))
                    if (uri.isNotBlank()) {
                        pendingUri.set(uri)
        lastStatus = AppText.t("收到投屏 URI: $uri", "Received cast URI: $uri")
                    }
                    ""
                }
                "Play" -> {
                    val uri = pendingUri.get()
                    if (uri != null) launchPlayer(uri)
                    ""
                }
                "Pause" -> "TransportState=Paused;"
                "Stop" -> "TransportState=Stopped;"
                "GetTransportInfo" ->
                    "<TransportState>PLAYING</TransportState><TransportStatus>OK</TransportStatus><CurrentTransportActions>Play,Pause,Stop</CurrentTransportActions>"
                "GetMediaInfo" ->
                    "<NrTracks>1</NrTracks><MediaDuration>00:00:00</MediaDuration><CurrentURI>${escapeXml(pendingUri.get().orEmpty())}</CurrentURI><CurrentURIMetaData></CurrentURIMetaData>"
                "GetPositionInfo" ->
                    "<Track>1</Track><TrackDuration>00:00:00</TrackDuration><TrackURI>${escapeXml(pendingUri.get().orEmpty())}</TrackURI><RelTime>00:00:00</RelTime><AbsTime>00:00:00</AbsTime>"
                "GetVolume" -> "<CurrentVolume>100</CurrentVolume>"
                "GetProtocolInfo" ->
                    "<Source></Source><Sink>http-get:*:video/mp4:*,http-get:*:video/x-matroska:*,http-get:*:video/webm:*,http-get:*:audio/mpeg:*,http-get:*:audio/mp4:*,http-get:*:audio/flac:*,http-get:*:application/octet-stream:*</Sink>"
                else -> ""
            }
            Log.d(TAG, "SOAP $action ($service) -> ${outArgs.take(80)}")
            val env = "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
                "<s:Body><u:${action}Response xmlns:u=\"urn:schemas-upnp-org:service:$service:1\">$outArgs</u:${action}Response></s:Body></s:Envelope>"
            return xml(env)
        }
    }

    private fun ip(): String = localIpv4() ?: "127.0.0.1"

    private fun descriptionXml(): String {
        val base = "http://${ip()}:$HTTP_PORT"
        return """<?xml version="1.0" encoding="utf-8"?>
<root xmlns="urn:schemas-upnp-org:device-1-0">
<specVersion><major>1</major><minor>0</minor></specVersion>
<URLBase>$base</URLBase>
<device>
<deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
<friendlyName>AlistMpv Renderer</friendlyName>
<manufacturer>AlistMpv Replica</manufacturer>
<manufacturerURL>http://localhost/</manufacturerURL>
<modelDescription>AlistMpv DLNA Renderer</modelDescription>
<modelName>AlistMpv Renderer</modelName>
<modelNumber>0.1.0</modelNumber>
<UDN>$uuid</UDN>
<serviceList>
<service><serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType><serviceId>urn:upnp-org:serviceId:AVTransport</serviceId><SCPDURL>/scpd/AVTransport.xml</SCPDURL><controlURL>/upnp/control/AVTransport</controlURL><eventSubURL>/upnp/event/AVTransport</eventSubURL></service>
<service><serviceType>urn:schemas-upnp-org:service:RenderingControl:1</serviceType><serviceId>urn:upnp-org:serviceId:RenderingControl</serviceId><SCPDURL>/scpd/RenderingControl.xml</SCPDURL><controlURL>/upnp/control/RenderingControl</controlURL><eventSubURL>/upnp/event/RenderingControl</eventSubURL></service>
<service><serviceType>urn:schemas-upnp-org:service:ConnectionManager:1</serviceType><serviceId>urn:upnp-org:serviceId:ConnectionManager</serviceId><SCPDURL>/scpd/ConnectionManager.xml</SCPDURL><controlURL>/upnp/control/ConnectionManager</controlURL><eventSubURL>/upnp/event/ConnectionManager</eventSubURL></service>
</serviceList>
</device>
</root>"""
    }

    companion object {
        private const val TAG = "DlnaReceiverService"
        private const val CHANNEL_ID = "com.example.alistmpv.dlna"
        private const val NOTIFICATION_ID = 2
        const val HTTP_PORT = 45123
        private const val SSDP_ADDR = "239.255.255.250"
        private const val SSDP_PORT = 1900
        const val ACTION_STOP = "com.example.alistmpv.dlna.ACTION_STOP"

        @Volatile
    var lastStatus: String = AppText.t("未启动", "Not started")
            private set

        fun start(context: Context) {
            runCatching {
                context.startForegroundService(Intent(context, DlnaReceiverService::class.java))
        }.onFailure { Log.e(TAG, AppText.t("启动 DlnaReceiverService 失败", "Failed to start DlnaReceiverService"), it) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DlnaReceiverService::class.java))
        lastStatus = AppText.t("已停止", "Stopped")
        }
    }
}

internal fun localIpv4(): String? {
    return runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
        var fallback: String? = null
        for (ni in ifaces) {
            if (!ni.isUp || ni.isLoopback) continue
            for (addr in ni.inetAddresses) {
                if (!addr.isLoopbackAddress && addr.address.size == 4) {
                    val s = addr.hostAddress ?: continue
                    if (ni.name.startsWith("wlan") || ni.name.startsWith("eth")) return@runCatching s
                    if (fallback == null) fallback = s
                }
            }
        }
        fallback
    }.getOrNull()
}

internal fun tag(body: String, name: String): String {
    val m = Regex("<(?:[A-Za-z0-9]+:)?$name(?:\\s[^>]*)?>(.*?)</(?:[A-Za-z0-9]+:)?$name>", RegexOption.DOT_MATCHES_ALL)
        .find(body)
    return m?.groupValues?.get(1)?.trim().orEmpty()
}

internal fun unescapeXml(s: String): String = s
    .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
    .replace("&apos;", "'").replace("&amp;", "&").trim()

internal fun escapeXml(s: String): String = s
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    .replace("\"", "&quot;").replace("'", "&apos;")

private const val SCPD_AV_TRANSPORT = """<?xml version="1.0" encoding="utf-8"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>SetAVTransportURI</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>CurrentURI</name><direction>in</direction><relatedStateVariable>AVTransportURI</relatedStateVariable></argument><argument><name>CurrentURIMetaData</name><direction>in</direction><relatedStateVariable>AVTransportURIMetaData</relatedStateVariable></argument></argumentList></action>
<action><name>Play</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>Speed</name><direction>in</direction><relatedStateVariable>TransportPlaySpeed</relatedStateVariable></argument></argumentList></action>
<action><name>Pause</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument></argumentList></action>
<action><name>Stop</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument></argumentList></action>
<action><name>Seek</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>Unit</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_SeekMode</relatedStateVariable></argument><argument><name>Target</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_SeekTarget</relatedStateVariable></argument></argumentList></action>
<action><name>GetTransportInfo</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>CurrentTransportState</name><direction>out</direction><relatedStateVariable>TransportState</relatedStateVariable></argument><argument><name>CurrentTransportStatus</name><direction>out</direction><relatedStateVariable>TransportStatus</relatedStateVariable></argument><argument><name>CurrentSpeed</name><direction>out</direction><relatedStateVariable>TransportPlaySpeed</relatedStateVariable></argument></argumentList></action>
<action><name>GetMediaInfo</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>NrTracks</name><direction>out</direction><relatedStateVariable>NumberOfTracks</relatedStateVariable></argument><argument><name>MediaDuration</name><direction>out</direction><relatedStateVariable>CurrentMediaDuration</relatedStateVariable></argument><argument><name>CurrentURI</name><direction>out</direction><relatedStateVariable>AVTransportURI</relatedStateVariable></argument><argument><name>CurrentURIMetaData</name><direction>out</direction><relatedStateVariable>AVTransportURIMetaData</relatedStateVariable></argument></argumentList></action>
<action><name>GetPositionInfo</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>Track</name><direction>out</direction><relatedStateVariable>CurrentTrack</relatedStateVariable></argument><argument><name>TrackDuration</name><direction>out</direction><relatedStateVariable>CurrentTrackDuration</relatedStateVariable></argument><argument><name>TrackURI</name><direction>out</direction><relatedStateVariable>CurrentTrackURI</relatedStateVariable></argument><argument><name>RelTime</name><direction>out</direction><relatedStateVariable>RelativeTimePosition</relatedStateVariable></argument><argument><name>AbsTime</name><direction>out</direction><relatedStateVariable>AbsoluteTimePosition</relatedStateVariable></argument></argumentList></action>
</actionList><serviceStateTable>
<stateVariable sendEvents="no"><name>TransportState</name><dataType>string</dataType><allowedValueList><allowedValue>STOPPED</allowedValue><allowedValue>PLAYING</allowedValue><allowedValue>PAUSED_PLAYBACK</allowedValue></allowedValueList></stateVariable>
<stateVariable sendEvents="no"><name>TransportStatus</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>TransportPlaySpeed</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>NumberOfTracks</name><dataType>ui4</dataType></stateVariable>
<stateVariable sendEvents="no"><name>CurrentMediaDuration</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>AVTransportURI</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>AVTransportURIMetaData</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>CurrentTrack</name><dataType>ui4</dataType></stateVariable>
<stateVariable sendEvents="no"><name>CurrentTrackDuration</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>CurrentTrackURI</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>RelativeTimePosition</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>AbsoluteTimePosition</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>A_ARG_TYPE_InstanceID</name><dataType>ui4</dataType></stateVariable>
<stateVariable sendEvents="no"><name>A_ARG_TYPE_SeekMode</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="no"><name>A_ARG_TYPE_SeekTarget</name><dataType>string</dataType></stateVariable>
</serviceStateTable></scpd>"""

private const val SCPD_RENDERING = """<?xml version="1.0" encoding="utf-8"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>GetVolume</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>Channel</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_Channel</relatedStateVariable></argument><argument><name>CurrentVolume</name><direction>out</direction><relatedStateVariable>Volume</relatedStateVariable></argument></argumentList></action>
<action><name>SetVolume</name><argumentList><argument><name>InstanceID</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_InstanceID</relatedStateVariable></argument><argument><name>Channel</name><direction>in</direction><relatedStateVariable>A_ARG_TYPE_Channel</relatedStateVariable></argument><argument><name>DesiredVolume</name><direction>in</direction><relatedStateVariable>Volume</relatedStateVariable></argument></argumentList></action>
</actionList><serviceStateTable>
<stateVariable sendEvents="no"><name>Volume</name><dataType>ui2</dataType></stateVariable>
<stateVariable sendEvents="no"><name>A_ARG_TYPE_InstanceID</name><dataType>ui4</dataType></stateVariable>
<stateVariable sendEvents="no"><name>A_ARG_TYPE_Channel</name><dataType>string</dataType></stateVariable>
</serviceStateTable></scpd>"""

private const val SCPD_CONNECTION = """<?xml version="1.0" encoding="utf-8"?>
<scpd xmlns="urn:schemas-upnp-org:service-1-0"><specVersion><major>1</major><minor>0</minor></specVersion><actionList>
<action><name>GetProtocolInfo</name><argumentList><argument><name>Source</name><direction>out</direction><relatedStateVariable>SourceProtocolInfo</relatedStateVariable></argument><argument><name>Sink</name><direction>out</direction><relatedStateVariable>SinkProtocolInfo</relatedStateVariable></argument></argumentList></action>
</actionList><serviceStateTable>
<stateVariable sendEvents="no"><name>SourceProtocolInfo</name><dataType>string</dataType></stateVariable>
<stateVariable sendEvents="yes"><name>SinkProtocolInfo</name><dataType>string</dataType></stateVariable>
</serviceStateTable></scpd>"""
