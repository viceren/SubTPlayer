package com.example.alistmpv.ui.subtitle

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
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
import com.example.alistmpv.prefs.SubtitlePreferences
import com.example.alistmpv.ui.player.PlayerActivity
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * 将 SAF 树 URI（externalstorage / downloads / media provider）尽量还原为文件系统路径。
 * 无法识别时返回 null，由调用方回退为保存 URI 字符串。
 */
internal fun treeUriToPath(uri: Uri): String? {
    val authority = uri.authority.orEmpty()
    val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        ?: runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        ?: return null
    return when {
        authority == "com.android.externalstorage.documents" -> {
            val parts = docId.split(':', limit = 2)
            val volume = parts[0]
            val rel = parts.getOrElse(1) { "" }.trimStart('/')
            val root = if (volume.equals("primary", ignoreCase = true)) {
                Environment.getExternalStorageDirectory()?.absolutePath ?: "/storage/emulated/0"
            } else {
                "/storage/$volume"
            }
            if (rel.isEmpty()) root else "$root/$rel"
        }
        authority == "com.android.providers.downloads.documents" && docId.startsWith("raw:") -> {
            docId.removePrefix("raw:")
        }
        else -> null
    }
}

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
                val subPrefs: SubtitlePreferences = koin.get()
                val scope = rememberCoroutineScope()
                val context = LocalContext.current

                var query by remember { mutableStateOf(initialQuery) }
                var lang by remember { mutableStateOf("zh") }
                var source by remember { mutableStateOf<OnlineSubtitleRepository.Source>(OnlineSubtitleRepository.Source.Subdl) }
                var results by remember { mutableStateOf<List<SubtitleSearchResult>>(emptyList()) }
                var status by remember { mutableStateOf("") }
                var fontsDir by remember { mutableStateOf("") }
                var saveDir by remember { mutableStateOf("") }
                var saveToVideoDir by remember { mutableStateOf(false) }
                var sourcesFilter by remember { mutableStateOf("") }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    fontsDir = subPrefs.fontsDir.first()
                    saveDir = subPrefs.saveDir.first()
                    saveToVideoDir = subPrefs.saveToVideoDir.first()
                    sourcesFilter = subPrefs.sources.first()
                    val langs = subPrefs.languages.first()
                    val first = langs.split(',').firstOrNull()?.trim().orEmpty()
                    lang = when {
                        first.equals("English", true) || first.equals("en", true) -> "en"
                        first.equals("Chinese", true) || first.equals("zh", true) || first.contains("中文") -> "zh"
                        first.isNotBlank() -> first
                        else -> lang
                    }
                }
                val pickFontsTree = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        val p = treeUriToPath(uri) ?: uri.toString()
                        fontsDir = p
                        scope.launch { subPrefs.setFontsDir(p) }
                        status = NeoL10n.t(context, "已设置字体目录", "Font folder set")
                    }
                }
                val pickSaveTree = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        val p = treeUriToPath(uri) ?: uri.toString()
                        saveDir = p
                        scope.launch { subPrefs.setSaveDir(p) }
                        status = NeoL10n.t(context, "已设置字幕保存位置", "Subtitle save location set")
                    }
                }
                fun resolveSaveDir(): java.io.File {
                    if (saveToVideoDir && mediaPath.isNotBlank()) {
                        val parent = java.io.File(mediaPath).parentFile
                        if (parent != null) return parent
                    }
                    if (saveDir.isNotBlank() && !saveDir.startsWith("content://")) {
                        return java.io.File(saveDir).apply { mkdirs() }
                    }
                    return java.io.File(context.filesDir, SubtitleEndpoints.SUBTITLE_DIR)
                }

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
                    Text(L("在线字幕搜索", "Online subtitle search"), style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(query, { query = it }, label = { Text(L("影片名 / 关键字", "Movie name / keyword")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(lang, { lang = it }, label = { Text(L("语言代码（zh / en / ja…）", "Language code (zh / en / ja…)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)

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
                            status = NeoL10n.t(context, "搜索中…", "Searching…")
                            val all = repo.search(source, query, lang)
                            val tokens = sourcesFilter.split(',', '，').map { it.trim() }.filter { it.isNotBlank() }
                            results = if (tokens.isEmpty()) all else all.filter { r ->
                                tokens.any { tok ->
                                    r.source.contains(tok, ignoreCase = true) || r.language.contains(tok, ignoreCase = true) || r.name.contains(tok, ignoreCase = true)
                                }
                            }
                            status = NeoL10n.t(context, "找到 ${results.size} 条（${source.label}）", "Found ${results.size} results (${source.label})")
                        }
                    }) { Text(L("搜索", "Search")) }

                    // 结果列表
                    results.forEach { r ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${r.name}  [${r.language}]", style = MaterialTheme.typography.bodyMedium)
                                Text(L("来源: ${r.source} · id=${r.id}", "Source: ${r.source} · id=${r.id}"), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    scope.launch {
                                        val target = resolveSaveDir()
                                        val file = repo.download(r, target, r.name.ifBlank { query })
                                        status = if (file != null) {
                                            if (mediaPath.isNotBlank()) {
                                                PlayerActivity.start(context, mediaPath)
                                                NeoL10n.t(context, "已下载并打开播放器: ${file.name}", "Downloaded and opened player: ${file.name}")
                                            } else NeoL10n.t(context, "已下载到 ${file.absolutePath}", "Downloaded to ${file.absolutePath}")
                                        } else NeoL10n.t(context, "下载失败，请检查 API key 或网络", "Download failed; check API key or network")
                                    }
                                }) { Text(L("下载并加载", "Download & load")) }
                            }
                        }
                    }

                    // 字幕设置（对齐原版字幕搜索设置页）
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("字幕设置", "Subtitle settings"), style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { pickFontsTree.launch(null) }.padding(vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(L("字体目录", "Font folder"), style = MaterialTheme.typography.bodyMedium)
                                    Text(fontsDir.ifBlank { L("未设置（使用系统字体）", "Not set (use system fonts)") }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { pickSaveTree.launch(null) }.padding(vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(L("字幕保存位置", "Subtitle save location"), style = MaterialTheme.typography.bodyMedium)
                                    Text(saveDir.ifBlank { L("未设置（将使用视频默认）", "Not set (use video default)") }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(L("保存字幕到视频所在目录", "Save subtitles next to the video"), style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        L("优先将下载的字幕保存到视频同目录（支持本地、SMB、WebDAV、FTP），无写入权限或不支持时自动回退至本机目录", "Prefer saving downloaded subtitles next to the video (local, SMB, WebDAV, FTP); fall back to the local folder when unavailable"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = saveToVideoDir,
                                    onCheckedChange = {
                                        saveToVideoDir = it
                                        scope.launch { subPrefs.setSaveToVideoDir(it) }
                                    }
                                )
                            }
                            OutlinedTextField(sourcesFilter, { sourcesFilter = it }, label = { Text(L("字幕来源（空为全部语言，可选择过滤）", "Subtitle sources (empty = all languages, optional filter)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            androidx.compose.material3.TextButton(onClick = {
                                scope.launch { subPrefs.setSources(sourcesFilter.trim()) }
                                status = NeoL10n.t(context, "已保存字幕来源设置", "Subtitle source settings saved")
                            }) { Text(L("保存来源设置", "Save source settings")) }
                            androidx.compose.material3.OutlinedButton(onClick = {
                                scope.launch {
                                    val dir = resolveSaveDir()
                                    val n = dir.listFiles()?.count { it.isFile && runCatching { it.delete() }.getOrDefault(false) } ?: 0
                                    status = NeoL10n.t(context, "已清除 $n 个已下载字幕文件", "Cleared $n downloaded subtitle files")
                                }
                            }) { Text(L("清除字幕下载", "Clear downloaded subtitles")) }
                        }
                    }

                    // API key 配置
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("字幕服务 API Key（自行申请）", "Subtitle service API keys (your own)"), style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(subdlKey, { subdlKey = it }, label = { Text("Subdl API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(osKey, { osKey = it }, label = { Text("OpenSubtitles API Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(wyzieKey, { wyzieKey = it }, label = { Text("Wyzie API Key") }, supportingText = { Text(L("使用 sub.wyzie.io 字幕搜索需要此密钥。在 sub.wyzie.io/redeem 获取免费密钥。", "Required for sub.wyzie.io search. Get a free key at sub.wyzie.io/redeem.")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(onClick = {
                                scope.launch {
                                    prefs.setSubtitleApiKeys(subdlKey.trim(), osKey.trim(), wyzieKey.trim())
                                    status = NeoL10n.t(context, "已保存字幕 API Key", "Subtitle API keys saved")
                                }
                            }) { Text(L("保存 Key", "Save keys")) }
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                    if (source == OnlineSubtitleRepository.Source.Wyzie) {
                        Text(L("字幕搜索由 sub.wyzie.io 提供", "Subtitle search provided by sub.wyzie.io"), style = MaterialTheme.typography.bodySmall)
                    }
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
