package com.example.alistmpv

import com.example.alistmpv.ui.player.PlayerQualityTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerQualityTagsTest {
    @Test
    fun hdrDetectedFromBothLegacyGammaAndNewTransferNames() {
        // 当前内置 libmpv 暴露 video-params/gamma=pq（旧字段名）
        assertEquals("HDR10", PlayerQualityTags.hdr(null, "pq", "bt.2020", null))
        // 新版本 mpv 使用 transfer
        assertEquals("HDR10", PlayerQualityTags.hdr("smpte2084", null, "bt.2020", null))
        assertEquals("HDR", PlayerQualityTags.hdr("arib-std-b67", null, "bt.2020", null))
        assertEquals("SDR", PlayerQualityTags.hdr(null, "bt.1886", "bt.709", null))
        assertNull(PlayerQualityTags.hdr(null, null, null, null))
    }

    @Test
    fun resolutionAndBitDepthAndCodecs() {
        assertEquals("4K", PlayerQualityTags.resolution(3840, 2160))
        assertEquals("1080p", PlayerQualityTags.resolution(1920, 1080))
        assertEquals("360p", PlayerQualityTags.resolution(640, 360))
        assertNull(PlayerQualityTags.resolution(0, 0))

        assertEquals("10-bit", PlayerQualityTags.bitDepth("p010"))
        assertEquals("10-bit", PlayerQualityTags.bitDepth("yuv420p10le"))
        assertEquals("8-bit", PlayerQualityTags.bitDepth("nv12"))
        assertEquals("8-bit", PlayerQualityTags.bitDepth("mediacodec"))
        assertNull(PlayerQualityTags.bitDepth(""))

        assertEquals("H.265", PlayerQualityTags.videoCodec("hevc"))
        assertEquals("H.265", PlayerQualityTags.videoCodec("H.265 / HEVC"))
        assertEquals("AV1", PlayerQualityTags.videoCodec("av1"))
        assertEquals("H.264", PlayerQualityTags.videoCodec("h264"))
        // mpv video-codec 对该片源返回带点的长名称
        assertEquals("H.264", PlayerQualityTags.videoCodec("H.264 / AVC / MPEG-4 AVC / MPEG-4 part 10"))
        assertEquals("AAC", PlayerQualityTags.audioCodec("aac"))
        assertEquals("Dolby", PlayerQualityTags.audioCodec("eac3"))
        assertEquals("FLAC", PlayerQualityTags.audioCodec("flac"))
    }
}
