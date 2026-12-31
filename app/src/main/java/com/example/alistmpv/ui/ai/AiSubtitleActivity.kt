package com.example.alistmpv.ui.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.repository.ai.AiSubtitleGenerator
import com.example.alistmpv.repository.ai.OfflineAsrCatalog
import com.example.alistmpv.repository.ai.OfflineAsrModelStore
import com.example.alistmpv.repository.ai.TranslateProvider
import com.example.alistmpv.repository.ai.TranslationEngine
import com.example.alistmpv.repository.ai.TranslationOutcome
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoSubActivity
import com.example.alistmpv.ui.neoplayer.NeoL10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

/** AI 字幕生成与在线翻译（M6）：ML Kit 离线 + 多服务商云端 + 字幕文件翻译。 */
class AiSubtitleActivity : NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val prefs: AdvancedPreferences = GlobalContext.get().get()
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                var endpoint by remember { mutableStateOf("") }
                var apiKey by remember { mutableStateOf("") }
                var model by remember { mutableStateOf("") }
                val ep by prefs.aiEndpoint.collectAsState(initial = "https://api.openai.com/v1")
                val key by prefs.aiApiKey.collectAsState(initial = "")
                val md by prefs.aiModel.collectAsState(initial = "whisper-1")
                val sttLang by prefs.aiSttLanguage.collectAsState(initial = "auto")
                androidx.compose.runtime.LaunchedEffect(ep, key, md) {
                    endpoint = ep; apiKey = key; model = md
                }

                var provider by remember { mutableStateOf(TranslateProvider.ML_KIT) }
                var targetLang by remember { mutableStateOf("中文") }
                var translateText by remember { mutableStateOf("") }
                var status by remember { mutableStateOf("") }
                var generatedFile by remember { mutableStateOf<java.io.File?>(null) }
                var asrEngine by remember { mutableStateOf("local") }
                val modelStore = remember { OfflineAsrModelStore(context) }
                var modelIdx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                var downloadedVersion by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                var downloading by remember { mutableStateOf(false) }
                var downloadText by remember { mutableStateOf("") }

                val pickAudio = remember { mutableStateOf<Uri?>(null) }
                val audioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                    pickAudio.value = uri
                }
                var audioUri by pickAudio

                val pickSubtitle = remember { mutableStateOf<Uri?>(null) }
                val subtitleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
                    pickSubtitle.value = uri
                }
                var subtitleUri by pickSubtitle

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    intent.getStringExtra(EXTRA_SUBTITLE_URI)?.let { subtitleUri = Uri.parse(it) }
                    intent.getStringExtra(EXTRA_TARGET_LANG)?.let { targetLang = it }
                    intent.getStringExtra(EXTRA_AUDIO_URI)?.let { audioUri = Uri.parse(it) }
                }

                val outRoot = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "subtitles")
                val sttOptions = listOf(
                    "auto" to L("自动识别", "Auto detect"),
                    "zh" to L("中文", "Chinese"),
                    "en" to L("英语", "English"),
                    "ja" to L("日语", "Japanese"),
                    "ko" to L("韩语", "Korean"),
                    "fr" to L("法语", "French"),
                    "de" to L("德语", "German"),
                    "es" to L("西班牙语", "Spanish"),
                    "ru" to L("俄语", "Russian")
                )
                val translateSubtitleFile: (java.io.File, String) -> Unit = { sourceFile, input ->
                    scope.launch {
                        status = NeoL10n.t(context, "翻译中…", "Translating…")
                        val ep = if (provider == TranslateProvider.OPENAI_COMPAT) {
                            AiSubtitleGenerator.endpointFor(endpoint, "/chat/completions")
                        } else ""
                        val r = TranslationEngine.translateSubtitle(
                            context = context,
                            input = input,
                            target = targetLang,
                            provider = provider,
                            apiKey = apiKey.trim(),
                            endpointOverride = ep,
                            onProgress = { done, total ->
                                status = NeoL10n.t(context, "翻译中 $done/$total", "Translating $done/$total")
                            }
                        )
                        status = when (r) {
                            is TranslationOutcome.Ok -> {
                                val out = TranslationEngine.writeTranslatedSubtitle(
                                    sourceFile, TranslationEngine.languageCode(targetLang), r.text
                                )
                                NeoL10n.t(context, "已生成: ${out.absolutePath}", "Generated: ${out.absolutePath}")
                            }
                            is TranslationOutcome.Err -> NeoL10n.t(context, "失败: ${r.message}", "Failed: ${r.message}")
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(L("AI 字幕与翻译", "AI subtitles & translation"), style = MaterialTheme.typography.titleLarge)

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("翻译服务商", "Translation provider"), style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TranslateProvider.entries.forEach { p ->
                                    val sel = provider == p
                                    Button(
                                        onClick = { provider = p },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (sel) Color(0xFF505D87) else Color(0xFFE1E2EC),
                                            contentColor = if (sel) Color.White else Color(0xFF1B1B1F)
                                        )
                                    ) { Text(p.label, maxLines = 2, fontSize = 11.sp) }
                                }
                            }
                            OutlinedTextField(targetLang, { targetLang = it }, label = { Text(L("目标语言（中文/英语/日语…）", "Target language (Chinese/English/Japanese…)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            if (provider.needsKey) {
                                OutlinedTextField(apiKey, { apiKey = it }, label = { Text("${provider.label} API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            }
                            if (provider == TranslateProvider.OPENAI_COMPAT) {
                                OutlinedTextField(endpoint, { endpoint = it }, label = { Text(L("API Base（如 https://api.openai.com/v1）", "API Base (e.g. https://api.openai.com/v1)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            }
                            OutlinedTextField(model, { model = it }, label = { Text(L("转写模型（如 whisper-1）", "Transcription model (e.g. whisper-1)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedButton(onClick = {
                                scope.launch {
                                    prefs.setAiConfig(endpoint.trim(), apiKey.trim(), model.trim())
                                    status = NeoL10n.t(context, "AI 配置已保存", "AI settings saved")
                                }
                            }) { Text(L("保存 AI 配置", "Save AI settings")) }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("字幕文件翻译（保留时间轴）", "Subtitle file translation (keep timing)"), style = MaterialTheme.typography.titleMedium)
                            Text(L("选择 .srt / .vtt 字幕文件，翻译后导出同名 .目标语言.srt", "Pick a .srt / .vtt file; exports <name>.<lang>.srt"))
                            Button(onClick = { subtitleLauncher.launch("*/*") }) { Text(L("选择字幕文件", "Choose subtitle file")) }
                            subtitleUri?.let { uri ->
                                Text(L("已选: ${uri.lastPathSegment}", "Selected: ${uri.lastPathSegment}"), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    scope.launch {
                                        status = NeoL10n.t(context, "翻译中…", "Translating…")
                                        val input = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                                        if (input.isNullOrBlank()) {
                                            status = NeoL10n.t(context, "无法读取字幕文件", "Unable to read subtitle file")
                                            return@launch
                                        }
                                        outRoot.mkdirs()
                                        val sourceFile = java.io.File(outRoot, uri.lastPathSegment ?: "subtitle.srt")
                                        runCatching { sourceFile.writeText(input) }
                                        translateSubtitleFile(sourceFile, input)
                                    }
                                }) { Text(L("翻译字幕文件", "Translate subtitle file")) }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("文本翻译", "Text translation"), style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(translateText, { translateText = it }, label = { Text(L("待翻译文本", "Text to translate")) }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                scope.launch {
                                    status = NeoL10n.t(context, "翻译中…", "Translating…")
                                    val ep = if (provider == TranslateProvider.OPENAI_COMPAT) {
                                        AiSubtitleGenerator.endpointFor(endpoint, "/chat/completions")
                                    } else ""
                                    val r = if (provider == TranslateProvider.ML_KIT)
                                        TranslationEngine.translateOffline(context, translateText, targetLang)
                                    else
                                        TranslationEngine.translateCloud(provider, translateText, targetLang, apiKey.trim(), ep)
                                    status = when (r) {
                                        is TranslationOutcome.Ok -> r.text
                                        is TranslationOutcome.Err -> NeoL10n.t(context, "失败: ${r.message}", "Failed: ${r.message}")
                                    }
                                }
                            }) { Text(L("翻译", "Translate")) }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("语音转字幕", "Speech to subtitles"), style = MaterialTheme.typography.titleMedium)
                            Text(L("选择本地音视频，生成带时间轴的 .srt 字幕", "Pick a local audio/video file to generate a timed .srt"))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { asrEngine = "local" },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (asrEngine == "local") Color(0xFF505D87) else Color(0xFFE1E2EC),
                                        contentColor = if (asrEngine == "local") Color.White else Color(0xFF1B1B1F)
                                    )
                                ) { Text(L("本地离线", "On-device"), fontSize = 12.sp) }
                                Button(
                                    onClick = { asrEngine = "cloud" },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (asrEngine == "cloud") Color(0xFF505D87) else Color(0xFFE1E2EC),
                                        contentColor = if (asrEngine == "cloud") Color.White else Color(0xFF1B1B1F)
                                    )
                                ) { Text(L("云端 Whisper", "Cloud Whisper"), fontSize = 12.sp) }
                            }
                            if (asrEngine == "local") {
                                val model = OfflineAsrCatalog.MODELS[modelIdx.coerceIn(0, OfflineAsrCatalog.MODELS.lastIndex)]
                                val ready = remember(modelIdx, downloadedVersion) { modelStore.isDownloaded(model) }
                                OutlinedButton(onClick = {
                                    if (!downloading) modelIdx = (modelIdx + 1) % OfflineAsrCatalog.MODELS.size
                                }) { Text(L("模型：${model.localizedName()}（${model.approxSizeMb} MB）", "Model: ${model.localizedName()} (${model.approxSizeMb} MB)")) }
                                Text(model.localizedDescription(), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (ready) L("已下载 · ${model.localizedCoverage()}", "Downloaded · ${model.localizedCoverage()}")
                                    else L("未下载 · ${model.localizedCoverage()}", "Not downloaded · ${model.localizedCoverage()}"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!ready) {
                                    val downloadingLabel = L("下载中", "Downloading")
                                    Button(
                                        enabled = !downloading,
                                        onClick = {
                                            downloading = true
                                            downloadText = NeoL10n.t(context, "准备下载…", "Preparing download…")
                                            scope.launch {
                                                val ok = modelStore.download(model) { done, total, file ->
                                                    val pct = if (total > 0) (done * 100 / total).coerceIn(0, 100) else 0
                                                    downloadText = "$downloadingLabel $pct%" + if (file.isNotBlank()) " · $file" else ""
                                                }
                                                downloading = false
                                                downloadedVersion++
                                                status = if (ok) {
                                                    NeoL10n.t(context, "模型已下载: ${model.localizedName()}", "Model downloaded: ${model.localizedName()}")
                                                } else {
                                                    NeoL10n.t(context, "模型下载失败，请检查网络", "Model download failed; check network")
                                                }
                                            }
                                        }
                                    ) { Text(L("下载离线模型", "Download offline model")) }
                                } else {
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            modelStore.delete(model)
                                            downloadedVersion++
                                            status = NeoL10n.t(context, "已删除模型: ${model.localizedName()}", "Model deleted: ${model.localizedName()}")
                                        }
                                    }) { Text(L("删除离线模型", "Delete offline model")) }
                                }
                                if (downloadText.isNotBlank()) Text(downloadText, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text(L("上传音频至 OpenAI 兼容转写端点生成 .srt", "Upload audio to an OpenAI-compatible endpoint to generate .srt"))
                            }
                            Button(onClick = { audioLauncher.launch(arrayOf("audio/*", "video/*")) }) { Text(L("选择音视频文件", "Choose audio/video file")) }
                            val sttLabel = sttOptions.firstOrNull { it.first == sttLang }?.second ?: L("自动识别", "Auto detect")
                            OutlinedButton(onClick = {
                                val idx = sttOptions.indexOfFirst { it.first == sttLang }.coerceAtLeast(0)
                                val next = sttOptions[(idx + 1) % sttOptions.size]
                                scope.launch { prefs.setAiSttLanguage(next.first) }
                            }) { Text(L("识别语言：$sttLabel", "Language: $sttLabel")) }
                            audioUri?.let { uri ->
                                Text(L("已选: $uri", "Selected: $uri"), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    scope.launch {
                                        status = NeoL10n.t(context, "转写中…", "Transcribing…")
                                        val r = if (asrEngine == "local") {
                                            val model = OfflineAsrCatalog.MODELS[modelIdx.coerceIn(0, OfflineAsrCatalog.MODELS.lastIndex)]
                                            AiSubtitleGenerator.transcribeLocal(
                                                context, uri, outRoot, "ai_" + System.currentTimeMillis(), model.id,
                                                onProgress = { stage, done, total ->
                                                    withContext(Dispatchers.Main) {
                                                        status = when (stage) {
                                                            "extract" -> NeoL10n.t(context, "解码音频…", "Decoding audio…")
                                                            else -> NeoL10n.t(context, "离线识别 $done/$total", "Recognizing on-device $done/$total")
                                                        }
                                                    }
                                                }
                                            )
                                        } else {
                                            val cfg = AiSubtitleGenerator.Config(
                                                endpoint = AiSubtitleGenerator.endpointFor(endpoint, "/audio/transcriptions"),
                                                apiKey = apiKey.trim(),
                                                model = model.trim().ifBlank { "whisper-1" },
                                                language = if (sttLang == "auto") "" else sttLang
                                            )
                                            AiSubtitleGenerator.transcribe(
                                                context, uri, outRoot, "ai_" + System.currentTimeMillis(), cfg,
                                                onProgress = { uploaded, total ->
                                                    withContext(Dispatchers.Main) {
                                                        status = if (total > 0) {
                                                            NeoL10n.t(context, "上传转写中 ${(uploaded * 100 / total).coerceIn(0, 100)}%", "Uploading ${(uploaded * 100 / total).coerceIn(0, 100)}%")
                                                        } else NeoL10n.t(context, "上传转写中…", "Uploading…")
                                                    }
                                                }
                                            )
                                        }
                                        status = when (r) {
                                            is AiSubtitleGenerator.Result.Success -> {
                                                generatedFile = r.file
                                                NeoL10n.t(context, "已生成: ${r.file.absolutePath}", "Generated: ${r.file.absolutePath}") + "\n" + r.text.take(120)
                                            }
                                            is AiSubtitleGenerator.Result.Error -> NeoL10n.t(context, "失败: ${r.message}", "Failed: ${r.message}")
                                        }
                                    }
                                }) { Text(L("开始转写", "Start transcription")) }
                                generatedFile?.let { file ->
                                    Button(onClick = {
                                        scope.launch {
                                            val input = runCatching { file.readText() }.getOrNull()
                                            if (input.isNullOrBlank()) status = NeoL10n.t(context, "无法读取生成的字幕", "Unable to read generated subtitles")
                                            else translateSubtitleFile(file, input)
                                        }
                                    }) { Text(L("翻译该字幕", "Translate this subtitle")) }
                                }
                            }
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    companion object {
        const val EXTRA_SUBTITLE_URI = "subtitle_uri"
        const val EXTRA_TARGET_LANG = "target_lang"
        const val EXTRA_AUDIO_URI = "audio_uri"

        fun start(context: Context) {
            context.startActivity(Intent(context, AiSubtitleActivity::class.java))
        }

        fun startForSubtitle(context: Context, subtitleUri: String, targetLang: String = "中文") {
            context.startActivity(
                Intent(context, AiSubtitleActivity::class.java)
                    .putExtra(EXTRA_SUBTITLE_URI, subtitleUri)
                    .putExtra(EXTRA_TARGET_LANG, targetLang)
            )
        }
    }
}
