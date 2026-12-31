package com.example.alistmpv.ui.danmu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.alistmpv.database.DanmakuServerEntity
import com.example.alistmpv.domain.danmu.DanmakuServerRepository
import com.example.alistmpv.prefs.DanmakuPreferences
import com.example.alistmpv.ui.player.PlayerActivity
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** 弹幕服务器与样式管理（M4）：对应原版弹幕设置页面。 */
class DanmakuManagerActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val koin = GlobalContext.get()
                val serverRepo: DanmakuServerRepository = koin.get()
                val dmPrefs: DanmakuPreferences = koin.get()
                val scope = rememberCoroutineScope()
                val context = LocalContext.current
                val servers by serverRepo.getAllServers().collectAsState(initial = emptyList())

                var name by remember { mutableStateOf("") }
                var baseUrl by remember { mutableStateOf("") }
                var status by remember { mutableStateOf("") }

                val textSize by dmPrefs.textSizeSp.collectAsState(initial = 18f)
                val opacity by dmPrefs.opacity.collectAsState(initial = 1f)
                val duration by dmPrefs.durationMs.collectAsState(initial = 6000L)
                val area by dmPrefs.area.collectAsState(initial = 0.6f)
                val maxCount by dmPrefs.maxCount.collectAsState(initial = 120)

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(L("弹幕管理", "Danmaku manager"), style = MaterialTheme.typography.titleLarge)

                    // 服务器列表
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(L("弹幕服务器 (${servers.size})", "Danmaku servers (${servers.size})"), style = MaterialTheme.typography.titleMedium)
                            servers.forEach { s ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = s.enabled,
                                        onCheckedChange = { v -> scope.launch { serverRepo.updateServer(s.copy(enabled = v)) } }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(s.name)
                                        Text(s.baseUrl, style = MaterialTheme.typography.bodySmall)
                                    }
                            Button(onClick = { scope.launch { serverRepo.deleteServer(s) } }) { Text(L("删", "Del")) }
                                }
                            }
                    OutlinedTextField(name, { name = it }, label = { Text(L("名称", "Name")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text(L("API 基址", "API base URL")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        if (baseUrl.isNotBlank()) {
                                            serverRepo.insertServer(
                                                DanmakuServerEntity(name = name.ifBlank { baseUrl }, baseUrl = baseUrl.trim(), enabled = true)
                                            )
                                            name = ""; baseUrl = ""
                                status = NeoL10n.t(context, "已添加服务器", "Server added")
                            } else status = NeoL10n.t(context, "请填写 API 基址", "Enter the API base URL")
                                    }
                    }) { Text(L("添加服务器", "Add server")) }
                                Button(onClick = {
                        scope.launch { serverRepo.initializeDefaultServers(); status = NeoL10n.t(context, "已恢复默认服务器", "Default servers restored") }
                    }) { Text(L("恢复默认", "Restore defaults")) }
                            }
                        }
                    }

                    // 本地弹幕文件导入
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(L("本地弹幕", "Local danmaku"), style = MaterialTheme.typography.titleMedium)
                    Text(L("支持导入 .xml / .ass / .srt 弹幕文件，在播放器中也可直接打开。", "Supports importing .xml / .ass / .srt danmaku files; they can also be opened directly in the player."))
                    Button(onClick = { pickFile.launch("*/*") }) { Text(L("选择本地弹幕文件", "Choose local danmaku file")) }
                        }
                    }

                    // 弹幕样式
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(L("弹幕样式", "Danmaku style"), style = MaterialTheme.typography.titleMedium)
                    Text(L("字号: ${textSize.toInt()}sp", "Font size: ${textSize.toInt()}sp"))
                            Slider(value = textSize, onValueChange = { scope.launch { dmPrefs.setTextSizeSp(it) } }, valueRange = 10f..32f)
                    Text(L("不透明度: ${(opacity * 100).toInt()}%", "Opacity: ${(opacity * 100).toInt()}%"))
                            Slider(value = opacity, onValueChange = { scope.launch { dmPrefs.setOpacity(it) } }, valueRange = 0.2f..1f)
                    Text(L("停留时长: ${duration / 1000}s", "Duration: ${duration / 1000}s"))
                            Slider(value = duration.toFloat(), onValueChange = { scope.launch { dmPrefs.setDurationMs(it.toLong()) } }, valueRange = 3000f..12000f)
                    Text(L("显示区域: ${(area * 100).toInt()}%", "Display area: ${(area * 100).toInt()}%"))
                            Slider(value = area, onValueChange = { scope.launch { dmPrefs.setArea(it) } }, valueRange = 0.3f..1f)
                    Text(L("同屏上限: $maxCount", "Max on screen: $maxCount"))
                            Slider(value = maxCount.toFloat(), onValueChange = { scope.launch { dmPrefs.setMaxCount(it.toInt()) } }, valueRange = 30f..300f)
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    private val pickFile = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            PlayerActivity.start(this, uri, danmakuOnly = true)
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, DanmakuManagerActivity::class.java))
        }
    }
}
