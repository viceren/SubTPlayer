package com.example.alistmpv.ui.download

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alistmpv.domain.download.DirectChunkEngine
import com.example.alistmpv.domain.download.HlsM3u8Engine
import okhttp3.OkHttpClient
import java.io.File

/** 下载管理页（M10）：直链分片 / HLS m3u8。 */
class DownloadActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var url by remember { mutableStateOf("") }
                var mode by remember { mutableStateOf("direct") }
                var status by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("下载管理", style = MaterialTheme.typography.titleLarge)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(url, { url = it }, label = { Text("下载 URL（直链或 .m3u8）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { mode = "direct" }) { Text(if (mode == "direct") "[直链分片]" else "直链分片") }
                                Button(onClick = { mode = "hls" }) { Text(if (mode == "hls") "[HLS m3u8]" else "HLS m3u8") }
                            }
                            Button(onClick = {
                                scope.launch {
                                    if (url.isBlank()) { status = "请填写 URL"; return@launch }
                                    val outDir = File(context.getExternalFilesDir("downloads"), "")
                                    outDir.mkdirs()
                                    val target = File(outDir, "dl_" + System.currentTimeMillis() + if (mode == "hls") ".ts" else ".bin")
                                    status = "下载中…"
                                    val ok = withContext(Dispatchers.IO) {
                                        val client = OkHttpClient()
                                        if (mode == "hls") HlsM3u8Engine(client).download(url, target)
                                        else DirectChunkEngine(client).download(url, target)
                                    }
                                    status = if (ok) "完成: ${target.absolutePath} (${target.length()} B)" else "下载失败"
                                }
                            }) { Text("开始下载") }
                        }
                    }
                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, DownloadActivity::class.java))
        }
    }
}
