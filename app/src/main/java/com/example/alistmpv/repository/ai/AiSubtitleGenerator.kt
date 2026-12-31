package com.example.alistmpv.repository.ai

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.alistmpv.prefs.AppText
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AI 字幕生成（M6）：抽音轨 → 转写 → 生成 .srt。
 * 对应原版 live.alist.mpv.repository.ai.LibavAudioExtractor + sherpa-onnx / 云端 Whisper。
 *
 * 由于原版 `libavaudioext.so` 的 JNI 与特定 Kotlin 类绑定，本复刻用 Media3/mpv 或
 * 调用方提供的本地 PCM 数据作为输入，再把音频片段提交给 OpenAI 兼容的 transcription 端点
 * （API key 由设置页提供，不内置）。这样无需重新构建 libavaudioext.so 也可工作。
 */
object AiSubtitleGenerator {

    data class Config(
        val endpoint: String = "https://api.openai.com/v1/audio/transcriptions",
        val apiKey: String = "",
        val model: String = "whisper-1",
        /** 空字符串或 auto 表示自动识别，不向接口传 language。 */
        val language: String = ""
    )

    data class Segment(val startMs: Long, val endMs: Long, val text: String)

    sealed interface Result {
        data class Success(val file: File, val text: String) : Result
        data class Error(val message: String) : Result
    }

    internal fun endpointFor(base: String, suffix: String): String {
        val b = base.trim().trimEnd('/')
        return if (b.endsWith(suffix)) b else "$b$suffix"
    }

    /** 纯函数：把转写分段组装为 SRT；无分段时用全文生成单条字幕。 */
    internal fun buildSrt(segments: List<Segment>, fallbackText: String): String {
        val cues = segments.mapIndexedNotNull { i, seg ->
            val text = seg.text.trim()
            if (text.isBlank()) return@mapIndexedNotNull null
            val start = seg.startMs.coerceAtLeast(0)
            val end = seg.endMs.coerceAtLeast(start).let { if (it <= start) start + 1000 else it }
            SubtitleCue(i + 1, start, end, text)
        }
        if (cues.isNotEmpty()) return SubtitleText.toSrt(cues)
        val text = fallbackText.trim()
        if (text.isBlank()) return ""
        return SubtitleText.toSrt(listOf(SubtitleCue(1, 0, 10_000, text)))
    }

    /** 解析 verbose_json 响应，返回 (SRT, 全文)。 */
    internal fun parseVerboseJson(resp: String): Pair<String, String> {
        val json = JSONObject(resp)
        val text = json.optString("text", "").trim()
        val segments = ArrayList<Segment>()
        json.optJSONArray("segments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                segments.add(
                    Segment(
                        startMs = (o.optDouble("start", 0.0) * 1000).toLong(),
                        endMs = (o.optDouble("end", 0.0) * 1000).toLong(),
                        text = o.optString("text", "").trim()
                    )
                )
            }
        }
        return buildSrt(segments, text) to text
    }

    private data class UploadFile(val name: String, val mime: String, val size: Long?)

    private fun queryUploadFile(context: Context, uri: Uri): UploadFile {
        var name = "audio.mp4"
        var size: Long? = null
        runCatching {
            context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
            )?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (ni >= 0) c.getString(ni)?.takeIf { it.isNotBlank() }?.let { name = it }
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
                }
            }
        }
        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        return UploadFile(name, mime, size)
    }

    private fun escapeQuoted(value: String): String =
        value.replace("\"", "_").replace("\r", "").replace("\n", " ")

    /** 流式 multipart/form-data 提交音视频到 OpenAI 兼容转写接口，避免整文件读入内存。 */
    suspend fun transcribe(
        context: Context,
        audioUri: Uri,
        outputDir: File,
        baseName: String,
        config: Config,
        onProgress: suspend (uploaded: Long, total: Long) -> Unit = { _, _ -> }
    ): Result = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.Error(AppText.t("未配置 AI 转写 API Key", "AI transcription API key is not configured"))
        }
        runCatching {
            val upload = queryUploadFile(context, audioUri)
            val boundary = "----AlistMpvBoundary${System.currentTimeMillis()}"
            val conn = URL(config.endpoint).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 20_000
            conn.readTimeout = 180_000
            val prefix = buildString {
                fun part(name: String, value: String) {
                    append("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n")
                }
                part("model", config.model)
                val language = config.language.trim()
                if (language.isNotBlank() && !language.equals("auto", true)) part("language", language)
                part("response_format", "verbose_json")
                append("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"${escapeQuoted(upload.name)}\"\r\n")
                append("Content-Type: ${upload.mime}\r\n\r\n")
            }.toByteArray()
            val suffix = "\r\n--$boundary--\r\n".toByteArray()
            val totalLength = upload.size?.let { prefix.size.toLong() + it + suffix.size }
            if (totalLength != null) conn.setFixedLengthStreamingMode(totalLength)
            else conn.setChunkedStreamingMode(64 * 1024)
            conn.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            conn.outputStream.use { out ->
                out.write(prefix)
                val input = context.contentResolver.openInputStream(audioUri) ?: error(AppText.t("无法读取音视频文件", "Unable to read audio/video file"))
                var uploaded = 0L
                input.use { stream ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        val n = stream.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        uploaded += n
                        onProgress(uploaded, upload.size ?: uploaded)
                    }
                }
                out.write(suffix)
                out.flush()
            }
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code: ${resp.take(200)}")
            val (srt, text) = parseVerboseJson(resp)
            if (srt.isBlank()) error(AppText.t("转写结果为空", "Transcription result is empty"))
            outputDir.mkdirs()
            val file = File(outputDir, "$baseName.ai.srt").apply { writeText(srt) }
            Result.Success(file, text)
        }.getOrElse { t ->
            Log.e("AiSubtitle", "转写失败", t)
            Result.Error(t.message ?: AppText.t("转写失败", "Transcription failed"))
        }
    }

    /** 文本翻译（OpenAI 兼容 chat/completions 端点）。 */
    suspend fun translate(
        text: String,
        targetLang: String = "中文",
        endpoint: String = "https://api.openai.com/v1/chat/completions",
        apiKey: String = "",
        model: String = "gpt-4o-mini"
    ): Result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.Error(AppText.t("未配置翻译 API Key", "Translation API key is not configured"))
        runCatching {
            val reqJson = JSONObject().apply {
                put("model", model)
                put("temperature", 0.2)
                put("messages", org.json.JSONArray().apply {
                    put(JSONObject().put("role", "system")
                        .put("content", "你是字幕翻译器，只输出译文，不解释。目标语言：$targetLang"))
                    put(JSONObject().put("role", "user").put("content", text))
                })
            }.toString()
            val conn = URL(endpoint).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.write(reqJson.toByteArray())
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code: ${resp.take(200)}")
            val out = JSONObject(resp).optJSONArray("choices")
                ?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "").orEmpty()
            Result.Success(File(""), out)
        }.getOrElse { Result.Error(it.message ?: AppText.t("翻译失败", "Translation failed")) }
    }

    /**
     * 端侧离线语音转字幕：解码为 16kHz 单声道 PCM → 按 25s 分段（0.5s 重叠）→ sherpa-onnx 逐段识别 →
     * 时间轴偏移与重叠去重 → 生成 .ai.srt。模型需先由 OfflineAsrModelStore 下载到私有目录。
     */
    suspend fun transcribeLocal(
        context: Context,
        audioUri: Uri,
        outputDir: File,
        baseName: String,
        modelId: String,
        chunkMs: Long = 25_000L,
        onProgress: suspend (stage: String, done: Long, total: Long) -> Unit = { _, _, _ -> }
    ): Result = withContext(Dispatchers.IO) {
        val model = OfflineAsrCatalog.byId(modelId)
            ?: return@withContext Result.Error(AppText.t("未知离线模型: $modelId", "Unknown offline model: $modelId"))
        val store = OfflineAsrModelStore(context)
        if (!store.isDownloaded(model)) {
            return@withContext Result.Error(AppText.t("离线模型未下载: ${model.displayName}", "Offline model not downloaded: ${model.displayNameEn}"))
        }
        val modelDir = store.dirFor(model)
        val pcmFile = File(context.cacheDir, "asr_${System.currentTimeMillis()}.pcm")
        var recognizer: com.k2fsa.sherpa.onnx.OfflineRecognizer? = null
        try {
            onProgress("extract", 0L, 1L)
            val info = AudioPcmExtractor.extractToPcmFile(context, audioUri, pcmFile)
                ?: return@withContext Result.Error(AppText.t("无法解码音视频文件", "Unable to decode audio/video file"))
            onProgress("extract", 1L, 1L)
            val chunks = ChunkPlanner.plan(info.durationMs, chunkMs)
            if (chunks.isEmpty()) return@withContext Result.Error(AppText.t("音频时长为 0", "Audio duration is 0"))

            val engine = OfflineAsrEngine.createRecognizer(model, modelDir)
            recognizer = engine
            val results = ArrayList<Pair<AudioChunk, List<Segment>>>()
            for ((i, chunk) in chunks.withIndex()) {
                onProgress("recognize", i.toLong(), chunks.size.toLong())
                val samples = AudioPcmExtractor.readChunkMs(pcmFile, chunk.startMs, chunk.endMs)
                val segments = OfflineAsrEngine.recognizeChunk(engine, samples, chunk.endMs - chunk.startMs)
                results.add(chunk to segments)
            }
            onProgress("recognize", chunks.size.toLong(), chunks.size.toLong())
            val merged = ChunkMerger.merge(results)
            val srt = buildSrt(merged, merged.joinToString(" ") { it.text })
            if (srt.isBlank()) return@withContext Result.Error(AppText.t("转写结果为空", "Transcription result is empty"))
            outputDir.mkdirs()
            val file = File(outputDir, "$baseName.ai.srt").apply { writeText(srt) }
            Result.Success(file, merged.joinToString("\n") { it.text })
        } catch (t: Throwable) {
            Log.e("AiSubtitle", "离线转写失败", t)
            Result.Error(t.message ?: AppText.t("离线转写失败", "Offline transcription failed"))
        } finally {
            runCatching { recognizer?.release() }
            runCatching { pcmFile.delete() }
        }
    }
}
