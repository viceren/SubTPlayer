package com.example.alistmpv.ui.player

/** 播放器标题下方画质标签的纯逻辑（便于单测）。 */
object PlayerQualityTags {
    fun resolution(w: Int?, h: Int?): String? {
        if (w == null || h == null || w <= 0 || h <= 0) return null
        return when {
            h >= 2160 -> "4K"
            h >= 1440 -> "1440p"
            h >= 1080 -> "1080p"
            h >= 720 -> "720p"
            else -> "${h}p"
        }
    }

    /**
     * HDR 标签：不同 mpv 版本对 transfer 的字段名不同（新版本 `video-params/transfer`，
     * 旧版本 `video-params/gamma`），调用方读取后一并传入。
     */
    fun hdr(transfer: String?, gamma: String?, primaries: String?, trc: String?): String? {
        val parts = listOf(transfer, gamma, primaries, trc).map { it.orEmpty().trim() }
        val hdr = parts.joinToString(" ")
        return when {
            hdr.contains("smpte2084", true) || hdr.contains("st2084", true) || hdr.contains("pq", true) -> "HDR10"
            hdr.contains("dolby", true) || hdr.contains("hlg", true) ||
                hdr.contains("arib-std-b67", true) || hdr.contains("std-b67", true) -> "HDR"
            parts.any { it.isNotBlank() } -> "SDR"
            else -> null
        }
    }

    fun videoCodec(name: String?): String? {
        val c = name.orEmpty()
        return when {
            c.contains("hevc", true) || c.contains("h265", true) || c.contains("h.265", true) -> "H.265"
            c.contains("av1", true) -> "AV1"
            c.contains("h264", true) || c.contains("h.264", true) || c.contains("avc", true) -> "H.264"
            else -> null
        }
    }

    fun audioCodec(name: String?): String? {
        val c = name.orEmpty()
        return when {
            c.contains("aac", true) -> "AAC"
            c.contains("ac3", true) || c.contains("eac3", true) -> "Dolby"
            c.contains("flac", true) -> "FLAC"
            else -> null
        }
    }

    fun bitDepth(pixelFormat: String?): String? {
        val fmt = pixelFormat.orEmpty()
        if (fmt.isBlank()) return null
        val tenBit = listOf("p010", "yuv420p10", "yuv422p10", "yuv444p10", "p016", "yuv420p12")
        return if (tenBit.any { fmt.contains(it, true) }) "10-bit" else "8-bit"
    }
}
