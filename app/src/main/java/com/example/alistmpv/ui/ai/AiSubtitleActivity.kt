package com.example.alistmpv.ui.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.repository.ai.AiSubtitleGenerator
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** AI 字幕生成与翻译（M6）。 */
class AiSubtitleActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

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
                androidx.compose.runtime.LaunchedEffect(ep, key, md) {
                    endpoint = ep; apiKey = key; model = md
                }

                val pickAudio = remember { mutableStateOf<Uri?>(null) }
                val launcher = rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.GetContent()
                ) { uri: Uri? -> pickAudio.value = uri }
                var audioUri by pickAudio
                var translateText by remember { mutableStateOf("") }
                var targetLang by remember { mutableStateOf("中文") }
                var status by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AI 字幕与翻译", style = MaterialTheme.typography.titleLarge)

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("OpenAI 兼容端点配置", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(endpoint, { endpoint = it }, label = { Text("API Base（如 https://api.openai.com/v1）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(model, { model = it }, label = { Text("转写模型（whisper-1）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(onClick = {
                                scope.launch {
                                    prefs.setAiConfig(endpoint.trim(), apiKey.trim(), model.trim())
                                    status = "已保存 AI 配置"
                                }
                            }) { Text("保存配置") }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("语音转字幕", style = MaterialTheme.typography.titleMedium)
                            Text("选择本地音视频，上传音频至转写端点生成 .srt")
                            Button(onClick = { launcher.launch("audio/*") }) { Text("选择音频文件") }
                            audioUri?.let { uri ->
                                Text("已选: $uri", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    scope.launch {
                                        status = "转写中…"
                                        val cfg = AiSubtitleGenerator.Config(
                                            endpoint = endpoint.trimEnd('/') + "/audio/transcriptions",
                                            apiKey = apiKey.trim(),
                                            model = model.trim().ifBlank { "whisper-1" }
                                        )
                                        val out = java.io.File(context.filesDir, "subtitles")
                                        val r = AiSubtitleGenerator.transcribe(context, uri, out, "ai_" + System.currentTimeMillis(), cfg)
                                        status = when (r) {
                                            is AiSubtitleGenerator.Result.Success -> "已生成: ${r.file.absolutePath}\n${r.text.take(120)}"
                                            is AiSubtitleGenerator.Result.Error -> "失败: ${r.message}"
                                        }
                                    }
                                }) { Text("开始转写") }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("文本翻译", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(translateText, { translateText = it }, label = { Text("待翻译文本") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(targetLang, { targetLang = it }, label = { Text("目标语言") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(onClick = {
                                scope.launch {
                                    status = "翻译中…"
                                    val r = AiSubtitleGenerator.translate(
                                        text = translateText,
                                        targetLang = targetLang,
                                        endpoint = endpoint.trimEnd('/') + "/chat/completions",
                                        apiKey = apiKey.trim(),
                                        model = "gpt-4o-mini"
                                    )
                                    status = when (r) {
                                        is AiSubtitleGenerator.Result.Success -> r.text
                                        is AiSubtitleGenerator.Result.Error -> "失败: ${r.message}"
                                    }
                                }
                            }) { Text("翻译") }
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, AiSubtitleActivity::class.java))
        }
    }
}
