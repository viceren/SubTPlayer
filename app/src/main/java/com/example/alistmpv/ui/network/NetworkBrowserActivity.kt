package com.example.alistmpv.ui.network

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.alistmpv.database.NetworkConnectionEntity
import com.example.alistmpv.domain.network.NetworkFile
import com.example.alistmpv.domain.network.NetworkProtocol
import com.example.alistmpv.domain.network.NetworkRepository
import com.example.alistmpv.ui.neoplayer.NeoColors
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** 网络存储浏览器：连接卡片 + 目录缩略图浏览 + 弹层添加（对齐原版网络 Tab 交互）。 */
class NetworkBrowserActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, NetworkBrowserActivity::class.java))
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent {
                val context = androidx.compose.ui.platform.LocalContext.current
                val repo: NetworkRepository = GlobalContext.get().get()
                val connections by repo.connections().collectAsState(initial = emptyList())
                val scope = rememberCoroutineScope()

                var current by remember { mutableStateOf<NetworkConnectionEntity?>(null) }
                var currentPath by remember { mutableStateOf("/") }
                var files by remember { mutableStateOf<List<NetworkFile>>(emptyList()) }
                var showForm by remember { mutableStateOf(false) }
                var loading by remember { mutableStateOf(false) }
                var status by remember { mutableStateOf("") }

                fun refreshDir(conn: NetworkConnectionEntity, dir: String) {
                    currentPath = dir
                    loading = true
                    scope.launch {
                        val r = repo.list(conn, dir)
                        loading = false
                r.onSuccess { files = it; status = NeoL10n.t(context, "$dir · ${it.size} 项", "$dir · ${it.size} items") }
                    .onFailure { files = emptyList(); status = NeoL10n.t(context, "加载失败: ${it.message}", "Load failed: ${it.message}") }
                    }
                }

                BackHandler(enabled = current != null || showForm) {
                    when {
                        showForm -> showForm = false
                        else -> {
                            val parent = currentPath.trimEnd('/').substringBeforeLast('/', "/").ifBlank { "/" }
                            if (parent != currentPath && parent.length >= current?.path?.length.orDefault()) {
                                current?.let { refreshDir(it, parent) }
                            } else {
                                current = null
                                files = emptyList()
                                status = ""
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (current != null) {
                                IconButton(onClick = {
                                    current = null
                                    files = emptyList()
                                    status = ""
                                }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                    current?.name ?: L("本地网络", "Local network"),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeoColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (current != null) {
                                    Text(currentPath, fontSize = 13.sp, color = NeoColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Button(
                                onClick = { showForm = true },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeoColors.navSelected, contentColor = NeoColors.textDark)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                    Text(L("添加", "Add"))
                            }
                        }

                        if (status.isNotBlank()) {
                            Text(status, fontSize = 13.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                        }

                        if (current == null) {
                            if (connections.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier.size(104.dp).clip(RoundedCornerShape(28.dp)).background(NeoColors.badge),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Dns, contentDescription = null, tint = NeoColors.iconTint, modifier = Modifier.size(46.dp))
                                    }
                                    Spacer(Modifier.height(20.dp))
                    Text(L("未添加网络连接", "No network connections"), fontSize = 23.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
                                    Spacer(Modifier.height(8.dp))
                    Text(L("添加 SMB、FTP 或 WebDAV 连接以浏览网络文件", "Add an SMB, FTP or WebDAV connection to browse network files"), fontSize = 15.sp, color = NeoColors.textSecondary)
                                    Spacer(Modifier.height(18.dp))
                                    OutlinedButton(onClick = { showForm = true }, shape = RoundedCornerShape(16.dp)) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                    Text(L("添加", "Add"))
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(connections, key = { it.id }) { conn ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                val init = if (conn.protocol == "SMB" && conn.path.isBlank()) "/" else conn.path.ifBlank { "/" }
                                                refreshDir(conn, init)
                                                current = conn
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            colors = CardDefaults.cardColors(containerColor = NeoColors.card)
                                        ) {
                                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(NeoColors.tile),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Filled.Dns, contentDescription = null, tint = NeoColors.logo)
                                                }
                                                Spacer(Modifier.width(14.dp))
                                                Column(Modifier.weight(1f)) {
                                                    Text(conn.name, fontSize = 18.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        "${conn.protocol} · ${conn.host}:${conn.port}${conn.path}",
                                                        fontSize = 13.sp, color = NeoColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = { scope.launch { repo.delete(conn) } },
                                                    shape = RoundedCornerShape(14.dp)
                ) { Text(L("删", "Del"), fontSize = 13.sp) }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val conn = current!!
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (loading) {
            item { Text(L("正在加载目录…", "Loading directory…"), fontSize = 14.sp, color = NeoColors.textSecondary) }
                                }
                                items(files, key = { it.path }) { f ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (f.isDirectory) {
                                                    val next = if (conn.protocol == "SMB") f.path else if (currentPath.trimEnd('/') == "") "/${f.name}" else "${currentPath.trimEnd('/')}/${f.name}"
                                                    refreshDir(conn, next)
                                                } else {
                                                    val urls = files.filterNot { it.isDirectory }.map { com.example.alistmpv.domain.network.NetworkStreamResolver.streamUrlForFile(repo, conn, it) }
                                                    val startIdx = files.filterNot { it.isDirectory }.indexOfFirst { it.path == f.path }.coerceAtLeast(0)
                                                    PlayerActivity.startPlaylist(this@NetworkBrowserActivity, ArrayList(urls), startIdx)
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (f.isDirectory) Icons.Filled.Folder else Icons.Filled.Movie,
                                            contentDescription = if (f.isDirectory) "Folder" else "File",
                                            tint = if (f.isDirectory) NeoColors.folder else NeoColors.title,
                                            modifier = Modifier.size(42.dp)
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(f.name, fontSize = 17.sp, color = NeoColors.textDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            if (!f.isDirectory) {
                                                Text(formatNetworkSize(f.size), fontSize = 13.sp, color = NeoColors.textSecondary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showForm) {
                        Dialog(onDismissRequest = { showForm = false }) {
                            NewConnectionDialog(
                                onSave = { entity ->
                                    scope.launch {
                                        repo.save(entity)
                                        showForm = false
                    status = NeoL10n.t(context, "已保存连接: ${entity.name}", "Connection saved: ${entity.name}")
                                    }
                                },
                                onDismiss = { showForm = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Int?.orDefault(): Int = this ?: 1

private fun formatNetworkSize(size: Long): String = when {
    size <= 0L -> ""
    size >= 1024L * 1024L * 1024L -> "%.1f GB".format(size / (1024.0 * 1024.0 * 1024.0))
    size >= 1024L * 1024L -> "%.1f MB".format(size / (1024.0 * 1024.0))
    size >= 1024L -> "%.1f KB".format(size / 1024.0)
    else -> "$size B"
}

@Composable
private fun NewConnectionDialog(onSave: (NetworkConnectionEntity) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("") }
    var path by remember { mutableStateOf("/") }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(NetworkProtocol.WEBDAV) }
    var anonymous by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = NeoColors.bg)
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(L("添加网络连接", "Add network connection"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NetworkProtocol.entries.forEach { p ->
                    val sel = protocol == p
                    Button(
                        onClick = { protocol = p },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sel) NeoColors.title else NeoColors.tonal,
                            contentColor = if (sel) Color.White else NeoColors.textDark
                        )
                    ) { Text(p.name, fontSize = 13.sp) }
                }
            }
                OutlinedTextField(name, { name = it }, label = { Text(L("名称", "Name")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(host, { host = it }, label = { Text(L("主机", "Host")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(portText, { portText = it }, label = { Text(L("端口（留空默认 ${protocol.defaultPort}）", "Port (default ${protocol.defaultPort})")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(path, { path = it }, label = { Text(L("路径", "Path")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(user, { user = it }, label = { Text(L("用户名", "Username")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text(L("密码", "Password")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L("匿名访问", "Anonymous access"), modifier = Modifier.weight(1f))
                Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(L("取消", "Cancel")) }
                Button(
                    onClick = {
                        onSave(
                            NetworkConnectionEntity(
                                name = name.ifBlank { host },
                                protocol = protocol.name,
                                host = host,
                                port = portText.toIntOrNull() ?: 0,
                                path = path,
                                username = user,
                                password = password,
                                isAnonymous = anonymous
                            )
                        )
                    },
                    enabled = host.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = NeoColors.title)
                ) { Text(L("保存", "Save")) }
            }
        }
    }
}
