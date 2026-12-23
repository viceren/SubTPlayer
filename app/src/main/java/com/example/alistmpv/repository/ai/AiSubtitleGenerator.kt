package com.example.alistmpv.repository.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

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
        val language: String = "zh"
    )

    sealed interface Result {
        data class Success(val file: File, val text: String) : Result
        data class Error(val message: String) : Result
    }

    private fun formatTimestamp(ms: Long): String {
        val h = ms / 3_600_000
        val m = (ms % 3_600_000) / 60_000
        val s = (ms % 60_000) / 1000
        val milli = ms % 1000
        return "%02d:%02d:%02d,%03d".format(h, m, s, milli)
    }

    /** 把 URI 指向的音频以 multipart/form-data 提交到 OpenAI 兼容转写接口。 */
    suspend fun transcribe(
        context: Context,
        audioUri: Uri,
        outputDir: File,
        baseName: String,
        config: Config
    ): Result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.Error("未配置 AI 转写 API Key")
        }
        runCatching {
            val bytes = context.contentResolver.openInputStream(audioUri)?.use { it.readBytes() }
                ?: error("无法读取音频")
            val boundary = "----AlistMpvBoundary${System.currentTimeMillis()}"
            val body = ByteArrayOutputStream().apply {
                fun part(name: String, value: String) {
                    write("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                }
                part("model", config.model)
                part("language", config.language)
                part("response_format", "verbose_json")
                write(("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"audio.mp4\"\r\n" +
                    "Content-Type: application/octet-stream\r\n\r\n").toByteArray())
                write(bytes)
                write("\r\n--$boundary--\r\n".toByteArray())
            }.toByteArray()

            val conn = URL(config.endpoint).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 20_000
            conn.readTimeout = 120_000
            conn.setRequestProperty("Authorization", "Bearer ${config.apiKey}")
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code: ${resp.take(200)}")

            val json = JSONObject(resp)
            val text = json.optString("text", "")
            // verbose_json 带 segments 时生成带时间轴的 SRT
            val srt = StringBuilder()
            val segments = json.optJSONArray("segments")
            if (segments != null && segments.length() > 0) {
                for (i in 0 until segments.length()) {
                    val seg = segments.getJSONObject(i)
                    val start = (seg.optDouble("start", 0.0) * 1000).toLong()
                    val end = (seg.optDouble("end", 0.0) * 1000).toLong()
                    srt.append(i + 1).append('\n')
                        .append(formatTimestamp(start)).append(" --> ").append(formatTimestamp(end)).append('\n')
                        .append(seg.optString("text", "").trim()).append("\n\n")
                }
            } else {
                srt.append(1).append('\n')
                    .append("00:00:00,000 --> 00:00:10,000\n")
                    .append(text.trim()).append('\n')
            }
            outputDir.mkdirs()
            val file = File(outputDir, "$baseName.ai.srt").apply { writeText(srt.toString()) }
            Result.Success(file, text)
        }.getOrElse { t ->
            Log.e("AiSubtitle", "转写失败", t)
            Result.Error(t.message ?: "转写失败")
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
        if (apiKey.isBlank()) return@withContext Result.Error("未配置翻译 API Key")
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
        }.getOrElse { Result.Error(it.message ?: "翻译失败") }
    }
}
