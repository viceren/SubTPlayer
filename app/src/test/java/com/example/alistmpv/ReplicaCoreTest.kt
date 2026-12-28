package com.example.alistmpv

import com.example.alistmpv.domain.danmu.AnimeEpisodeParser
import com.example.alistmpv.domain.danmu.DandanplayClient
import com.example.alistmpv.domain.danmu.DandanplayDanmaku
import com.example.alistmpv.domain.danmu.parseDandanplayComment
import com.example.alistmpv.domain.danmu.parseDandanplayXml
import com.example.alistmpv.domain.library.normalizeLibraryBaseUrl
import com.example.alistmpv.domain.library.parseJellyfinAuth
import com.example.alistmpv.domain.library.parseJellyfinItems
import com.example.alistmpv.domain.library.parseJellyfinViews
import com.example.alistmpv.domain.library.parsePlexItems
import com.example.alistmpv.domain.library.parsePlexPin
import com.example.alistmpv.domain.library.parsePlexSections
import com.example.alistmpv.domain.library.plexPinLink
import com.example.alistmpv.domain.network.NetworkConnection
import com.example.alistmpv.domain.network.NetworkProtocol
import com.example.alistmpv.domain.network.WebDavClient
import com.example.alistmpv.domain.network.ftpRemoteChildPath
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.security.MessageDigest

class ReplicaCoreTest {

    @Test
    fun signatureMatchesSpec() {
        val client = DandanplayClient(OkHttpClient(), "https://api.dandanplay.net", "appid", "secret")
        val payload = "appid1700000000/api/v2/comment/123secret"
        val expected = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, client.generateSignature("appid", 1700000000L, "/api/v2/comment/123", "secret"))
    }

    @Test
    fun parsesEpisodeAndTitle() {
        assertEquals(12, AnimeEpisodeParser.extractEpisodeNumber("[SubGroup] Some Anime - 12 [1080p].mkv"))
        assertEquals(5, AnimeEpisodeParser.extractEpisodeNumber("某番 第5话.mp4"))
        assertEquals("Some Anime", AnimeEpisodeParser.extractTitle("[SubGroup] Some Anime - 12 [1080p].mkv"))
    }

    @Test
    fun parsesDanmaku() {
        val item = parseDandanplayComment(DandanplayDanmaku(cid = 1, p = "12.5,1,16777215,abc", m = "hello"))
        assertNotNull(item)
        assertEquals(12500L, item!!.timeMs)
        assertEquals(1, item.mode)
        assertEquals(0xFFFFFF, item.color)
        assertEquals("hello", item.text)

        val xml = """<i><d p="1.5,1,0,uid">a &lt;b&gt;</d></i>"""
        val list = parseDandanplayXml(xml)
        assertEquals(1, list.size)
        assertEquals("a <b>", list[0].text)
        assertEquals(1500L, list[0].timeMs)
    }

    @Test
    fun ftpChildPathNormalizesRootAndRelative() {
        assertEquals("name.mp4", ftpRemoteChildPath(".", "name.mp4"))
        assertEquals("/name.mp4", ftpRemoteChildPath("/", "name.mp4"))
        assertEquals("/name.mp4", ftpRemoteChildPath("", "name.mp4"))
        assertEquals("/videos/name.mp4", ftpRemoteChildPath("/videos/", "name.mp4"))
    }

    @Test
    fun parsesWebDavMultistatus() {
        val xml = """<?xml version="1.0" encoding="utf-8"?>
            <d:multistatus xmlns:d="DAV:">
              <d:response>
                <d:href>/dav/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/dav/movie.mkv</d:href>
                <d:propstat><d:prop>
                  <d:resourcetype/><d:getcontentlength>1048576</d:getcontentlength>
                  <d:getlastmodified>Mon, 01 Jan 2024 00:00:00 GMT</d:getlastmodified>
                </d:prop></d:propstat>
              </d:response>
              <d:response>
                <d:href>/dav/sub%20folder/</d:href>
                <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat>
              </d:response>
            </d:multistatus>"""
        val files = WebDavClient.parseMultistatus(xml.byteInputStream(), "/dav/")
        assertEquals(2, files.size)
        assertEquals("movie.mkv", files[0].name)
        assertEquals(1048576L, files[0].size)
        assertEquals(false, files[0].isDirectory)
        assertEquals("sub folder", files[1].name)
        assertEquals(true, files[1].isDirectory)
    }

    @Test
    fun parsesNetworkConnectionDefaults() {
        val ftp = com.example.alistmpv.domain.network.NetworkConnection(protocol = com.example.alistmpv.domain.network.NetworkProtocol.FTP, host = "192.168.1.10", path = "/")
        assertEquals(21, ftp.effectivePort())
        assertEquals("ftp://192.168.1.10:21/", ftp.baseUrl())

        val webdav = com.example.alistmpv.domain.network.NetworkConnection(
            protocol = com.example.alistmpv.domain.network.NetworkProtocol.WEBDAV, host = "nas.local", port = 5005,
            path = "/dav/", useHttps = true
        )
        assertEquals(5005, webdav.effectivePort())
        assertEquals("https://nas.local:5005/dav/", webdav.baseUrl())

        val smb = com.example.alistmpv.domain.network.NetworkConnection(protocol = com.example.alistmpv.domain.network.NetworkProtocol.SMB, host = "nas", path = "share")
        assertEquals(445, smb.effectivePort())
    }

    /** 真实 WebDAV multistatus 响应（来自本机测试服务器）解析验证。 */
    @Test
    fun parsesLiveWebDavMultistatus() {
        val xml = """<?xml version="1.0" encoding="utf-8"?><D:multistatus xmlns:D="DAV:">""" +
            """<D:response><D:href>/videos/</D:href><D:propstat><D:prop>""" +
            """<D:resourcetype><D:collection/></D:resourcetype></D:prop>""" +
            """<D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>""" +
            """<D:response><D:href>/videos/demo-tiny.mp4</D:href><D:propstat><D:prop>""" +
            """<D:resourcetype/><D:getcontentlength>262300</D:getcontentlength>""" +
            """<D:getcontenttype>video/mp4</D:getcontenttype>""" +
            """<D:getlastmodified>Fri, 18 Dec 2026 06:16:53 GMT</D:getlastmodified>""" +
            """<D:displayname>demo-tiny.mp4</D:displayname></D:prop>""" +
            """<D:status>HTTP/1.1 200 OK</D:status></D:propstat></D:response>""" +
            """</D:multistatus>"""
        val files = WebDavClient.parseMultistatus(xml.byteInputStream(), "/videos/")
        assertEquals(1, files.size)
        assertEquals("demo-tiny.mp4", files[0].name)
        assertEquals(262300L, files[0].size)
        assertEquals(false, files[0].isDirectory)
    }

    /** M8 DLNA：SOAP 标签提取 / XML 转义辅助函数。 */
    @Test
    fun dlnaXmlHelpers() {
        assertEquals(
            "http://192.168.1.5:8766/a%20b.mp4?x=1&y=2",
            com.example.alistmpv.dlna.unescapeXml("http://192.168.1.5:8766/a%20b.mp4?x=1&amp;y=2")
        )
        assertEquals("a&amp;b&lt;c&gt;", com.example.alistmpv.dlna.escapeXml("a&b<c>"))
        assertEquals(
            "/upnp/control/AVTransport",
            com.example.alistmpv.dlna.tag(
                "<service><serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType><controlURL>/upnp/control/AVTransport</controlURL></service>",
                "controlURL"
            )
        )
        assertEquals(
            "/sdcard/Download/flower.mp4",
            com.example.alistmpv.dlna.tag(
                "<u:SetAVTransportURI xmlns:u=\"urn:schemas-upnp-org:service:AVTransport:1\"><InstanceID>0</InstanceID><CurrentURI>/sdcard/Download/flower.mp4</CurrentURI><CurrentURIMetaData></CurrentURIMetaData></u:SetAVTransportURI>",
                "CurrentURI"
            )
        )
        assertEquals("", com.example.alistmpv.dlna.tag("<a></a>", "CurrentURI"))
    }

    /** 视频剪辑时间输入解析（ss / mm:ss / hh:mm:ss） */
    @Test
    fun parsesClipClockTimes() {
        val p = com.example.alistmpv.ui.player.VideoClipper
        assertEquals(5000L, p.parseClockToMs("5"))
        assertEquals(12500L, p.parseClockToMs("12.5"))
        assertEquals(65000L, p.parseClockToMs("01:05"))
        assertEquals(3723000L, p.parseClockToMs("1:02:03"))
        assertEquals(null, p.parseClockToMs("abc"))
        assertEquals(null, p.parseClockToMs("-1"))
        assertEquals(null, p.parseClockToMs("1:2:3:4"))
    }

    /** 媒体库：Jellyfin 鉴权/Views/Items 解析、流 URL 构造、Plex XML 解析、地址规范化。 */
    @Test
    fun parsesLibraryResponses() {
        assertEquals("http://192.168.1.10:8096", normalizeLibraryBaseUrl("192.168.1.10:8096/"))
        assertEquals("https://nas.local", normalizeLibraryBaseUrl(" https://nas.local/ "))
        assertEquals(null, normalizeLibraryBaseUrl("  "))
        assertEquals(null, normalizeLibraryBaseUrl("http:///path"))

        val auth = parseJellyfinAuth(
            """{"AccessToken":"tok-abc","User":{"Id":"user-1","Name":"demo"},"SessionInfo":{"Id":"s1"}}"""
        )
        assertEquals("tok-abc", auth.accessToken)
        assertEquals("user-1", auth.user?.id)
        assertEquals("demo", auth.user?.name)

        val views = parseJellyfinViews(
            """{"Items":[{"Id":"view-movies","Name":"Movies","CollectionType":"movies"},{"Id":"view-shows","Name":"Shows","CollectionType":"tvshows"}]}"""
        )
        assertEquals(2, views.size)
        assertEquals("view-movies", views[0].id)
        assertEquals("movies", views[0].type)

        val items = parseJellyfinItems(
            """{"Items":[{"Id":"item-flower","Name":"flower.mp4","Type":"Movie","RunTimeTicks":50000000,"MediaSources":[{"Id":"ms-flower","Path":"flower.mp4"}]}]}""",
            base = "http://127.0.0.1:8096",
            token = "tok-abc"
        )
        assertEquals(1, items.size)
        assertEquals(5000L, items[0].durationMs)
        assertEquals(
            "http://127.0.0.1:8096/Videos/item-flower/stream?static=true&api_key=tok-abc&MediaSourceId=ms-flower",
            items[0].streamUrl
        )

        val sections = parsePlexSections(
            """<MediaContainer size="2"><Directory key="1" title="Movies" type="movie"/><Directory key="2" title="Shows" type="show"/></MediaContainer>"""
        )
        assertEquals(2, sections.size)
        assertEquals("1", sections[0].id)
        assertEquals("Movies", sections[0].name)

        val plexItems = parsePlexItems(
            """<MediaContainer><Video ratingKey="11" key="/library/metadata/11" type="movie" title="flower.mp4" duration="5000"><Media><Part key="/library/parts/1/1717000000/file.mp4"/></Media></Video></MediaContainer>""",
            base = "http://127.0.0.1:32400",
            token = "plex-tok"
        )
        assertEquals(1, plexItems.size)
        assertEquals(5000L, plexItems[0].durationMs)
        assertEquals(
            "http://127.0.0.1:32400/library/parts/1/1717000000/file.mp4?X-Plex-Token=plex-tok",
            plexItems[0].streamUrl
        )
    }

    /** 媒体库：Plex 一键登录 PIN 响应解析（未授权 authToken 为空、授权后有值）与授权链接。 */
    @Test
    fun parsesPlexPinResponses() {
        val before = parsePlexPin("""{"id":12345,"code":"ABCD1234","expiresIn":1800}""")
        assertEquals(12345L, before.id)
        assertEquals("ABCD1234", before.code)
        assertEquals(1800, before.expiresIn)
        assertEquals(null, before.authToken)

        val after = parsePlexPin("""{"id":12345,"code":"ABCD1234","authToken":"tok-xyz"}""")
        assertEquals("tok-xyz", after.authToken)
        assertEquals("https://plex.tv/link?pin=ABCD1234", plexPinLink("ABCD1234"))
    }
    /** 本地 .lrc 歌词解析与时间轴定位。 */
    @Test
    fun parsesLrcLyrics() {
        val lrc = "[00:01.50]第一行\n[00:03]第二行\n[00:05.250]第三行\n[ti:标题]"
        val lines = com.example.alistmpv.music.LocalLyrics.parse(lrc)
        assertEquals(3, lines.size)
        assertEquals(1500L, lines[0].timeMs)
        assertEquals("第一行", lines[0].text)
        assertEquals(3000L, lines[1].timeMs)
        assertEquals(5250L, lines[2].timeMs)
        assertEquals(-1, com.example.alistmpv.music.LocalLyrics.activeIndex(lines, 1000L))
        assertEquals(0, com.example.alistmpv.music.LocalLyrics.activeIndex(lines, 1500L))
        assertEquals(1, com.example.alistmpv.music.LocalLyrics.activeIndex(lines, 4000L))
        assertEquals(2, com.example.alistmpv.music.LocalLyrics.activeIndex(lines, 99999L))
    }
    /** SRT/VTT 字幕解析与时间轴序列化。 */
    @Test
    fun parsesAndFormatsSubtitleSrt() {
        val srt = "1\n00:00:01,250 --> 00:00:03,500\nHello\n\n2\n00:00:04,000 --> 00:00:05,000\nWorld\n"
        val cues = com.example.alistmpv.repository.ai.SubtitleText.parseSrt(srt)
        assertEquals(2, cues.size)
        assertEquals(1250L, cues[0].startMs)
        assertEquals(3500L, cues[0].endMs)
        assertEquals("Hello", cues[0].text)
        assertEquals("00:00:01,250 --> 00:00:03,500", com.example.alistmpv.repository.ai.SubtitleText.toSrt(cues).lines()[1])
        assertEquals(1500L, com.example.alistmpv.repository.ai.SubtitleText.parseTime("00:00:01.500"))
        assertEquals("zh", com.example.alistmpv.repository.ai.TranslationEngine.languageCode("中文"))
        assertEquals("en", com.example.alistmpv.repository.ai.TranslationEngine.languageCode("English"))
    }
}
