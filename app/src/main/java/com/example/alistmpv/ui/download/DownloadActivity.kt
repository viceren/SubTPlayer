package com.example.alistmpv.ui.download

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.database.DownloadTaskDao
import com.example.alistmpv.database.DownloadTaskEntity
import com.example.alistmpv.domain.download.DirectDownloadService
import com.example.alistmpv.ui.neoplayer.NeoColors
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext
import java.io.File

/** 下载管理页（M10）：持久化任务列表 + 前台服务后台下载 + 暂停/继续/断点续传。 */
class DownloadActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val dao: DownloadTaskDao = GlobalContext.get().get()
                val tasks by dao.all().collectAsState(initial = emptyList())
                var url by remember { mutableStateOf("") }
                var mode by remember { mutableStateOf("direct") }

                fun startNew() {
                    if (url.isBlank()) return
                    scope.launch {
                        val outDir = File(context.getExternalFilesDir("downloads"), "").apply { mkdirs() }
                        val cleanName = url.trimEnd('/').substringAfterLast('/').substringBefore('?')
                            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                            .let { if (it.isBlank() || it == "m3u8") "dl_${System.currentTimeMillis()}" else it }
                            .take(80)
                        val fileName = if (mode == "hls" && !cleanName.endsWith(".ts")) "$cleanName.ts" else cleanName
                        val target = File(outDir, fileName)
                        val id = dao.upsert(
                            DownloadTaskEntity(
                                url = url.trim(), filePath = target.absolutePath, mode = mode,
                                status = "QUEUED", totalBytes = 0, message = "排队中"
                            )
                        )
                        DirectDownloadService.startTask(context, id)
                        url = ""
                    }
                }

                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("下载管理", fontSize = 26.sp, color = NeoColors.title)
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = NeoColors.card)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(url, { url = it }, label = { Text("下载 URL（直链或 .m3u8）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { mode = "direct" }, colors = ButtonDefaults.buttonColors(containerColor = if (mode == "direct") NeoColors.title else NeoColors.tonal, contentColor = if (mode == "direct") Color.White else NeoColors.textDark)) { Text("直链分片") }
                                Button(onClick = { mode = "hls" }, colors = ButtonDefaults.buttonColors(containerColor = if (mode == "hls") NeoColors.title else NeoColors.tonal, contentColor = if (mode == "hls") Color.White else NeoColors.textDark)) { Text("HLS m3u8") }
                            }
                            Button(onClick = { startNew() }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("添加到下载") }
                        }
                    }

                    if (tasks.isEmpty()) {
                        Text("暂无下载任务。任务保存在数据库中，支持后台下载与断点续传。", fontSize = 13.sp, color = NeoColors.textSecondary)
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tasks, key = { it.id }) { t ->
                                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = NeoColors.card)) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(t.filePath.substringAfterLast('/'), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(t.message, fontSize = 12.sp, color = NeoColors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        if (t.status == "RUNNING" || t.status == "QUEUED") {
                                            LinearProgressIndicator(progress = { t.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            when (t.status) {
                                                "RUNNING", "QUEUED" -> OutlinedButton(onClick = { DirectDownloadService.pauseTask(context, t.id) }) { Text("暂停", fontSize = 12.sp) }
                                                "PAUSED", "ERROR" -> OutlinedButton(onClick = { DirectDownloadService.resumeTask(context, t.id) }) { Text("继续", fontSize = 12.sp) }
                                                "DONE" -> Button(onClick = { PlayerActivity.start(context, t.filePath) }) { Text("播放", fontSize = 12.sp) }
                                            }
                                            OutlinedButton(onClick = {
                                                scope.launch {
                                                    runCatching { File(t.filePath).delete() }
                                                    dao.deleteById(t.id)
                                                }
                                            }) { Text("删除", fontSize = 12.sp) }
                                        }
                                    }
                                }
                            }
                        }
                    }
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
