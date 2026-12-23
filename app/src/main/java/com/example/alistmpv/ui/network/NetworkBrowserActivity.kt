package com.example.alistmpv.ui.network

import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.alistmpv.database.NetworkConnectionEntity
import com.example.alistmpv.domain.network.NetworkFile
import com.example.alistmpv.domain.network.NetworkProtocol
import com.example.alistmpv.domain.network.NetworkRepository
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** 网络存储浏览器（M2）：管理 FTP/SMB/WebDAV 连接并浏览目录。 */
class NetworkBrowserActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val repo: NetworkRepository = GlobalContext.get().get()
                val connections by repo.connections().collectAsState(initial = emptyList())
                val scope = rememberCoroutineScope()

                var name by remember { mutableStateOf("") }
                var host by remember { mutableStateOf("") }
                var portText by remember { mutableStateOf("") }
                var path by remember { mutableStateOf("/") }
                var user by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var protocol by remember { mutableStateOf(NetworkProtocol.WEBDAV) }
                var anonymous by remember { mutableStateOf(false) }
                var status by remember { mutableStateOf("") }

                var current by remember { mutableStateOf<NetworkConnectionEntity?>(null) }
                var currentPath by remember { mutableStateOf("/") }
                var files by remember { mutableStateOf<List<NetworkFile>>(emptyList()) }
                var showForm by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("网络存储", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = { showForm = !showForm }) { Text(if (showForm) "收起新建连接" else "新建连接") }

                    // 新建连接表单（可折叠）
                    if (showForm) Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NetworkProtocol.entries.forEach { p ->
                                    Button(onClick = { protocol = p }) {
                                        Text(if (protocol == p) "[${p.name}]" else p.name)
                                    }
                                }
                            }
                            OutlinedTextField(name, { name = it }, label = { Text("名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(host, { host = it }, label = { Text("主机") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(portText, { portText = it }, label = { Text("端口（0=默认 ${protocol.defaultPort}）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(path, { path = it }, label = { Text("路径") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(user, { user = it }, label = { Text("用户名") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(password, { password = it }, label = { Text("密码") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("匿名", modifier = Modifier.weight(1f))
                                androidx.compose.material3.Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
                            }
                            Button(onClick = {
                                scope.launch {
                                    val entity = NetworkConnectionEntity(
                                        name = name.ifBlank { host },
                                        protocol = protocol.name,
                                        host = host,
                                        port = portText.toIntOrNull() ?: 0,
                                        path = path,
                                        username = user,
                                        password = password,
                                        isAnonymous = anonymous
                                    )
                                    repo.save(entity)
                                    status = "已保存连接: ${entity.name}"
                                }
                            }) { Text("保存连接") }
                        }
                    }

                    Text("已保存连接 (${connections.size})", style = MaterialTheme.typography.titleMedium)
                    Column {
                        connections.forEach { conn ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clickable {
                                        current = conn
                                        currentPath = if (runCatching { NetworkProtocol.valueOf(conn.protocol) }.getOrDefault(NetworkProtocol.WEBDAV) == NetworkProtocol.SMB) "/" else conn.path
                                        files = emptyList()
                                    }
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${conn.protocol} · ${conn.name}\n${conn.host}:${conn.port}${conn.path}", modifier = Modifier.weight(1f))
                                    Button(onClick = { scope.launch { repo.delete(conn) } }) { Text("删") }
                                }
                            }
                        }
                    }

                    current?.let { conn ->
                        Text("目录: $currentPath", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            Button(onClick = {
                                scope.launch {
                                    val r = repo.list(conn, currentPath)
                                    r.onSuccess { files = it; status = "${it.size} 项" }
                                        .onFailure { status = "失败: ${it.message}" }
                                }
                            }) { Text("列出") }
                            Button(onClick = { currentPath = currentPath.substringBeforeLast('/').ifBlank { "/" } }) { Text("上级") }
                        }
                        Column {
                            files.forEach { f ->
                                Text(
                                    "${if (f.isDirectory) "📁" else "🎬"} ${f.name}",
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (f.isDirectory) {
                                            currentPath = if (currentPath.endsWith("/")) "$currentPath${f.name}" else "$currentPath/${f.name}"
                                            scope.launch {
                                                repo.list(conn, currentPath).onSuccess {
                                                    files = it
                                                    status = "${it.size} 项"
                                                }.onFailure { status = "失败: ${it.message}" }
                                            }
                                        } else {
                                            val url = repo.streamUrl(conn, f)
                                            PlayerActivity.start(this@NetworkBrowserActivity, url)
                                        }
                                    }.padding(10.dp)
                                )
                            }
                        }
                    }

                    if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, NetworkBrowserActivity::class.java))
        }
    }
}
