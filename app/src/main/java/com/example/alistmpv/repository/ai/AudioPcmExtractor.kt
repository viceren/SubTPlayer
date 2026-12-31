package com.example.alistmpv.repository.ai

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 从任意本地音视频 URI 解码出 16kHz 单声道 PCM，流式写入临时 .pcm 文件（每样本 16-bit 小端）。
 * 长音频分段转写时按分片随机读取，避免把整段音频读入内存。
 */
object AudioPcmExtractor {
    const val TARGET_SAMPLE_RATE = 16000

    data class PcmFileInfo(val file: File, val sampleRate: Int, val totalSamples: Long, val durationMs: Long)

    /** 流式单声道下混 + 线性插值重采样。纯 Kotlin，可在 JVM 单测中验证。 */
    class StreamingMonoResampler(
        private val srcRate: Int,
        private val srcChannels: Int,
        private val dstRate: Int = TARGET_SAMPLE_RATE
    ) {
        private var prev: Float = 0f
        private var hasPrev = false
        private var pos: Double = 0.0

        fun process(input: ShortArray, sampleCount: Int, sink: (Float) -> Unit) {
            val frames = sampleCount / srcChannels
            if (frames <= 0) return
            val mono = FloatArray(frames)
            for (i in 0 until frames) {
                var sum = 0f
                for (c in 0 until srcChannels) sum += input[i * srcChannels + c] / 32768f
                mono[i] = sum / srcChannels
            }
            val combinedSize = if (hasPrev) frames + 1 else frames
            fun sampleAt(i: Int): Float =
                if (hasPrev && i == 0) prev else mono[if (hasPrev) i - 1 else i]

            val step = srcRate.toDouble() / dstRate.toDouble()
            while (pos + 1.0 < combinedSize) {
                val i = pos.toInt()
                val frac = (pos - i).toFloat()
                val a = sampleAt(i)
                val b = sampleAt(i + 1)
                sink(a + (b - a) * frac)
                pos += step
            }
            prev = sampleAt(combinedSize - 1)
            hasPrev = true
            pos -= (combinedSize - 1)
            if (pos < 0.0) pos = 0.0
        }

        fun flush(sink: (Float) -> Unit) {
            if (hasPrev) sink(prev)
        }
    }

    fun extractToPcmFile(context: Context, uri: Uri, outFile: File): PcmFileInfo? {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        try {
            extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)
            var trackIndex = -1
            var mime: String? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val m = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (m.startsWith("audio/")) {
                    trackIndex = i
                    mime = m
                    break
                }
            }
            if (trackIndex < 0 || mime.isNullOrBlank()) return null
            val format = extractor.getTrackFormat(trackIndex)
            extractor.selectTrack(trackIndex)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var sampleRate = format.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var channels = format.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
            var pcmEncoding = format.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, android.media.AudioFormat.ENCODING_PCM_16BIT)
            var resampler = StreamingMonoResampler(sampleRate, channels)

            outFile.parentFile?.mkdirs()
            val out = BufferedOutputStream(FileOutputStream(outFile), 256 * 1024)
            var totalSamples = 0L
            fun writeSample(v: Float) {
                val s = (v.coerceIn(-1f, 1f) * 32767f).toInt()
                out.write(s and 0xFF)
                out.write((s shr 8) and 0xFF)
                totalSamples++
            }

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        val size = if (buf != null) extractor.readSampleData(buf, 0) else -1
                        if (size < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = codec.outputFormat
                        sampleRate = outFormat.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channels = outFormat.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channels)
                        pcmEncoding = outFormat.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, pcmEncoding)
                        resampler = StreamingMonoResampler(sampleRate, channels)
                    }
                    outIdx >= 0 -> {
                        val buf = codec.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val shorts = when (pcmEncoding) {
                                android.media.AudioFormat.ENCODING_PCM_FLOAT -> {
                                    val fb = buf.order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                                    val arr = ShortArray(fb.remaining())
                                    var i = 0
                                    while (fb.hasRemaining()) {
                                        arr[i++] = (fb.get().coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    }
                                    arr
                                }
                                android.media.AudioFormat.ENCODING_PCM_8BIT -> {
                                    val arr = ShortArray(buf.remaining())
                                    var i = 0
                                    while (buf.hasRemaining()) {
                                        arr[i++] = (((buf.get().toInt() and 0xFF) - 128) shl 8).toShort()
                                    }
                                    arr
                                }
                                else -> {
                                    val sb = buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                    val arr = ShortArray(sb.remaining())
                                    sb.get(arr)
                                    arr
                                }
                            }
                            resampler.process(shorts, shorts.size) { writeSample(it) }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (inputDone) {
                            // 等待解码器吐出剩余帧
                        }
                    }
                }
            }
            resampler.flush { writeSample(it) }
            out.flush()
            out.close()
            val durationMs = totalSamples * 1000L / TARGET_SAMPLE_RATE
            return PcmFileInfo(outFile, TARGET_SAMPLE_RATE, totalSamples, durationMs)
        } catch (t: Throwable) {
            Log.e("AudioPcmExtractor", "decode failed: ${t.message}", t)
            runCatching { outFile.delete() }
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor?.release() }
        }
    }

    fun readChunk(file: File, startSample: Long, endSample: Long): FloatArray {
        val count = (endSample - startSample).coerceAtLeast(0L)
        if (count <= 0L) return FloatArray(0)
        val bytes = ByteArray((count * 2L).toInt())
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(startSample * 2L)
            raf.readFully(bytes)
        }
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val out = FloatArray(count.toInt())
        for (i in out.indices) out[i] = bb.short / 32768f
        return out
    }

    fun readChunkMs(file: File, startMs: Long, endMs: Long): FloatArray {
        val startSample = startMs * TARGET_SAMPLE_RATE / 1000L
        val endSample = endMs * TARGET_SAMPLE_RATE / 1000L
        return readChunk(file, startSample, endSample)
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) runCatching { getInteger(key) }.getOrDefault(default) else default
}
