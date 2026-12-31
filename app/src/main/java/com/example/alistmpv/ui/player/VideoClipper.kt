package com.example.alistmpv.ui.player

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

/**
 * 视频剪辑（M1 增强）：不重新编码，使用 MediaExtractor + MediaMuxer 按时间段导出片段。
 * 仅支持本地文件；起点对齐到前一个关键帧，输出到 App 外部文件目录 Movies/clips/。
 */
object VideoClipper {

    data class Result(val ok: Boolean, val path: String? = null, val message: String)

    /** 解析 "ss" / "mm:ss" / "hh:mm:ss" 为毫秒；非法返回 null。 */
    fun parseClockToMs(text: String): Long? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val parts = t.split(':')
        if (parts.size > 3) return null
        var total = 0.0
        for (p in parts) {
            val v = p.trim().toDoubleOrNull() ?: return null
            if (v < 0) return null
            total = total * 60.0 + v
        }
        return (total * 1000.0).toLong()
    }

    suspend fun clip(
        context: Context,
        source: String,
        startMs: Long,
        endMs: Long,
        audioOnly: Boolean = false,
        muteAudio: Boolean = false,
        frameAccurate: Boolean = false,
        outputName: String? = null
    ): Result =
        withContext(Dispatchers.IO) {
            if (startMs < 0) return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("开始时间不能为负", "Start time cannot be negative"))
            if (endMs <= startMs) return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("结束时间需大于开始时间", "End time must be greater than start time"))

            val uri = Uri.parse(source)
            if (uri.scheme != null && uri.scheme != "file" && uri.scheme != "content") {
                return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("仅支持本地文件剪辑（当前为 ${uri.scheme} 流）", "Only local files can be clipped (current stream: ${uri.scheme})"))
            }
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            try {
                if (uri.scheme == "content") {
                    extractor.setDataSource(context, uri, null)
                } else {
                    val path = if (uri.scheme == "file") uri.path else source
                    val file = File(path ?: "")
            if (!file.exists()) return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("源文件不存在", "Source file not found"))
                    extractor.setDataSource(file.absolutePath)
                }

                val trackCount = extractor.trackCount
                val mimeByTrack = HashMap<Int, String>()
                val formatByTrack = HashMap<Int, MediaFormat>()
                for (i in 0 until trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    val isVideo = mime.startsWith("video/")
                    val isAudio = mime.startsWith("audio/")
                    if (audioOnly && !isAudio) continue
                    if (muteAudio && isAudio) continue
                    if (isVideo || isAudio) {
                        mimeByTrack[i] = mime
                        formatByTrack[i] = fmt
                    }
                }
            if (mimeByTrack.isEmpty()) return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("未找到音视频轨道", "No audio/video tracks found"))

                val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "clips")
                outDir.mkdirs()
                val base = source.substringAfterLast('/').substringBeforeLast('.').ifBlank { "video" }
                    .replace(Regex("[^A-Za-z0-9_\\-\\u4e00-\\u9fa5]"), "_")
                val ext = if (audioOnly) "m4a" else "mp4"
                val custom = outputName?.trim()?.takeIf { it.isNotBlank() }
                    ?.replace(Regex("[\\\\/:*?\"<>|]"), "_")?.take(80)
                val outFile = if (custom != null) {
                    // 自定义文件名（补充扩展名）
                    val withExt = if (custom.contains('.')) custom else "$custom.$ext"
                    File(outDir, withExt)
                } else {
                    File(outDir, "${base}_${startMs / 1000}-${endMs / 1000}.$ext")
                }
                if (outFile.exists()) outFile.delete()

                muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val outTrackMap = HashMap<Int, Int>()
                var videoFmt: MediaFormat? = null
                for ((i, fmt) in formatByTrack) {
                    outTrackMap[i] = muxer.addTrack(fmt)
                    if (mimeByTrack[i]?.startsWith("video/") == true) videoFmt = fmt
                }
                // 保留旋转信息
                videoFmt?.let { fmt ->
                    val rot = if (fmt.containsKey(MediaFormat.KEY_ROTATION)) fmt.getInteger(MediaFormat.KEY_ROTATION) else 0
                    if (rot != 0) runCatching { muxer.setOrientationHint(rot) }
                }

                val startUs = startMs * 1000L
                val endUs = endMs * 1000L
                for (i in mimeByTrack.keys) extractor.selectTrack(i)
                // 帧级精准：从起点后第一个关键帧开始（不含起点前画面）；否则从起点前关键帧开始并保留前导帧
                extractor.seekTo(
                    startUs,
                    if (frameAccurate) MediaExtractor.SEEK_TO_NEXT_SYNC else MediaExtractor.SEEK_TO_PREVIOUS_SYNC
                )

                muxer.start()
                val bufferSize = 4 * 1024 * 1024
                val buffer = ByteBuffer.allocate(bufferSize)
                val info = MediaCodec.BufferInfo()
                var originUs = -1L
                var written = 0

                while (true) {
                    val track = extractor.sampleTrackIndex
                    if (track < 0) break
                    val sampleTime = extractor.sampleTime
                    if (sampleTime < 0) break
                    if (originUs < 0) originUs = minOf(sampleTime, startUs)
                    if (sampleTime >= endUs) break
                    val outTrack = outTrackMap[track]
                    if (outTrack == null) {
                        extractor.advance()
                        continue
                    }
                    buffer.clear()
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = (sampleTime - originUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    runCatching { muxer.writeSampleData(outTrack, buffer, info) }
                        .onSuccess { written++ }
                    extractor.advance()
                }

                if (written == 0) {
                    runCatching { muxer.stop() }
                return@withContext Result(false, message = com.example.alistmpv.prefs.AppText.t("时间段内没有可导出的样本", "No exportable samples in this time range"))
                }
                muxer.stop()
                val kb = (outFile.length() / 1024).coerceAtLeast(1)
            Result(true, outFile.absolutePath, com.example.alistmpv.prefs.AppText.t("已导出片段: ${outFile.absolutePath} ($kb KB)", "Clip exported: ${outFile.absolutePath} ($kb KB)"))
            } catch (t: Throwable) {
            Result(false, message = com.example.alistmpv.prefs.AppText.t("剪辑失败: ${t.message ?: t.javaClass.simpleName}", "Clip failed: ${t.message ?: t.javaClass.simpleName}"))
            } finally {
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
        }
}
