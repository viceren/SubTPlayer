package com.example.alistmpv.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.database.NetworkConnectionDao
import com.example.alistmpv.domain.network.NetworkFile
import com.example.alistmpv.domain.network.NetworkRepository
import com.example.alistmpv.domain.network.NetworkStreamResolver
import com.example.alistmpv.player.MPVView
import com.example.alistmpv.prefs.AudioPreferences
import com.example.alistmpv.prefs.SubtitlePreferences
import com.example.alistmpv.repository.ai.RealtimeSubtitle
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import java.util.Locale

private val PlayerDialogBg = Color(0xFF1E1E24)
private val PlayerDialogAccent = Color(0xFFBCCAFB)

@Composable
private fun DialogHeader(title: String, countText: String? = null, onClose: () -> Unit, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (countText != null) {
            Spacer(Modifier.width(10.dp))
            Text(countText, color = Color(0xFF9A9CA6), fontSize = 14.sp)
        }
        Spacer(Modifier.weight(1f))
        actions()
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Color.White)
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ActionChip(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2A2A33))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = PlayerDialogAccent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TrackRow(label: String, selected: Boolean, badge: String? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF2A3A66) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (badge != null) {
            Text(
                badge,
                color = PlayerDialogAccent,
                fontSize = 12.sp,
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF2A2A33)).padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = PlayerDialogAccent, modifier = Modifier.size(20.dp))
    }
}

private fun trackLabel(t: MPVView.TrackInfo): String = buildString {
    append("#${t.id}")
    val desc = listOf(t.lang, t.title, t.codec).firstOrNull { it.isNotBlank() } ?: ""
    if (desc.isNotBlank()) append(": $desc")
}

/** 字幕弹窗（对齐原版：标题计数 + 字幕设置/字幕延迟图标 + 四动作 + 关闭字幕 + 外部/内嵌分区）。 */
@Composable
fun PlayerSubtitleDialog(
    tracks: List<MPVView.TrackInfo>,
    realtimeMode: String = "off",
    realtimeTarget: String = "中文",
    onSelect: (MPVView.TrackInfo) -> Unit,
    onDisable: () -> Unit,
    onAddExternal: () -> Unit,
    onNetwork: () -> Unit,
    onOnline: () -> Unit,
    onTranslate: () -> Unit,
    onOpenStyle: () -> Unit,
    onOpenDelay: () -> Unit,
    onCycleRealtime: () -> Unit = {},
    onCycleTarget: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val subs = tracks.filter { it.type == "sub" }
    val external = subs.filter { it.external }
    val embedded = subs.filter { !it.external }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            DialogHeader("字幕", "${subs.size} 条字幕", onClose = onDismiss) {
                HeaderIcon(Icons.Filled.FormatSize, "字幕设置") { onOpenStyle() }
                HeaderIcon(Icons.Filled.Schedule, "字幕延迟") { onOpenDelay() }
            }
        },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionChip(Icons.Filled.Add, "添加外挂字幕", Modifier.weight(1f)) { onAddExternal() }
                    ActionChip(Icons.Filled.Cloud, "网络字幕", Modifier.weight(1f)) { onNetwork() }
                    ActionChip(Icons.Filled.Search, "在线字幕", Modifier.weight(1f)) { onOnline() }
                    ActionChip(Icons.Filled.Translate, "翻译字幕", Modifier.weight(1f)) { onTranslate() }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val mode = RealtimeSubtitle.modeOf(realtimeMode)
                    val modeLabel = when (mode) {
                        RealtimeSubtitle.Mode.OFF -> "关闭"
                        RealtimeSubtitle.Mode.TRANSLATION -> "译文"
                        RealtimeSubtitle.Mode.BILINGUAL -> "双语"
                    }
                    ActionChip(Icons.Filled.Translate, "实时字幕：$modeLabel", Modifier.weight(1f)) { onCycleRealtime() }
                    if (mode != RealtimeSubtitle.Mode.OFF) {
                        ActionChip(Icons.Filled.Language, "目标：$realtimeTarget", Modifier.weight(1f)) { onCycleTarget() }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onDisable() }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("关闭字幕", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (subs.none { it.selected }) Icon(Icons.Filled.Check, contentDescription = null, tint = PlayerDialogAccent, modifier = Modifier.size(20.dp))
                }
                if (external.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("外部字幕", color = Color(0xFF9A9CA6), fontSize = 13.sp)
                    external.forEach { t ->
                        TrackRow(trackLabel(t), t.selected, badge = if (t.selected) "主字幕" else null) { onSelect(t) }
                    }
                }
                if (embedded.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("内嵌字幕", color = Color(0xFF9A9CA6), fontSize = 13.sp)
                    embedded.forEach { t ->
                        TrackRow(trackLabel(t), t.selected, badge = if (t.selected) "主字幕" else null) { onSelect(t) }
                    }
                }
                if (subs.isEmpty()) {
                    Text("暂无可用字幕", color = Color(0xFF9A9CA6), fontSize = 14.sp, modifier = Modifier.padding(vertical = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

/** 音轨弹窗（对齐原版：均衡器/延迟图标 + 添加外挂音轨/网络音频 + 内嵌音轨 + 声道模式）。 */
@Composable
fun PlayerAudioDialog(
    tracks: List<MPVView.TrackInfo>,
    channelMode: String,
    onSelect: (MPVView.TrackInfo) -> Unit,
    onAddExternal: () -> Unit,
    onNetwork: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDelay: () -> Unit,
    onChannelMode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val audios = tracks.filter { it.type == "audio" }
    val channelModes = listOf("自动", "自动（安全）", "单声道", "立体声", "反向立体声")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            DialogHeader("音轨", "${audios.size} 条音轨", onClose = onDismiss) {
                HeaderIcon(Icons.Filled.Equalizer, "音频均衡器") { onOpenEqualizer() }
                HeaderIcon(Icons.Filled.Schedule, "音频延迟") { onOpenDelay() }
            }
        },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionChip(Icons.Filled.Add, "添加外挂音轨", Modifier.weight(1f)) { onAddExternal() }
                    ActionChip(Icons.Filled.Cloud, "网络音频", Modifier.weight(1f)) { onNetwork() }
                }
                Spacer(Modifier.height(8.dp))
                Text("内嵌音轨", color = Color(0xFF9A9CA6), fontSize = 13.sp)
                if (audios.isEmpty()) {
                    Text("暂无可用音轨", color = Color(0xFF9A9CA6), fontSize = 14.sp, modifier = Modifier.padding(vertical = 12.dp))
                }
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    items(audios, key = { it.id }) { t ->
                        TrackRow(trackLabel(t), t.selected) { onSelect(t) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("声道", color = Color(0xFF9A9CA6), fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    channelModes.forEach { mode ->
                        val selected = channelMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF2A3A66) else Color(0xFF2A2A33))
                                .clickable { onChannelMode(mode) }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(mode, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

/** 网络文件选择（网络字幕/网络音频）：选连接 → 浏览目录 → 点文件回 URL。 */
@Composable
fun NetworkFilePickerDialog(
    title: String,
    extensions: Set<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dao: NetworkConnectionDao = GlobalContext.get().get()
    val repo: NetworkRepository = GlobalContext.get().get()
    val connections by dao.all().collectAsState(initial = emptyList())
    var connId by remember { mutableStateOf<Long?>(null) }
    var path by remember { mutableStateOf("") }
    var files by remember { mutableStateOf<List<NetworkFile>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(connId, path) {
        val conn = connections.firstOrNull { it.id == connId } ?: return@LaunchedEffect
        loading = true
        status = "加载中…"
        val result = withContext(Dispatchers.IO) { repo.list(conn, path.ifBlank { null }) }
        loading = false
        result.onSuccess {
            files = it
            status = ""
        }.onFailure { status = "加载失败：${it.message}" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            DialogHeader(title, onClose = onDismiss)
        },
        text = {
            Column {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = PlayerDialogAccent)
                if (status.isNotBlank()) Text(status, color = Color(0xFF9A9CA6), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                val conn = connections.firstOrNull { it.id == connId }
                if (conn == null) {
                    if (connections.isEmpty()) {
                        Text("没有已配置的网络连接", color = Color(0xFF9A9CA6), fontSize = 15.sp, modifier = Modifier.padding(vertical = 16.dp))
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(connections, key = { it.id }) { c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                        connId = c.id
                                        path = ""
                                    }.padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = PlayerDialogAccent, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.name, color = Color.White, fontSize = 16.sp)
                                        Text("${c.protocol} · ${c.host}:${c.port}", color = Color(0xFF9A9CA6), fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text("/$path", color = Color(0xFF9A9CA6), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                        items(files, key = { it.path }) { f ->
                            val ext = f.name.substringAfterLast('.', "").lowercase()
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                    if (f.isDirectory) {
                                        path = when {
                                            conn.protocol == "SMB" -> f.path
                                            path.isBlank() -> f.name
                                            else -> "${path.trimEnd('/')}/${f.name}"
                                        }
                                    } else if (ext in extensions) {
                                        val url = NetworkStreamResolver.streamUrlForFile(repo, conn, f)
                                        onPick(url)
                                    }
                                }.padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (f.isDirectory) Icons.Filled.Folder else Icons.Filled.Subtitles,
                                    contentDescription = null,
                                    tint = if (f.isDirectory) PlayerDialogAccent else Color(0xFF9A9CA6),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(f.name, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

private fun applySubtitleProps(
    fontSize: Int, borderSize: Int, shadowOffset: Int, font: String,
    color: Long, borderColor: Long, backColor: Long,
    forceStyle: Boolean, scaleByWindow: Boolean, fusion: Boolean, scale: Float, pos: Int
) {
    fun argb(v: Long): String = "#%08X".format(v)
    for (prefix in listOf("sub-", "secondary-sub-")) {
        runCatching { MPVLib.setPropertyString("${prefix}ass-override", if (forceStyle) "force" else "no") }
        runCatching { MPVLib.setPropertyDouble("${prefix}scale", scale.toDouble()) }
        runCatching { MPVLib.setPropertyDouble("${prefix}pos", pos.toDouble()) }
    }
    runCatching { MPVLib.setPropertyDouble("sub-font-size", fontSize.toDouble()) }
    runCatching { MPVLib.setPropertyDouble("sub-border-size", borderSize.toDouble()) }
    runCatching { MPVLib.setPropertyDouble("sub-shadow-offset", shadowOffset.toDouble()) }
    runCatching { MPVLib.setPropertyString("sub-color", argb(color)) }
    runCatching { MPVLib.setPropertyString("sub-border-color", argb(borderColor)) }
    runCatching { MPVLib.setPropertyString("sub-back-color", argb(backColor)) }
    runCatching { MPVLib.setPropertyString("sub-border-style", if (backColor ushr 24 > 0x7FL) "background-box" else "outline-and-shadow") }
    runCatching { MPVLib.setPropertyBoolean("sub-scale-by-window", scaleByWindow) }
    runCatching { MPVLib.setPropertyBoolean("sub-use-margins", !fusion) }
    if (font.isNotBlank()) runCatching { MPVLib.setPropertyString("sub-font", font) }
}

/** 字幕设置（对齐原版：排版/颜色/其他三页签）。 */
@Composable
fun PlayerSubtitleStyleDialog(onDismiss: () -> Unit) {
    val prefs: SubtitlePreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var fontSize by remember { mutableIntStateOf(45) }
    var borderSize by remember { mutableIntStateOf(3) }
    var shadowOffset by remember { mutableIntStateOf(0) }
    var font by remember { mutableStateOf("") }
    var color by remember { mutableLongStateOf(0xFFFFFFFFL) }
    var borderColor by remember { mutableLongStateOf(0xFF000000L) }
    var backColor by remember { mutableLongStateOf(0x00000000L) }
    var forceStyle by remember { mutableStateOf(false) }
    var scaleByWindow by remember { mutableStateOf(true) }
    var fusion by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(1.0f) }
    var pos by remember { mutableIntStateOf(100) }
    var styleMode by remember { mutableStateOf("outline") }
    var loaded by remember { mutableStateOf(false) }

    // 一次性读全部偏好作为初值
    LaunchedEffect(Unit) {
        runCatching {
            fontSize = prefs.fontSize.first()
            borderSize = prefs.borderSize.first()
            shadowOffset = prefs.shadowOffset.first()
            font = prefs.font.first()
            color = prefs.color.first()
            borderColor = prefs.borderColor.first()
            backColor = prefs.backColor.first()
            forceStyle = prefs.forceStyle.first()
            scaleByWindow = prefs.scaleByWindow.first()
            fusion = prefs.subtitleFusion.first()
            scale = prefs.scale.first()
            pos = prefs.pos.first()
            styleMode = prefs.styleMode.first()
            loaded = true
        }
    }

    fun apply() {
        applySubtitleProps(fontSize, borderSize, shadowOffset, font, color, borderColor, backColor, forceStyle, scaleByWindow, fusion, scale, pos)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                listOf("排版", "颜色", "其他").forEachIndexed { i, label ->
                    Text(
                        label,
                        color = if (tab == i) PlayerDialogAccent else Color(0xFF9A9CA6),
                        fontSize = 17.sp,
                        fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { tab = i }.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                HeaderIcon(Icons.Filled.RestartAlt, "重置") {
                    fontSize = 45; borderSize = 3; shadowOffset = 0; font = ""; color = 0xFFFFFFFFL
                    borderColor = 0xFF000000L; backColor = 0x00000000L; forceStyle = false
                    scaleByWindow = true; fusion = false; scale = 1.0f; pos = 100; styleMode = "outline"
                    apply()
                    scope.launch {
                        prefs.setFontSize(45); prefs.setBorderSize(3); prefs.setShadowOffset(0); prefs.setFont("")
                        prefs.setColor(0xFFFFFFFFL); prefs.setBorderColor(0xFF000000L); prefs.setBackColor(0x00000000L)
                        prefs.setForceStyle(false); prefs.setScaleByWindow(true); prefs.setSubtitleFusion(false)
                        prefs.setScale(1.0f); prefs.setPos(100); prefs.setStyleMode("outline")
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Color.White) }
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 460.dp)) {
                Text(
                    "电影双语字幕示例 Subtitle Preview",
                    color = Color((color and 0xFFFFFFFFL).toInt()).copy(alpha = ((color ushr 24) / 255f).coerceIn(0f, 1f)),
                    fontSize = (fontSize / 2).coerceIn(12, 30).sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                )
                when (tab) {
                    0 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("描边与阴影" to "outline", "不透明框" to "box").forEach { (label, mode) ->
                                val selected = styleMode == mode
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) Color(0xFF2A3A66) else Color(0xFF2A2A33))
                                        .clickable {
                                            styleMode = mode
                                            backColor = if (mode == "box") 0xCC000000L else 0x00000000L
                                            apply()
                                            scope.launch { prefs.setStyleMode(mode); prefs.setBackColor(backColor) }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) { Text(label, color = Color.White, fontSize = 14.sp) }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        StyleSliderRow("字体", if (font.isBlank()) "Default" else font) {
                            font = nextFont(font); apply(); scope.launch { prefs.setFont(font) }
                        }
                        StyleSlider("字号", fontSize.toFloat(), 20f..80f, { fontSize = it.toInt(); apply() }, { scope.launch { prefs.setFontSize(it.toInt()) } }, fontSize.toString())
                        StyleSlider("边框粗细", borderSize.toFloat(), 0f..10f, { borderSize = it.toInt(); apply() }, { scope.launch { prefs.setBorderSize(it.toInt()) } }, borderSize.toString())
                        StyleSlider("阴影偏移", shadowOffset.toFloat(), 0f..10f, { shadowOffset = it.toInt(); apply() }, { scope.launch { prefs.setShadowOffset(it.toInt()) } }, shadowOffset.toString())
                    }
                    1 -> {
                        var target by remember { mutableIntStateOf(0) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("文字", "描边", "背景").forEachIndexed { i, label ->
                                val selected = target == i
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) Color(0xFF2A3A66) else Color(0xFF2A2A33))
                                        .clickable { target = i }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) { Text(label, color = Color.White, fontSize = 14.sp) }
                            }
                        }
                        val current = when (target) { 0 -> color; 1 -> borderColor; else -> backColor }
                        val r = ((current shr 16) and 0xFF).toInt()
                        val g = ((current shr 8) and 0xFF).toInt()
                        val b = (current and 0xFF).toInt()
                        val a = ((current shr 24) and 0xFF).toInt()
                        fun update(nr: Int, ng: Int, nb: Int, na: Int) {
                            val v = ((na.toLong() and 0xFF) shl 24) or ((nr.toLong() and 0xFF) shl 16) or ((ng.toLong() and 0xFF) shl 8) or (nb.toLong() and 0xFF)
                            when (target) {
                                0 -> { color = v; scope.launch { prefs.setColor(v) } }
                                1 -> { borderColor = v; scope.launch { prefs.setBorderColor(v) } }
                                else -> { backColor = v; scope.launch { prefs.setBackColor(v) } }
                            }
                            apply()
                        }
                        ColorSlider("红", r) { update(it, g, b, a) }
                        ColorSlider("绿", g) { update(r, it, b, a) }
                        ColorSlider("蓝", b) { update(r, g, it, a) }
                        ColorSlider("透明度", a) { update(r, g, b, it) }
                    }
                    else -> {
                        StyleSwitchRow("覆盖 ASS/SSA 字幕样式", forceStyle) { forceStyle = it; apply(); scope.launch { prefs.setForceStyle(it) } }
                        StyleSwitchRow("按窗口缩放", scaleByWindow, subtitle = "根据窗口大小缩放字幕并使用视频边距") { scaleByWindow = it; apply(); scope.launch { prefs.setScaleByWindow(it) } }
                        StyleSwitchRow("字幕与视频融合", fusion, subtitle = "环境模式下，字幕绘制于视频而非氛围区域") { fusion = it; apply(); scope.launch { prefs.setSubtitleFusion(it) } }
                        StyleSlider("缩放", scale, 0.5f..2.0f, { scale = it; apply() }, { scope.launch { prefs.setScale(it) } }, "%.1fx".format(Locale.US, scale))
                        StyleSlider("位置", pos.toFloat(), 85f..110f, { pos = it.toInt(); apply() }, { scope.launch { prefs.setPos(it.toInt()) } }, "$pos%")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

private fun fontCycles(current: String): List<String> = listOf("", "sans-serif", "serif", "monospace")
private fun nextFont(current: String): String {
    val all = fontCycles(current)
    return all[(all.indexOf(current) + 1).mod(all.size)]
}

@Composable
private fun StyleSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, onPersist: (Float) -> Unit, valueText: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.width(110.dp))
        Slider(
            value = value.coerceIn(range),
            onValueChange = { onChange(it) },
            onValueChangeFinished = { onPersist(value) },
            valueRange = range,
            modifier = Modifier.weight(1f)
        )
        Text(valueText, color = Color(0xFFD0D6E8), fontSize = 14.sp, modifier = Modifier.width(52.dp))
    }
}

@Composable
private fun StyleSliderRow(label: String, valueText: String, subtitle: String = valueText, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.width(110.dp))
        Text(subtitle, color = Color(0xFFD0D6E8), fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ColorSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.width(70.dp))
        Slider(value = value.toFloat(), onValueChange = { onChange(it.toInt()) }, valueRange = 0f..255f, modifier = Modifier.weight(1f))
        Text(value.toString(), color = Color(0xFFD0D6E8), fontSize = 14.sp, modifier = Modifier.width(44.dp))
    }
}

@Composable
private fun StyleSwitchRow(label: String, checked: Boolean, subtitle: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = Color(0xFF9A9CA6), fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF2A3A66)))
    }
}

/** 字幕延迟（含流速微调与点拍校准，对齐原版）。 */
@Composable
fun PlayerSubtitleDelayDialog(
    lastSubChangeWallMs: Long,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit = {}
) {
    val prefs: SubtitlePreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    var delayMs by remember { mutableLongStateOf(0L) }
    var subSpeed by remember { mutableStateOf(1.0f) }
    var samples by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(Unit) {
        delayMs = prefs.delayMs.first()
        subSpeed = prefs.subSpeed.first()
    }
    fun applyDelay() {
        runCatching { MPVLib.setPropertyDouble("sub-delay", delayMs / 1000.0) }
        runCatching { MPVLib.setPropertyDouble("secondary-sub-delay", delayMs / 1000.0) }
    }
    fun applySpeed() {
        runCatching { MPVLib.setPropertyDouble("sub-speed", subSpeed.toDouble()) }
        runCatching { MPVLib.setPropertyDouble("secondary-sub-speed", subSpeed.toDouble()) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("字幕延迟", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                HeaderIcon(Icons.Filled.RestartAlt, "重置") {
                    delayMs = 0L; subSpeed = 1.0f; applyDelay(); applySpeed()
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Color.White) }
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 520.dp)) {
                Text("$delayMs ms", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    when {
                        delayMs == 0L -> "字幕无偏移 · 完美同步"
                        delayMs > 0 -> "字幕延后 ${delayMs} ms"
                        else -> "字幕提前 ${-delayMs} ms"
                    },
                    color = Color(0xFF9A9CA6), fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Slider(
                    value = delayMs.toFloat(),
                    onValueChange = { delayMs = it.toLong(); applyDelay() },
                    valueRange = -2000f..2000f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf(-1000L, -500L, -200L, -100L, -50L, 0L, 50L, 100L, 200L, 500L, 1000L).take(4).forEach { v ->
                        DelayChip(if (v < 0) "${v}ms" else "+${v}ms") { delayMs = (delayMs + v).coerceIn(-2000, 2000); applyDelay() }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-1000L, -500L, -200L, -100L, -50L, 50L, 100L, 200L, 500L, 1000L).drop(4).forEach { v ->
                        DelayChip(if (v < 0) "${v}ms" else "+${v}ms") { delayMs = (delayMs + v).coerceIn(-2000, 2000); applyDelay() }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("字幕流速微调", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text("%.2fx".format(Locale.US, subSpeed), color = Color(0xFFD0D6E8), fontSize = 14.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    listOf(0.96f to "0.96x (25→24)", 1.0f to "1.00x (标准)", 1.04f to "1.04x (24→25)").forEach { (v, label) ->
                        val selected = kotlin.math.abs(subSpeed - v) < 0.001f
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF2A3A66) else Color(0xFF2A2A33))
                                .clickable { subSpeed = v; applySpeed() }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text(label, color = Color.White, fontSize = 13.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    listOf(-0.05f, -0.01f, 0.01f, 0.05f).forEach { d ->
                        DelayChip(if (d < 0) "%.2f".format(Locale.US, d) else "+%.2f".format(Locale.US, d)) {
                            subSpeed = (subSpeed + d).coerceIn(0.5f, 1.5f); applySpeed()
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        scope.launch { prefs.setDelayMs(delayMs); prefs.setSubSpeed(subSpeed) }
                        onToast("已保存为默认字幕延迟 ($delayMs ms)")
                        onDismiss()
                    }) { Text("保存为默认字幕延迟 ($delayMs ms)", color = PlayerDialogAccent, fontSize = 13.sp) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { delayMs = 0L; subSpeed = 1.0f; applyDelay(); applySpeed() }) { Text("重置", color = PlayerDialogAccent) }
                }
                Spacer(Modifier.height(12.dp))
                Text("音画点拍校准助手", color = Color.White, fontSize = 15.sp)
                Text("听到语音或看到字幕时点击，自动测算差值", color = Color(0xFF9A9CA6), fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (lastSubChangeWallMs > 0) {
                        val delta = android.os.SystemClock.uptimeMillis() - lastSubChangeWallMs
                        samples = samples + delta
                    }
                }) { Text("点拍校准（听到语音时点击）") }
                if (samples.isNotEmpty()) {
                    val avg = samples.average().toLong().coerceIn(-2000, 2000)
                    Text("已采样 ${samples.size} 次 · 建议延迟 $avg ms", color = Color(0xFFD0D6E8), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                    TextButton(onClick = { delayMs = avg; applyDelay(); onToast("已应用建议延迟 $avg ms") }) { Text("应用建议延迟", color = PlayerDialogAccent) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

/** 音频延迟（对齐原版：滑杆 + 步进芯片 + 保存为扬声器默认值）。 */
@Composable
fun PlayerAudioDelayDialog(onDismiss: () -> Unit, onToast: (String) -> Unit = {}) {
    val prefs: AudioPreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    var delayMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { delayMs = prefs.delayMs.first() }
    fun applyDelay() {
        runCatching { MPVLib.setPropertyDouble("audio-delay", delayMs / 1000.0) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("音频延迟", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                HeaderIcon(Icons.Filled.RestartAlt, "重置") { delayMs = 0L; applyDelay() }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Color.White) }
            }
        },
        text = {
            Column {
                Text("$delayMs ms", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text(
                    if (delayMs == 0L) "标准无偏移 · 完美同步" else if (delayMs > 0) "音频延后 $delayMs ms" else "音频提前 ${-delayMs} ms",
                    color = Color(0xFF9A9CA6), fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Slider(value = delayMs.toFloat(), onValueChange = { delayMs = it.toLong(); applyDelay() }, valueRange = -1000f..1000f)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-300L, -200L, -150L, -100L, -50L, 0L).forEach { v ->
                        DelayChip("$v ms") { delayMs = v; applyDelay() }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-50L, -10L, 10L, 50L).forEach { v ->
                        DelayChip(if (v < 0) "$v ms" else "+$v ms") { delayMs = (delayMs + v).coerceIn(-1000, 1000); applyDelay() }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        scope.launch { prefs.setDelayMs(delayMs) }
                        onToast("已保存为扬声器默认值 ($delayMs ms)")
                        onDismiss()
                    }) { Text("保存为扬声器默认值 ($delayMs ms)", color = PlayerDialogAccent, fontSize = 13.sp) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { delayMs = 0L; applyDelay() }) { Text("重置", color = PlayerDialogAccent) }
                }
                Spacer(Modifier.height(8.dp))
                Text("音画点拍测定助手", color = Color(0xFF9A9CA6), fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}

@Composable
private fun DelayChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xFF2A2A33)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

/** 更多选项（对齐原版「全部控件」网格）。 */
@Composable
fun MoreOptionsDialog(tools: List<PlayerTool>, onPick: (PlayerTool) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogHeader("全部控件", onClose = onDismiss) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.heightIn(max = 520.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tools, key = { it.id.ifBlank { it.label } }) { tool ->
                    Column(
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFF2A2A33)).clickable { onPick(tool) }.padding(vertical = 14.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val tint = if (tool.active) PlayerDialogAccent else Color.White
                        if (tool.icon != null) {
                            Icon(tool.icon, contentDescription = tool.label, tint = tint, modifier = Modifier.size(30.dp))
                        } else {
                            Text(tool.text.orEmpty(), color = tint, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(tool.label, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = PlayerDialogAccent) }
        },
        containerColor = PlayerDialogBg
    )
}
