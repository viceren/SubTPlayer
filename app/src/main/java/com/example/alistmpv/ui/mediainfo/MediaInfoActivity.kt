package com.example.alistmpv.ui.mediainfo

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File

/** 媒体信息页（M9）：对应原版 live.alist.mpv.ui.mediainfo.MediaInfoActivity。 */
class MediaInfoActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra(EXTRA_PATH).orEmpty()
        setContent {
            NeoContent {
                var info by remember { mutableStateOf(probe(path)) }
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("媒体信息", style = MaterialTheme.typography.titleLarge)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("路径: $path")
                            Text("信息:\n$info")
                        }
                    }
                    Button(onClick = { info = probe(path) }) { Text("重新探测") }
                }
            }
        }
    }

    private fun probe(path: String): String = runCatching {
        if (path.isBlank()) return "未指定路径"
        val file = File(path)
        if (file.exists()) {
            buildString {
                append("文件名: ").append(file.name).append('\n')
                append("大小: ").append(file.length()).append(" B (")
                    .append("%.2f MB".format(file.length() / 1024.0 / 1024.0)).append(")\n")
                append("扩展名: ").append(file.extension.ifBlank { "无" }).append('\n')
                append("父目录: ").append(file.parent).append('\n')
                append("最后修改: ").append(java.util.Date(file.lastModified())).append('\n')
                append("可读: ").append(file.canRead()).append("  可写: ").append(file.canWrite())
            }
        } else {
            "本地文件不存在（网络 URL 需通过 mpv 探测）"
        }
    }.getOrElse { "探测失败: ${it.message}" }

    companion object {
        const val EXTRA_PATH = "path"
        fun start(context: Context, path: String) {
            context.startActivity(Intent(context, MediaInfoActivity::class.java).putExtra(EXTRA_PATH, path))
        }
    }
}
