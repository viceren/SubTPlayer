package com.example.alistmpv.repository.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.alistmpv.prefs.AppText
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** 实时 ASR 识别窗口（毫秒）。 */
data class AsrWindow(val startMs: Long, val endMs: Long)

/**
 * 播放器内实时 ASR 窗口规划：按 stepMs 对齐当前播放位置，取一段 windowMs 的音频窗口做离线识别，
 * 相邻窗口重叠 windowMs - stepMs 以保持字幕连贯（对齐原版实时字幕的滑动窗口识别方式）。
 */
object RealtimeAsrWindowPlanner {
    fun windowFor(posMs: Long, windowMs: Long = 8_000L, stepMs: Long = 4_000L): AsrWindow {
        require(stepMs > 0L && windowMs >= stepMs)
        val pos = posMs.coerceAtLeast(0L)
        val start = (pos / stepMs) * stepMs
        return AsrWindow(start, start + windowMs)
    }
}

/**
 * 播放器内实时 ASR 会话：
 * 1. 预先把媒体音轨解码为 16kHz 单声道 PCM 临时文件；
 * 2. 播放位置推进时，对当前滑动窗口做 sherpa-onnx 离线识别；
 * 3. 输出当前窗口文本与累计分段（可直接导出 SRT）。
 */
class RealtimeAsrSession(
    private val context: Context,
    private val modelId: String,
    private val audioUri: Uri,
    private val windowMs: Long = 8_000L,
    private val stepMs: Long = 4_000L
) {
    data class Snapshot(
        val windowStartMs: Long,
        val windowEndMs: Long,
        val text: String,
        val segments: List<AiSubtitleGenerator.Segment> = emptyList()
    )

    private val store = OfflineAsrModelStore(context)
    private var pcmFile: File? = null
    private var info: AudioPcmExtractor.PcmFileInfo? = null
    private var recognizer: OfflineRecognizer? = null
    private var lastWindowStart = -1L
    private val allSegments = ArrayList<AiSubtitleGenerator.Segment>()

    /** 准备识别器与 PCM 临时文件；模型未下载或音轨无法解码时返回 false。 */
    suspend fun prepare(): Boolean = withContext(Dispatchers.IO) {
        val model = OfflineAsrCatalog.byId(modelId) ?: return@withContext false
        if (!store.isDownloaded(model)) return@withContext false
        val tmp = File(context.cacheDir, "realtime_asr_${System.currentTimeMillis()}.pcm")
        val pcmInfo = AudioPcmExtractor.extractToPcmFile(context, audioUri, tmp)
        if (pcmInfo == null) {
            runCatching { tmp.delete() }
            return@withContext false
        }
        val created = runCatching { OfflineAsrEngine.createRecognizer(model, store.dirFor(model)) }.getOrNull()
        if (created == null) {
            runCatching { tmp.delete() }
            return@withContext false
        }
        pcmFile = tmp
        info = pcmInfo
        recognizer = created
        true
    }

    /**
     * 根据当前播放位置识别新窗口；同一窗口不重复识别。未到新窗口或未准备好时返回 null。
     * 建议在后台线程调用。
     */
    fun recognizeAt(posMs: Long): Snapshot? {
        val pcm = pcmFile ?: return null
        val rec = recognizer ?: return null
        val pcmInfo = info ?: return null
        val win = RealtimeAsrWindowPlanner.windowFor(posMs, windowMs, stepMs)
        if (win.startMs == lastWindowStart) return null
        lastWindowStart = win.startMs
        val end = minOf(win.endMs, pcmInfo.durationMs)
        if (end <= win.startMs) return Snapshot(win.startMs, win.endMs, "")
        val samples = runCatching { AudioPcmExtractor.readChunkMs(pcm, win.startMs, end) }.getOrNull()
        if (samples == null || samples.isEmpty()) return Snapshot(win.startMs, win.endMs, "")
        val raw = runCatching { OfflineAsrEngine.recognizeChunk(rec, samples, end - win.startMs) }.getOrElse {
            Log.w("RealtimeAsr", "recognize window failed: ${it.message}")
            emptyList()
        }
        val offset = raw.map { it.copy(startMs = it.startMs + win.startMs, endMs = it.endMs + win.startMs) }
        allSegments.addAll(offset)
        val text = offset.joinToString(" ") { it.text }.trim()
        return Snapshot(win.startMs, win.endMs, text, allSegments.toList())
    }

    fun snapshotSegments(): List<AiSubtitleGenerator.Segment> = allSegments.toList()

    /** 导出累计识别结果为 SRT（用于「导出实时字幕」）。 */
    fun buildSrt(): String =
        AiSubtitleGenerator.buildSrt(allSegments, allSegments.joinToString(" ") { it.text })

    fun close() {
        runCatching { recognizer?.release() }
        recognizer = null
        runCatching { pcmFile?.delete() }
        pcmFile = null
        info = null
        lastWindowStart = -1L
    }
}

/** 面向 UI 的模型选择：优先返回已下载模型，无则返回 null 并给出提示文案。 */
object RealtimeAsrSupport {
    fun firstDownloadedModelId(context: Context): String? =
        OfflineAsrModelStore(context).downloadedModels().firstOrNull()?.id

    fun missingModelMessage(): String =
        AppText.t("请先在「AI 字幕与翻译」中下载离线 ASR 模型", "Download an offline ASR model in \"AI subtitles & translation\" first")
}
