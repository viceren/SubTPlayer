package com.example.alistmpv.ui.subtitle

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.alistmpv.domain.subtitle.OnlineSubtitleRepository
import com.example.alistmpv.domain.subtitle.SubtitleEndpoints
import com.example.alistmpv.domain.subtitle.SubtitleSearchResult
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** 在线字幕搜索与下载（M5）：Subdl / OpenSubtitles / Wyzie / 迅雷。 */
class SubtitleSearchActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialQuery = intent.getStringExtra(EXTRA_QUERY).orEmpty()
        val mediaPath = intent.getStringExtra(EXTRA_MEDIA).orEmpty()

        setContent {
            NeoContent {
                val koin = GlobalContext.get()
                val repo: OnlineSubtitleRepository = koin.get()
                val prefs: AdvancedPreferences = koin.get()
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                var query by remember { mutableStateOf(initialQuery) }
                var lang by remember { mutableStateOf("zh") }
                var source by remember { mutableStateOf<OnlineSubtitleRepository.Source>(OnlineSubtitleRepository.Source.Subdl) }
                var results by remember { mutableStateOf<List<SubtitleSearchResult>>(emptyList()) }
                var status by remember { mutableStateOf("") }

                var subdlKey by remember { mutableStateOf("") }
                var osKey by remember { mutableStateOf("") }
                var wyzieKey by remember { mutableStateOf("") }
                val sd by prefs.subdlApiKey.collectAsState(initial = "")
                val ok by prefs.openSubtitlesApiKey.collectAsState(initial = "")
                val wk by prefs.wyzieApiKey.collectAsState(initial = "")
                androidx.compose.runtime.LaunchedEffect(sd, ok, wk) {
                    subdlKey = sd; osKey = ok; wyzieKey = wk
                }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("在线字幕搜索", style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(query, { query = it }, label = { Text("影片名 / 关键字") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(lang, { lang = it }, label = { Text("语言代码（zh / en / ja…）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            OnlineSubtitleRepository.Source.Subdl,
                            OnlineSubtitleRepository.Source.OpenSubtitles,
                            OnlineSubtitleRepository.Source.Wyzie,
                            OnlineSubtitleRepository.Source.Xunlei
                        ).forEach { s ->
                            Button(onClick = { source = s }) {
                                Text(if (source == s) "[${s.label}]" else s.label)
                            }
                        }
                    }

                    Button(onClick = {
                        scope.launch {
                            status = "搜索中…"
                            results = repo.search(source, query, lang)
                            status = "找到 ${results.size} 条（${source.label}）"
                        }
                    }) { Text("搜索") }

                    // 结果列表
                    results.forEach { r ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${r.name}  [${r.language}]", style = MaterialTheme.typography.bodyMedium)
                                Text("来源: ${r.source} · id=${r.id}", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    scope.launch {
                                        val target = java.io.File(context.filesDir, SubtitleEndpoints.SUBTITLE_DIR)
                                        val file = repo.download(r, target, r.name.ifBlank { query })
                                        status = if (file != null) {
                                            if (mediaPath.isNotBlank()) {
                                                PlayerActivity.start(context, mediaPath)
                                                "已下载并打开播放器: ${file.name}"
                                            } else "已下载到 ${file.absolutePath}"
                                        } else "下载失败，请检查 API key 或网络"
                                    }
                                }) { Text("下载并加载") }
                            }
                        }
                    }

                    // API key 配置
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("字幕服务 API Key（自行申请）", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(subdlKey, { subdlKey = it }, label = { Text("Subdl API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(osKey, { osKey = it }, label = { Text("OpenSubtitles API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(wyzieKey, { wyzieKey = it }, label = { Text("Wyzie API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(onClick = {
                                scope.launch {
                                    prefs.setSubtitleApiKeys(subdlKey.trim(), osKey.trim(), wyzieKey.trim())
                                    status = "已保存字幕 API Key"
                                }
                            }) { Text("保存 Key") }
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    companion object {
        const val EXTRA_QUERY = "query"
        const val EXTRA_MEDIA = "media"

        fun start(context: Context, query: String = "", media: String = "") {
            context.startActivity(
                Intent(context, SubtitleSearchActivity::class.java)
                    .putExtra(EXTRA_QUERY, query)
                    .putExtra(EXTRA_MEDIA, media)
            )
        }
    }
}
