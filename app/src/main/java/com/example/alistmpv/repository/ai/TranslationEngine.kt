package com.example.alistmpv.repository.ai

import android.content.Context
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.example.alistmpv.prefs.AppText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume

/** 字幕时间轴条目（纯文本，不依赖 Android，便于单元测试）。 */
data class SubtitleCue(val index: Int, val startMs: Long, val endMs: Long, val text: String)

/** SRT / VTT 字幕解析与序列化（保留时间轴与序号）。 */
object SubtitleText {
    private val timeRegex = Regex("(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})")

    fun parseSrt(input: String): List<SubtitleCue> {
        val cues = ArrayList<SubtitleCue>()
        val blocks = input.replace("\r\n", "\n").split(Regex("\\n\\s*\\n"))
        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val timeLineIdx = lines.indexOfFirst { it.contains("-->") }
            if (timeLineIdx < 0) continue
            val parts = lines[timeLineIdx].split("-->")
            if (parts.size != 2) continue
            val start = parseTime(parts[0].trim()) ?: continue
            val end = parseTime(parts[1].trim().substringBefore(" ")) ?: continue
            val text = lines.drop(timeLineIdx + 1).joinToString("\n").trim()
            val idx = if (timeLineIdx > 0) lines[0].trim().toIntOrNull() ?: (cues.size + 1) else (cues.size + 1)
            cues.add(SubtitleCue(idx, start, end, text))
        }
        return cues
    }

    fun parseTime(s: String): Long? {
        val m = timeRegex.find(s) ?: return null
        val h = m.groupValues[1].toLong()
        val min = m.groupValues[2].toLong()
        val sec = m.groupValues[3].toLong()
        val frac = m.groupValues[4].padEnd(3, '0').take(3).toLong()
        return ((h * 60 + min) * 60 + sec) * 1000 + frac
    }

    fun formatTime(ms: Long): String {
        val h = ms / 3_600_000
        val min = (ms % 3_600_000) / 60_000
        val sec = (ms % 60_000) / 1000
        val milli = ms % 1000
        return "%02d:%02d:%02d,%03d".format(h, min, sec, milli)
    }

    fun toSrt(cues: List<SubtitleCue>): String = buildString {
        cues.forEachIndexed { i, c ->
            append(i + 1).append('\n')
                .append(formatTime(c.startMs)).append(" --> ").append(formatTime(c.endMs)).append('\n')
                .append(c.text.trim()).append("\n\n")
        }
    }
}

/** 翻译服务商预设（对齐原版多服务商设计，所有 key 由用户自填）。 */
enum class TranslateProvider(
    val labelZh: String,
    val labelEn: String,
    val endpoint: String,
    val defaultModel: String,
    val needsKey: Boolean = true
) {
    ML_KIT("ML Kit 离线（无需 Key）", "ML Kit offline (no key)", "", "", needsKey = false),
    OPENAI_COMPAT("OpenAI 兼容 / DeepSeek / 智谱 / SiliconFlow", "OpenAI-compatible / DeepSeek / Zhipu / SiliconFlow", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
    DEEPSEEK("DeepSeek", "DeepSeek", "https://api.deepseek.com/chat/completions", "deepseek-chat"),
    ZHIPU("智谱 GLM", "Zhipu GLM", "https://open.bigmodel.cn/api/paas/v4/chat/completions", "glm-4-flash"),
    DEEPL("DeepL", "DeepL", "https://api-free.deepl.com/v2/translate", ""),
    GOOGLE("Google Translate（v2）", "Google Translate (v2)", "https://translation.googleapis.com/language/translate/v2", ""),
    BING("Microsoft Bing", "Microsoft Bing", "https://api.cognitive.microsofttranslator.com/translate?api-version=3.0", "");

    val label: String get() = AppText.t(labelZh, labelEn)
}

/** 翻译结果：文本或错误。 */
sealed interface TranslationOutcome {
    data class Ok(val text: String) : TranslationOutcome
    data class Err(val message: String) : TranslationOutcome
}

object TranslationEngine {

    /** 目标语言 → ML Kit BCP-47 标签 + TranslateLanguage 代码。 */
    val offlineLanguages = mapOf(
        "中文" to TranslateLanguage.CHINESE,
        "英语" to TranslateLanguage.ENGLISH,
        "日语" to TranslateLanguage.JAPANESE,
        "韩语" to TranslateLanguage.KOREAN,
        "法语" to TranslateLanguage.FRENCH,
        "德语" to TranslateLanguage.GERMAN,
        "西班牙语" to TranslateLanguage.SPANISH,
        "俄语" to TranslateLanguage.RUSSIAN,
        "意大利语" to TranslateLanguage.ITALIAN,
        "葡萄牙语" to TranslateLanguage.PORTUGUESE
    )

    /** 目标语言 → LLM/DeepL/Bing 使用的语言代码。 */
    fun languageCode(target: String): String = when {
        target.contains("中") || target.contains("Chinese", true) -> "zh"
        target.contains("英") || target.contains("English", true) -> "en"
        target.contains("日") || target.contains("Japanese", true) -> "ja"
        target.contains("韩") || target.contains("Korean", true) -> "ko"
        target.contains("法") || target.contains("French", true) -> "fr"
        target.contains("德") || target.contains("German", true) -> "de"
        target.contains("西") || target.contains("Spanish", true) -> "es"
        target.contains("俄") || target.contains("Russian", true) -> "ru"
        else -> target.lowercase().take(2)
    }

    /** ML Kit 离线翻译（下载语言包后无需网络/API Key）。 */
    suspend fun translateOffline(
        context: Context,
        text: String,
        target: String,
        source: String = "auto"
    ): TranslationOutcome {
        return try {
            val (translator, err) = openOfflineTranslator(text, target, source)
        if (translator == null) return TranslationOutcome.Err(err ?: AppText.t("离线语言包下载失败，请检查网络后重试", "Offline language pack download failed; check network and retry"))
            try {
                val translated = translateWith(translator, text)
        if (translated.isNullOrBlank()) TranslationOutcome.Err(AppText.t("离线翻译失败", "Offline translation failed"))
                else TranslationOutcome.Ok(translated)
            } finally {
                closeQuietly(translator)
            }
        } catch (t: Throwable) {
        TranslationOutcome.Err(t.message ?: AppText.t("离线翻译失败", "Offline translation failed"))
        }
    }

    /**
     * 离线翻译源语言选择（纯函数便于单测）：
     * 显式指定优先；auto 时采用 ML Kit 语言识别结果（需为已支持语言且不同于目标语言）；
     * 无法判定或不支持时回退中英互译（ML Kit translate 17.x 没有 AUTO 常量，Builder 要求源语言非空）。
     */
    internal fun resolveOfflineSource(requested: String, targetCode: String, detectedCode: String?): String {
        val requestedCode = offlineLanguages[requested]?.takeIf { it != targetCode }
        if (requestedCode != null) return requestedCode
        if (!detectedCode.isNullOrBlank() && detectedCode != targetCode && detectedCode in offlineLanguages.values) {
            return detectedCode
        }
        return if (targetCode == TranslateLanguage.ENGLISH) TranslateLanguage.CHINESE else TranslateLanguage.ENGLISH
    }

    private val languageIdentifier: LanguageIdentifier by lazy { LanguageIdentification.getClient() }

    /** ML Kit 语言识别（本地模型，返回 TranslateLanguage 语言码；无法判定返回 null）。 */
    suspend fun identifyLanguage(text: String): String? = suspendCancellableCoroutine { cont ->
        runCatching {
            languageIdentifier.identifyLanguage(text.take(200))
                .addOnSuccessListener { tag ->
                    val code = if (tag == "und") null else (TranslateLanguage.fromLanguageTag(tag) ?: tag)
                    cont.resume(code)
                }
                .addOnFailureListener { cont.resume(null) }
        }.onFailure { cont.resume(null) }
    }

    private suspend fun openOfflineTranslator(
        text: String,
        target: String,
        source: String
    ): Pair<Translator?, String?> {
        val targetCode = offlineLanguages[target] ?: TranslateLanguage.CHINESE
        val detected = if (source.isBlank() || source == "auto") identifyLanguage(text) else null
        val sourceCode = resolveOfflineSource(source, targetCode, detected)
        return createTranslator(sourceCode, targetCode)
    }

    private suspend fun createTranslator(sourceCode: String, targetCode: String): Pair<Translator?, String?> {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceCode)
            .setTargetLanguage(targetCode)
            .build()
        val translator: Translator = Translation.getClient(options)
        val failure = suspendCancellableCoroutine<String?> { cont ->
            translator.downloadModelIfNeeded()
                .addOnSuccessListener { cont.resume(null) }
                .addOnFailureListener { e ->
        cont.resume(AppText.t("离线语言包下载失败：${e.message ?: "请检查网络后重试"}", "Offline language pack download failed: ${e.message ?: "check network and retry"}"))
                }
        }
        if (failure != null) {
            closeQuietly(translator)
            return null to failure
        }
        return translator to null
    }

    private suspend fun translateWith(translator: Translator, text: String): String? =
        suspendCancellableCoroutine { cont ->
            translator.translate(text)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }

    private fun closeQuietly(translator: Translator) {
        try {
            translator.close()
        } catch (_: Throwable) {
            // ML Kit 在某些设备上重复 close 会抛 RuntimeException，忽略
        }
    }

    /** 云端翻译（OpenAI 兼容 / DeepL / Google / Bing）。 */
    suspend fun translateCloud(
        provider: TranslateProvider,
        text: String,
        target: String,
        apiKey: String,
        endpointOverride: String = "",
        modelOverride: String = ""
    ): TranslationOutcome = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext TranslationOutcome.Err(AppText.t("未配置 ${provider.label} 的 API Key", "API key for ${provider.label} is not configured"))
        val endpoint = endpointOverride.ifBlank { provider.endpoint }
        val model = modelOverride.ifBlank { provider.defaultModel }
        runCatching {
            when (provider) {
            TranslateProvider.ML_KIT -> TranslationOutcome.Err(AppText.t("ML Kit 应走离线翻译", "ML Kit should use offline translation"))
                TranslateProvider.DEEPL -> {
                    val form = "text=${URLEncoder.encode(text, "UTF-8")}&target_lang=${languageCode(target).uppercase()}"
                    val (code, resp) = httpPost(endpoint, form, mapOf(
                        "Authorization" to "DeepL-Auth-Key $apiKey",
                        "Content-Type" to "application/x-www-form-urlencoded"
                    ))
                    if (code !in 200..299) error("HTTP $code: ${resp.take(160)}")
                    val out = JSONObject(resp).optJSONArray("translations")?.optJSONObject(0)?.optString("text", "").orEmpty()
            if (out.isBlank()) error(AppText.t("DeepL 返回空译文", "DeepL returned an empty translation"))
                    else TranslationOutcome.Ok(out)
                }
                TranslateProvider.GOOGLE -> {
                    val url = if (endpoint.contains("key=")) endpoint else "$endpoint?key=${URLEncoder.encode(apiKey, "UTF-8")}"
                    val json = JSONObject().apply {
                        put("q", text)
                        put("target", languageCode(target))
                    }.toString()
                    val (code, resp) = httpPost(url, json, mapOf("Content-Type" to "application/json"))
                    if (code !in 200..299) error("HTTP $code: ${resp.take(160)}")
                    val out = JSONObject(resp).optJSONObject("data")?.optJSONArray("translations")
                        ?.optJSONObject(0)?.optString("translatedText", "").orEmpty()
            if (out.isBlank()) error(AppText.t("Google 返回空译文", "Google returned an empty translation"))
                    else TranslationOutcome.Ok(out)
                }
                TranslateProvider.BING -> {
                    val json = org.json.JSONArray().apply { put(JSONObject().put("Text", text)) }.toString()
                    val (code, resp) = httpPost(endpoint, json, mapOf(
                        "Ocp-Apim-Subscription-Key" to apiKey,
                        "Content-Type" to "application/json"
                    ))
                    if (code !in 200..299) error("HTTP $code: ${resp.take(160)}")
                    val out = JSONObject(resp).optJSONArray("translations")
                        ?.optJSONObject(0)?.optString("text", "").orEmpty()
            if (out.isBlank()) error(AppText.t("Bing 返回空译文", "Bing returned an empty translation"))
                    else TranslationOutcome.Ok(out)
                }
                else -> {
                    val langName = offlineLanguages.keys.firstOrNull { languageCode(it) == languageCode(target) } ?: target
                    val reqJson = JSONObject().apply {
                        put("model", model.ifBlank { "gpt-4o-mini" })
                        put("temperature", 0.2)
                        put("messages", org.json.JSONArray().apply {
                            put(JSONObject().put("role", "system")
                                .put("content", "你是字幕翻译器，只输出译文，不添加解释、引号或时间戳。目标语言：$langName"))
                            put(JSONObject().put("role", "user").put("content", text))
                        })
                    }.toString()
                    val (code, resp) = httpPost(endpoint, reqJson, mapOf(
                        "Authorization" to "Bearer $apiKey",
                        "Content-Type" to "application/json"
                    ))
                    if (code !in 200..299) error("HTTP $code: ${resp.take(160)}")
                    val out = JSONObject(resp).optJSONArray("choices")
                        ?.optJSONObject(0)?.optJSONObject("message")?.optString("content", "").orEmpty()
            if (out.isBlank()) error(AppText.t("模型返回空译文", "Model returned an empty translation"))
                    else TranslationOutcome.Ok(out.trim())
                }
            }
        }.getOrElse { TranslationOutcome.Err(it.message ?: AppText.t("翻译失败", "Translation failed")) }
    }

    private fun httpPost(url: String, body: String, headers: Map<String, String>): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 20_000
        conn.readTimeout = 60_000
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        return code to resp
    }

    /** 翻译整份 SRT 字幕，保留时间轴；离线模式逐条翻译。 */
    suspend fun translateSubtitle(
        context: Context,
        input: String,
        target: String,
        provider: TranslateProvider,
        apiKey: String,
        endpointOverride: String = "",
        modelOverride: String = "",
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): TranslationOutcome {
        val cues = SubtitleText.parseSrt(input)
        if (cues.isEmpty()) return TranslationOutcome.Err(AppText.t("未解析到有效字幕条目（支持 .srt / .vtt）", "No valid subtitle cues parsed (.srt / .vtt supported)"))
        if (provider == TranslateProvider.ML_KIT) {
            // 逐条识别源语言，并按源语言缓存翻译器，避免每条字幕重复加载模型且支持混合语言字幕
            val targetCode = offlineLanguages[target] ?: TranslateLanguage.CHINESE
            val translators = HashMap<String, Translator>()
            try {
                val out = ArrayList<SubtitleCue>(cues.size)
                for ((i, cue) in cues.withIndex()) {
                    val sourceCode = resolveOfflineSource("auto", targetCode, identifyLanguage(cue.text))
                    val translator = translators[sourceCode] ?: run {
                        val (t, err) = createTranslator(sourceCode, targetCode)
            if (t == null) return TranslationOutcome.Err(err ?: AppText.t("离线语言包下载失败，请检查网络后重试", "Offline language pack download failed; check network and retry"))
                        translators[sourceCode] = t
                        t
                    }
                    val translated = translateWith(translator, cue.text)
            if (translated.isNullOrBlank()) return TranslationOutcome.Err(AppText.t("离线翻译失败", "Offline translation failed"))
                    out.add(cue.copy(text = translated))
                    onProgress(i + 1, cues.size)
                }
                return TranslationOutcome.Ok(SubtitleText.toSrt(out))
            } finally {
                translators.values.forEach { closeQuietly(it) }
            }
        }
        val out = ArrayList<SubtitleCue>(cues.size)
        for ((i, cue) in cues.withIndex()) {
            val r = translateCloud(provider, cue.text, target, apiKey, endpointOverride, modelOverride)
            if (r is TranslationOutcome.Err) return r
            out.add(cue.copy(text = (r as TranslationOutcome.Ok).text))
            onProgress(i + 1, cues.size)
        }
        return TranslationOutcome.Ok(SubtitleText.toSrt(out))
    }

    /** 写出翻译后的字幕文件（同名 .目标语言.srt）。 */
    fun writeTranslatedSubtitle(sourceFile: File, target: String, srt: String): File {
        val base = sourceFile.nameWithoutExtension
        val out = File(sourceFile.parentFile, "$base.$target.srt")
        out.writeText(srt, Charsets.UTF_8)
        return out
    }
}
