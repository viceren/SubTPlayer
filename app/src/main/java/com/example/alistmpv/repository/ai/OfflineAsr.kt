package com.example.alistmpv.repository.ai

import android.content.Context
import android.util.Log
import com.example.alistmpv.prefs.AppText
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineDolphinModelConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineMoonshineModelConfig
import com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizerResult
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/** 离线 ASR 模型文件（名称 + 参考大小，用于下载进度与完整性提示）。 */
data class AsrModelFile(val name: String, val approxBytes: Long)

/**
 * 端侧离线 ASR 模型目录，对齐原版 NeoPlayer 的 6 个模型（SenseVoice / Dolphin / Paraformer /
 * NeMo FastConformer / Moonshine / NeMo Parakeet）。模型不入库，由用户按需下载。
 */
data class OfflineAsrModel(
    val id: String,
    val displayName: String,
    val displayNameEn: String,
    /** sense_voice / paraformer / dolphin / transducer / moonshine / nemo_transducer */
    val engineType: String,
    val approxSizeMb: Int,
    val coverage: String,
    val coverageEn: String,
    val description: String,
    val descriptionEn: String,
    val mainFile: String,
    val files: List<AsrModelFile>,
    val hfRepo: String,
    val msRepo: String? = null
) {
    val approxTotalBytes: Long get() = files.sumOf { it.approxBytes }
    fun localizedName(): String = AppText.t(displayName, displayNameEn)
    fun localizedCoverage(): String = AppText.t(coverage, coverageEn)
    fun localizedDescription(): String = AppText.t(description, descriptionEn)
}

object OfflineAsrCatalog {
    private fun f(name: String, bytes: Long) = AsrModelFile(name, bytes)

    val MODELS: List<OfflineAsrModel> = listOf(
        OfflineAsrModel(
            id = "sense-voice",
            displayName = "SenseVoice-Small",
            displayNameEn = "SenseVoice-Small",
            engineType = "sense_voice",
            approxSizeMb = 229,
            coverage = "中 / 英 / 日 / 韩 / 粤",
            coverageEn = "Chinese / English / Japanese / Korean / Cantonese",
            description = "全能主力模型，自带智能标点与文本归一化，适合大部分影视剧（推荐）",
            descriptionEn = "All-round primary model with punctuation and text normalization; suits most movies and series (recommended)",
            mainFile = "model.int8.onnx",
            files = listOf(f("model.int8.onnx", 230_686_720L), f("tokens.txt", 204_800L)),
            hfRepo = "csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17",
            msRepo = "pengzhendong/sherpa-onnx-sense-voice-zh-en-ja-ko-yue"
        ),
        OfflineAsrModel(
            id = "dolphin-base",
            displayName = "Dolphin-Base (清华)",
            displayNameEn = "Dolphin-Base (Tsinghua)",
            engineType = "dolphin",
            approxSizeMb = 99,
            coverage = "亚洲 40 语 + 22 种中文方言",
            coverageEn = "40 Asian languages + 22 Chinese dialects",
            description = "仅 99MB 超轻量，亚洲多语言与国内地方方言利器，自带全自动语种识别（注：不支持英语）",
            descriptionEn = "Only 99MB; great for Asian languages and Chinese dialects with automatic language detection (note: no English)",
            mainFile = "model.int8.onnx",
            files = listOf(f("model.int8.onnx", 94_371_840L), f("tokens.txt", 409_600L)),
            hfRepo = "csukuangfj/sherpa-onnx-dolphin-base-ctc-multi-lang-int8-2025-04-02",
            msRepo = "csukuangfj/sherpa-onnx-dolphin-base-ctc-multi-lang-int8-2025-04-02"
        ),
        OfflineAsrModel(
            id = "paraformer-zh",
            displayName = "Paraformer-Large (中英专精)",
            displayNameEn = "Paraformer-Large (ZH-EN)",
            engineType = "paraformer",
            approxSizeMb = 216,
            coverage = "中文普通话 / 英语",
            coverageEn = "Mandarin Chinese / English",
            description = "阿里达摩院工业级中英模型，针对国产剧、纪录片、快语速综艺与中英混杂对白字准率极高",
            descriptionEn = "Alibaba industrial ZH-EN model; very accurate on Chinese dramas, documentaries and fast mixed-language dialogue",
            mainFile = "model.int8.onnx",
            files = listOf(f("model.int8.onnx", 209_715_200L), f("tokens.txt", 51_200L)),
            hfRepo = "csukuangfj/sherpa-onnx-paraformer-zh-2024-03-09",
            msRepo = "pengzhendong/sherpa-onnx-paraformer-zh"
        ),
        OfflineAsrModel(
            id = "nemo-fast-conformer-eu",
            displayName = "NeMo FastConformer (欧美)",
            displayNameEn = "NeMo FastConformer (EU)",
            engineType = "nemo_transducer",
            approxSizeMb = 485,
            coverage = "英 / 法 / 德 / 西 / 意 / 俄 / 乌 / 波 等 10 语",
            coverageEn = "10 languages incl. English / French / German / Spanish / Italian / Russian / Ukrainian / Polish",
            description = "NVIDIA 出品欧美多语种轻量主力，极速推理且在电影背景音乐段零幻觉，适合欧美剧集",
            descriptionEn = "NVIDIA lightweight multilingual model; fast and hallucination-free on music-heavy scenes",
            mainFile = "encoder.onnx",
            files = listOf(
                f("tokens.txt", 24_057L),
                f("joiner.onnx", 9_522_338L),
                f("decoder.onnx", 19_685_246L),
                f("encoder.onnx", 456_051_081L)
            ),
            hfRepo = "csukuangfj/sherpa-onnx-nemo-fast-conformer-transducer-be-de-en-es-fr-hr-it-pl-ru-uk-20k"
        ),
        OfflineAsrModel(
            id = "moonshine-tiny-en",
            displayName = "Moonshine-Tiny (极速英语)",
            displayNameEn = "Moonshine-Tiny (fast English)",
            engineType = "moonshine",
            approxSizeMb = 124,
            coverage = "纯英语 (English)",
            coverageEn = "English only",
            description = "专为移动端边缘芯片打造的极速英语模型，低功耗零发热，适合生肉美剧、YouTube 与公开课",
            descriptionEn = "Ultra-fast English model for mobile chips; low power, great for US series, YouTube and lectures",
            mainFile = "encode.int8.onnx",
            files = listOf(
                f("tokens.txt", 50_000L),
                f("preprocess.onnx", 5_000_000L),
                f("encode.int8.onnx", 15_000_000L),
                f("cached_decode.int8.onnx", 40_000_000L),
                f("uncached_decode.int8.onnx", 45_000_000L)
            ),
            hfRepo = "csukuangfj/sherpa-onnx-moonshine-tiny-en-int8"
        ),
        OfflineAsrModel(
            id = "nemo-parakeet-tdt-v3",
            displayName = "Parakeet-TDT v3 (欧洲25语旗舰)",
            displayNameEn = "Parakeet-TDT v3 (EU 25-language flagship)",
            engineType = "nemo_transducer",
            approxSizeMb = 640,
            coverage = "全欧洲 25 语（含葡/荷/瑞/希/捷/罗等）",
            coverageEn = "25 European languages (incl. PT/NL/SV/EL/CS/RO)",
            description = "NVIDIA 旗舰高精度模型，自带标点与大小写，精度超越 Whisper large-v3（体积较大，建议 Wi-Fi 下载）",
            descriptionEn = "NVIDIA flagship high-accuracy model with punctuation and casing, surpassing Whisper large-v3 (large; use Wi-Fi)",
            mainFile = "encoder.int8.onnx",
            files = listOf(
                f("tokens.txt", 50_000L),
                f("joiner.int8.onnx", 5_000_000L),
                f("decoder.int8.onnx", 10_000_000L),
                f("encoder.int8.onnx", 550_000_000L)
            ),
            hfRepo = "csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8"
        )
    )

    fun byId(id: String): OfflineAsrModel? = MODELS.firstOrNull { it.id == id }

    /** 下载地址顺序：国内时区优先 ModelScope / hf-mirror，海外优先 HuggingFace。 */
    fun downloadUrls(model: OfflineAsrModel, file: String): List<String> {
        val hf = "https://huggingface.co/${model.hfRepo}/resolve/main/$file"
        val mirror = "https://hf-mirror.com/${model.hfRepo}/resolve/main/$file"
        val ms = model.msRepo?.let { "https://www.modelscope.cn/models/$it/resolve/master/$file" }
        val preferCn = Locale.getDefault().country.equals("CN", ignoreCase = true) ||
            TimeZone.getDefault().id in setOf("Asia/Shanghai", "Asia/Chongqing", "Asia/Harbin", "Asia/Urumqi")
        return if (preferCn) listOfNotNull(ms, mirror, hf) else listOfNotNull(hf, ms, mirror)
    }
}

/** 模型下载/存储管理：文件落盘到 filesDir/sherpa_models/<id>/，先写 .part 再原子改名。 */
class OfflineAsrModelStore(context: Context) {
    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "sherpa_models")
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun dirFor(model: OfflineAsrModel): File = File(rootDir, model.id)

    fun fileFor(model: OfflineAsrModel, name: String): File = File(dirFor(model), name)

    fun isDownloaded(model: OfflineAsrModel): Boolean =
        model.files.all { f -> fileFor(model, f.name).let { it.isFile && it.length() > 0L } }

    fun downloadedModels(): List<OfflineAsrModel> = OfflineAsrCatalog.MODELS.filter { isDownloaded(it) }

    fun delete(model: OfflineAsrModel): Boolean = runCatching { dirFor(model).deleteRecursively() }.getOrDefault(false)

    suspend fun download(
        model: OfflineAsrModel,
        onProgress: (downloadedBytes: Long, totalBytes: Long, currentFile: String) -> Unit = { _, _, _ -> }
    ): Boolean = withContext(Dispatchers.IO) {
        val dir = dirFor(model).apply { mkdirs() }
        val totalBytes = model.approxTotalBytes
        var completed = model.files.filter { f -> fileFor(model, f.name).let { it.isFile && it.length() > 0L } }
            .sumOf { it.approxBytes }
        onProgress(completed, totalBytes, "")
        for (file in model.files) {
            coroutineContext.ensureActive()
            val target = File(dir, file.name)
            if (target.isFile && target.length() > 0L) continue
            val part = File(dir, "${file.name}.part")
            var lastError: Throwable? = null
            var ok = false
            for (url in OfflineAsrCatalog.downloadUrls(model, file.name)) {
                try {
                    if (part.exists()) part.delete()
                    val request = Request.Builder().url(url).get().build()
                    http.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        val body = resp.body ?: error("empty body")
                        part.outputStream().buffered(256 * 1024).use { out ->
                            body.byteStream().use { input ->
                                val buf = ByteArray(256 * 1024)
                                var written = 0L
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    written += n
                                    val shown = (completed + written).coerceAtMost(totalBytes)
                                    onProgress(shown, totalBytes, file.name)
                                }
                                if (written <= 0L) error("empty file")
                            }
                        }
                    }
                    if (target.exists()) target.delete()
                    if (!part.renameTo(target)) error("无法写入 ${target.name}")
                    completed += file.approxBytes
                    onProgress(completed.coerceAtMost(totalBytes), totalBytes, file.name)
                    ok = true
                    break
                } catch (t: Throwable) {
                    if (t is kotlinx.coroutines.CancellationException) throw t
                    lastError = t
                    runCatching { if (part.exists()) part.delete() }
                    Log.w("OfflineAsr", "download failed ${model.id}/${file.name}: ${t.message}")
                }
            }
            if (!ok) {
                Log.e("OfflineAsr", "all mirrors failed for ${model.id}/${file.name}", lastError)
                return@withContext false
            }
        }
        isDownloaded(model)
    }
}

/** 长音频分段计划（毫秒）。相邻分片保留 overlapMs 重叠，用于合并时去重。 */
data class AudioChunk(val index: Int, val startMs: Long, val endMs: Long)

object ChunkPlanner {
    fun plan(totalMs: Long, chunkMs: Long = 25_000L, overlapMs: Long = 500L): List<AudioChunk> {
        require(chunkMs > overlapMs) { "chunkMs must be > overlapMs" }
        if (totalMs <= 0L) return emptyList()
        val step = chunkMs - overlapMs
        val out = ArrayList<AudioChunk>()
        var start = 0L
        var index = 0
        while (start < totalMs) {
            val end = minOf(start + chunkMs, totalMs)
            out.add(AudioChunk(index++, start, end))
            if (end >= totalMs) break
            start += step
        }
        return out
    }

    fun slice(samples: FloatArray, sampleRate: Int, chunk: AudioChunk): FloatArray {
        val start = (chunk.startMs * sampleRate / 1000L).coerceIn(0L, samples.size.toLong()).toInt()
        val end = (chunk.endMs * sampleRate / 1000L).coerceIn(start.toLong(), samples.size.toLong()).toInt()
        return samples.copyOfRange(start, end)
    }
}

object ChunkMerger {
    private fun normalize(s: String): String = s.replace(Regex("\\s+"), " ").trim().lowercase(Locale.ROOT)

    /**
     * 合并各分片识别结果：加上分片起始偏移、按时间排序，并去除重叠区内的重复文本。
     * 输入 Segment 的时间是相对各自分片起点的毫秒数。
     */
    fun merge(chunks: List<Pair<AudioChunk, List<AiSubtitleGenerator.Segment>>>): List<AiSubtitleGenerator.Segment> {
        val raw = ArrayList<AiSubtitleGenerator.Segment>()
        for ((chunk, segments) in chunks) {
            for (seg in segments) {
                val text = seg.text.trim()
                if (text.isEmpty()) continue
                raw.add(
                    AiSubtitleGenerator.Segment(
                        startMs = chunk.startMs + seg.startMs.coerceAtLeast(0L),
                        endMs = chunk.startMs + seg.endMs.coerceAtLeast(seg.startMs),
                        text = text
                    )
                )
            }
        }
        raw.sortBy { it.startMs }
        val out = ArrayList<AiSubtitleGenerator.Segment>()
        for (seg in raw) {
            val prev = out.lastOrNull()
            if (prev != null) {
                val a = normalize(prev.text)
                val b = normalize(seg.text)
                if (a == b || (seg.startMs < prev.endMs && (a.contains(b) || b.contains(a)))) continue
                if (seg.startMs < prev.endMs) {
                    out[out.lastIndex] = prev.copy(endMs = seg.startMs.coerceAtLeast(prev.startMs + 1))
                }
            }
            val start = out.lastOrNull()?.endMs?.let { seg.startMs.coerceAtLeast(it) } ?: seg.startMs
            val end = seg.endMs.coerceAtLeast(start + 200L)
            out.add(seg.copy(startMs = start, endMs = end))
        }
        return out
    }
}

/** 把 sherpa-onnx 的 token 时间戳拆成字幕条目（纯函数，便于单测）。 */
object AsrSegmentSplitter {
    private val sentenceEnd = Regex("[。！？!?；;]+$")

    fun normalizeText(s: String): String = s.replace(Regex("\\s+"), " ").trim()

    fun splitResult(
        text: String,
        tokens: Array<String>,
        timestamps: FloatArray,
        fallbackEndMs: Long
    ): List<AiSubtitleGenerator.Segment> {
        val clean = normalizeText(text)
        if (clean.isEmpty()) return emptyList()
        if (tokens.isEmpty() || timestamps.size < tokens.size) {
            return listOf(AiSubtitleGenerator.Segment(0L, fallbackEndMs.coerceAtLeast(1000L), clean))
        }
        val out = ArrayList<AiSubtitleGenerator.Segment>()
        val sb = StringBuilder()
        var segStart = (timestamps[0] * 1000f).toLong().coerceAtLeast(0L)
        var segEnd = segStart
        for (i in tokens.indices) {
            val tok = tokens[i]
            val ts = (timestamps[i] * 1000f).toLong().coerceAtLeast(0L)
            if (sb.isNotEmpty() && ts - segEnd > 1500L) {
                val t = normalizeText(sb.toString())
                if (t.isNotEmpty()) out.add(AiSubtitleGenerator.Segment(segStart, segEnd.coerceAtLeast(segStart + 300L), t))
                sb.setLength(0)
                segStart = ts
            }
            if (sb.isEmpty()) segStart = ts
            sb.append(tok)
            segEnd = ts
            if (sentenceEnd.containsMatchIn(tok.trim())) {
                val t = normalizeText(sb.toString())
                if (t.isNotEmpty()) out.add(AiSubtitleGenerator.Segment(segStart, segEnd.coerceAtLeast(segStart + 300L), t))
                sb.setLength(0)
                segStart = segEnd
            }
        }
        val tail = normalizeText(sb.toString())
        if (tail.isNotEmpty()) out.add(AiSubtitleGenerator.Segment(segStart, segEnd.coerceAtLeast(segStart + 300L), tail))
        return if (out.isEmpty()) listOf(AiSubtitleGenerator.Segment(0L, fallbackEndMs.coerceAtLeast(1000L), clean)) else out
    }
}

/** sherpa-onnx 离线识别引擎封装。 */
object OfflineAsrEngine {
    fun buildConfig(model: OfflineAsrModel, dir: File): OfflineRecognizerConfig {
        val tokens = File(dir, "tokens.txt").absolutePath
        val threads = if (Runtime.getRuntime().availableProcessors() >= 6) 2 else 1
        fun path(name: String) = File(dir, name).absolutePath
        val modelConfig: OfflineModelConfig = when (model.engineType) {
            "sense_voice" -> OfflineModelConfig(
                senseVoice = OfflineSenseVoiceModelConfig(
                    model = path(model.mainFile),
                    language = "auto",
                    useInverseTextNormalization = true
                ),
                numThreads = threads,
                debug = false,
                provider = "cpu",
                modelType = "sense_voice",
                tokens = tokens
            )
            "paraformer" -> OfflineModelConfig(
                paraformer = OfflineParaformerModelConfig(model = path(model.mainFile)),
                numThreads = threads,
                debug = false,
                provider = "cpu",
                modelType = "paraformer",
                tokens = tokens
            )
            "dolphin" -> OfflineModelConfig(
                dolphin = OfflineDolphinModelConfig(model = path(model.mainFile)),
                numThreads = threads,
                debug = false,
                provider = "cpu",
                modelType = "dolphin",
                tokens = tokens
            )
            "transducer", "nemo_transducer" -> OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = path(model.mainFile),
                    decoder = path(
                        if (model.mainFile.endsWith(".int8.onnx")) "decoder.int8.onnx" else "decoder.onnx"
                    ),
                    joiner = path(
                        if (model.mainFile.endsWith(".int8.onnx")) "joiner.int8.onnx" else "joiner.onnx"
                    )
                ),
                numThreads = threads,
                debug = false,
                provider = "cpu",
                modelType = model.engineType,
                tokens = tokens
            )
            "moonshine" -> OfflineModelConfig(
                moonshine = OfflineMoonshineModelConfig(
                    preprocessor = path("preprocess.onnx"),
                    encoder = path("encode.int8.onnx"),
                    uncachedDecoder = path("uncached_decode.int8.onnx"),
                    cachedDecoder = path("cached_decode.int8.onnx")
                ),
                numThreads = threads,
                debug = false,
                provider = "cpu",
                modelType = "moonshine",
                tokens = tokens
            )
            else -> error("unsupported model type: ${model.engineType}")
        }
        return OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80, dither = 0.0f),
            modelConfig = modelConfig,
            decodingMethod = "greedy_search"
        )
    }

    fun createRecognizer(model: OfflineAsrModel, dir: File): OfflineRecognizer =
        OfflineRecognizer(null, buildConfig(model, dir))

    fun recognizeChunk(
        recognizer: OfflineRecognizer,
        samples: FloatArray,
        chunkEndMs: Long
    ): List<AiSubtitleGenerator.Segment> {
        if (samples.isEmpty()) return emptyList()
        val stream = recognizer.createStream()
        try {
            stream.acceptWaveform(samples, 16000)
            recognizer.decode(stream)
            val result: OfflineRecognizerResult = recognizer.getResult(stream)
            return AsrSegmentSplitter.splitResult(
                text = result.text,
                tokens = result.tokens,
                timestamps = result.timestamps,
                fallbackEndMs = chunkEndMs
            )
        } finally {
            runCatching { stream.release() }
        }
    }
}
