package com.example.alistmpv.player

/**
 * 由逆向得到的 mpv 选项表（对应原版 MPVView.initOptions 的选项集合）。
 * 与原版的差异: tls-verify 默认 yes（原版硬编码 no）。
 */
data class MpvConfig(
    val vo: String = "gpu",
    val gpuApi: String = "opengl",
    val gpuContext: String = "android",
    val profile: String = "fast",
    val hwdec: String = "mediacodec",
    val forceYuv420p: Boolean = false,
    val tlsVerify: Boolean = true,
    val userAgent: String = MpvOptions.DEFAULT_USER_AGENT,
    val cacheEnabled: Boolean = false,
    val cacheSizeKb: Int = 300,
    val cacheSecs: String = "auto",
    val hrSeek: Boolean = true,
    val speed: Float = 1.0f,
    val verboseLogging: Boolean = false,
    val screenshotDirectory: String = "",
    val subtitleFontsDir: String = "",
    val subtitleFont: String = "",
    val subtitleFontSize: Int = 45,
    val subtitleDelayMs: Long = 0L,
    val subtitleSpeed: Float = 1.0f,
    val subtitleForceStyle: Boolean = false,
    val subtitleBorderSize: Int = 3,
    val subtitleShadowOffset: Int = 0,
    val subtitleColor: Long = 0xFFFFFFFF,
    val subtitleBorderColor: Long = 0xFF000000,
    val subtitleBackColor: Long = 0x00000000,
    val subtitleScaleByWindow: Boolean = true,
    val subtitleFusion: Boolean = false,
    val subtitleScale: Float = 1.0f,
    val subtitlePos: Int = 100,
    val audioDelayMs: Long = 0L,
    val audioPitchCorrection: Boolean = true,
    val volumeMax: Int = 100,
    val audioNormalizeDownmix: Boolean = false,
    val dynaudnorm: Boolean = false,
    val audioSpdif: String = "",
    val autosync: Boolean = false,
    val extra: Map<String, String> = emptyMap()
)

object MpvOptions {
    const val DEFAULT_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    /** 无偏好时的最小可用选项集。 */
    fun baseOptions(): Map<String, String> = linkedMapOf(
        "ytdl" to "no",
        "keep-open" to "yes",
        "input-default-bindings" to "yes",
        "hwdec-codecs" to "all",
        "vd-lavc-dr" to "auto",
        "vd-lavc-queue" to "no",
        "vd-lavc-film-grain" to "auto",
        "http-allow-redirect" to "yes",
        "hls-bitrate" to "no",
        "video-sync" to "audio",
        "interpolation" to "no",
        "framedrop" to "vo",
        "hr-seek-framedrop" to "yes",
        "cache-pause" to "yes",
        "cache-pause-wait" to "0",
        "cache-pause-initial" to "no",
        "demuxer-thread" to "yes",
        "demuxer-seekable-cache" to "yes",
        "demuxer-readahead-secs" to "1",
        "demuxer-lavf-analyzeduration" to "1",
        "demuxer-lavf-probesize" to "1MiB",
        "sub-auto" to "no",
        "sub-file-paths" to "",
        "subs-fallback" to "no",
        "sub-codepage" to "auto",
        "embeddedfonts" to "yes",
        "sub-font-provider" to "auto",
        "sub-fix-timing" to "yes",
        "alang" to "",
        "audio-display" to "embedded-first",
        "audio-set-media-role" to "yes",
        "slang" to ""
    )

    /** 按配置生成完整 mpv 选项表（对应原版 initOptions 的完整逻辑）。 */
    fun build(config: MpvConfig): LinkedHashMap<String, String> {
        val o = LinkedHashMap<String, String>()
        // ---- 解码器 / 输出 ----
        o["ytdl"] = "no"
        o["profile"] = config.profile
        val useMediacodecEmbed = config.vo == "mediacodec_embed"
        if (config.vo.isNotBlank()) o["vo"] = config.vo
        if (useMediacodecEmbed) {
            o["hwdec"] = "mediacodec"
        } else {
            if (config.gpuApi.isNotBlank()) o["gpu-api"] = config.gpuApi
            if (config.gpuContext.isNotBlank()) o["gpu-context"] = config.gpuContext
            o["hwdec"] = config.hwdec
        }
        o["hwdec-codecs"] = "all"
        o["vd-lavc-dr"] = "auto"
        o["vd-lavc-queue"] = "no"
        if (config.forceYuv420p) o["vf"] = "format=yuv420p"
        o["msg-level"] = if (config.verboseLogging) "all=v" else "all=warn"
        o["keep-open"] = "yes"
        o["input-default-bindings"] = "yes"
        o["keepaspect"] = "yes"

        // ---- 网络 ----
        o["tls-verify"] = if (config.tlsVerify) "yes" else "no"
        o["user-agent"] = config.userAgent
        o["http-header-fields"] = "Accept: */*"
        o["http-allow-redirect"] = "yes"
        o["hls-bitrate"] = "no"

        // ---- 缓存 / demuxer ----
        o["cache"] = "auto"
        if (config.cacheEnabled) {
            val bytesKb = (config.cacheSizeKb.takeIf { it > 0 } ?: 300)
            o["demuxer-max-bytes"] = "${bytesKb}KiB"
            o["demuxer-max-back-bytes"] = "${bytesKb}KiB"
            if (!config.cacheSecs.equals("auto", true) && config.cacheSecs.isNotBlank()) {
                o["cache-secs"] = config.cacheSecs
            }
        } else {
            o["demuxer-max-bytes"] = "64MiB"
        }
        o["cache-pause"] = "yes"
        o["cache-pause-wait"] = "0"
        o["cache-pause-initial"] = "no"
        o["demuxer-thread"] = "yes"
        o["demuxer-seekable-cache"] = "yes"
        o["demuxer-readahead-secs"] = "1"
        o["demuxer-lavf-analyzeduration"] = "1"
        o["demuxer-lavf-probesize"] = "1MiB"

        // ---- 播放 ----
        o["speed"] = config.speed.toString()
        o["hr-seek"] = if (config.hrSeek) "yes" else "no"
        o["hr-seek-framedrop"] = "yes"
        o["video-sync"] = "audio"
        o["interpolation"] = "no"
        o["framedrop"] = "vo"
        if (config.screenshotDirectory.isNotBlank()) {
            o["screenshot-directory"] = config.screenshotDirectory
        }

        // ---- 字幕 ----
        o["slang"] = ""
        o["sub-auto"] = "no"
        o["sub-file-paths"] = ""
        o["subs-fallback"] = "no"
        if (config.subtitleFontsDir.isNotBlank()) o["sub-fonts-dir"] = config.subtitleFontsDir
        o["sub-codepage"] = "auto"
        o["embeddedfonts"] = "yes"
        o["sub-font-provider"] = "auto"
        o["sub-fix-timing"] = "yes"
        val subDelaySec = config.subtitleDelayMs / 1000.0
        o["sub-delay"] = subDelaySec.toString()
        o["sub-speed"] = config.subtitleSpeed.toString()
        o["secondary-sub-delay"] = subDelaySec.toString()
        o["secondary-sub-speed"] = config.subtitleSpeed.toString()
        if (config.subtitleFont.isNotBlank()) o["sub-font"] = config.subtitleFont
        if (config.subtitleForceStyle) {
            o["sub-ass-override"] = "force"
            o["sub-ass-justify"] = "yes"
            o["secondary-sub-ass-override"] = "force"
        } else {
            o["sub-ass-override"] = "no"
            o["secondary-sub-ass-override"] = "no"
        }
        val fontSize = config.subtitleFontSize
        fun argb(v: Long): String = "#%08X".format(v)
        for (prefix in listOf("sub-", "secondary-sub-")) {
            o["${prefix}font-size"] = fontSize.toString()
            o["${prefix}bold"] = "no"
            o["${prefix}italic"] = "no"
            o["${prefix}justify"] = "center"
            o["${prefix}color"] = argb(config.subtitleColor)
            o["${prefix}back-color"] = argb(config.subtitleBackColor)
            o["${prefix}border-color"] = argb(config.subtitleBorderColor)
            o["${prefix}shadow-color"] = "#80000000"
            o["${prefix}border-size"] = config.subtitleBorderSize.toString()
            o["${prefix}border-style"] = if (config.subtitleBackColor ushr 24 > 0x7F) "box" else "outline"
            o["${prefix}shadow-offset"] = config.subtitleShadowOffset.toString()
            o["${prefix}scale"] = config.subtitleScale.toString()
            o["${prefix}pos"] = config.subtitlePos.toString()
            o["${prefix}scale-by-window"] = if (config.subtitleScaleByWindow) "yes" else "no"
            o["${prefix}use-margins"] = if (config.subtitleFusion) "no" else "yes"
        }

        // ---- 音频 ----
        o["alang"] = ""
        o["audio-display"] = "embedded-first"
        o["audio-delay"] = (config.audioDelayMs / 1000.0).toString()
        o["autosync"] = if (config.autosync) "30" else "0"
        o["audio-pitch-correction"] = config.audioPitchCorrection.toString()
        o["volume-max"] = (config.volumeMax + 100).toString()
        o["audio-normalize-downmix"] = if (config.audioNormalizeDownmix) "yes" else "no"
        o["audio-set-media-role"] = "yes"
        if (config.dynaudnorm) o["af"] = "dynaudnorm"
        if (config.audioSpdif.isNotBlank()) o["audio-spdif"] = config.audioSpdif

        config.extra.forEach { (k, v) -> o[k] = v }
        return o
    }
}
