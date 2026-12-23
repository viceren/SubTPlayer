package com.example.alistmpv.ui.neoplayer

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.R
import com.example.alistmpv.dlna.DlnaCastActivity
import com.example.alistmpv.dlna.DlnaReceiverService
import com.example.alistmpv.openlist.AlistService
import com.example.alistmpv.openlist.Openlistlib
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.DecoderPreferences
import com.example.alistmpv.prefs.PlayerPreferences
import com.example.alistmpv.prefs.ThemeMode
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.ui.player.PlayerToolId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@Composable
fun NeoSettingsPage(onBack: () -> Unit, onOpenWallpaper: () -> Unit = {}) {
    var sub by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            delay(2200)
            message = ""
        }
    }
    Box(Modifier.fillMaxSize().background(NeoColors.bg)) {
        if (sub == null) {
            SettingsRoot(onBack = onBack, onOpen = { sub = it }, onMessage = { message = it })
        } else {
            SettingsSub(
                title = sub!!,
                onBack = { sub = null },
                onMessage = { message = it },
                onOpenWallpaper = onOpenWallpaper
            )
        }
        if (message.isNotBlank()) {
            Text(
                message,
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 60.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xCC1B1B1F))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

private data class SettingsEntry(
    val group: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit
)

@Composable
private fun SettingsRoot(onBack: () -> Unit, onOpen: (String) -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val localeTag by uiPrefs.appLocale.collectAsState(initial = "")
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val groupPro = stringResource(R.string.settings_group_pro)
    val groupInterface = stringResource(R.string.settings_group_interface)
    val groupPlayback = stringResource(R.string.settings_group_playback)
    val groupAdvanced = stringResource(R.string.settings_group_advanced)
    val languageSubtitle = when (localeTag) {
        "zh-CN" -> stringResource(R.string.language_chinese)
        "en-US" -> "English (US)"
        else -> stringResource(R.string.language_follow_system)
    }

    val entries = listOf(
        SettingsEntry(groupPro, Icons.Filled.Info, stringResource(R.string.settings_pro_title), stringResource(R.string.settings_pro_subtitle)) { onOpen("PRO 版本") },
        SettingsEntry(groupInterface, Icons.Filled.Language, stringResource(R.string.settings_language_title), languageSubtitle) { onOpen("切换语言") },
        SettingsEntry(groupInterface, Icons.Filled.Palette, stringResource(R.string.settings_appearance_title), stringResource(R.string.settings_appearance_subtitle)) { onOpen("外观") },
        SettingsEntry(groupInterface, Icons.Filled.GridView, stringResource(R.string.settings_player_layout_title), stringResource(R.string.settings_player_layout_subtitle)) { onOpen("播放器布局") },
        SettingsEntry(groupInterface, Icons.Filled.LibraryMusic, stringResource(R.string.settings_library_cfg_title), stringResource(R.string.settings_library_cfg_subtitle)) { onOpen("媒体库") },
        SettingsEntry(groupPlayback, Icons.Filled.PlayCircle, stringResource(R.string.settings_player_title), stringResource(R.string.settings_player_subtitle)) { onOpen("播放器") },
        SettingsEntry(groupPlayback, Icons.Filled.Gesture, stringResource(R.string.settings_gestures_title), stringResource(R.string.settings_gestures_subtitle)) { onOpen("手势") },
        SettingsEntry(groupAdvanced, Icons.Filled.Palette, stringResource(R.string.settings_danmaku_title), stringResource(R.string.settings_danmaku_subtitle)) {
            com.example.alistmpv.ui.danmu.DanmakuManagerActivity.start(context)
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Language, stringResource(R.string.settings_online_subtitle_title), stringResource(R.string.settings_online_subtitle_subtitle)) {
            com.example.alistmpv.ui.subtitle.SubtitleSearchActivity.start(context)
        },
        SettingsEntry(groupAdvanced, Icons.Filled.LibraryMusic, stringResource(R.string.settings_ai_title), stringResource(R.string.settings_ai_subtitle)) {
            com.example.alistmpv.ui.ai.AiSubtitleActivity.start(context)
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Download, stringResource(R.string.settings_download_title), stringResource(R.string.settings_download_subtitle)) {
            com.example.alistmpv.ui.download.DownloadActivity.start(context)
        },
        SettingsEntry(groupAdvanced, Icons.Filled.VideoLibrary, stringResource(R.string.settings_mediainfo_title), stringResource(R.string.settings_mediainfo_subtitle)) {
            com.example.alistmpv.ui.mediainfo.MediaInfoActivity.start(context, "")
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, stringResource(R.string.settings_openlist_title), stringResource(R.string.settings_openlist_subtitle)) { onOpen("OpenList") },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, stringResource(R.string.settings_dlna_title), stringResource(R.string.settings_dlna_subtitle)) { onOpen("DLNA") },
        SettingsEntry(groupAdvanced, Icons.Filled.Language, stringResource(R.string.settings_dandanplay_title), stringResource(R.string.settings_dandanplay_subtitle)) { onOpen("dandanplay 凭据") }
    )

    val q = query.trim()
    val visible = if (!searchOpen || q.isEmpty()) entries else entries.filter {
        it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
    }
    val groups = listOf(groupPro, groupInterface, groupPlayback, groupAdvanced)

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = NeoColors.title)
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_title), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) query = ""
            }) {
                Icon(
                    if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = stringResource(R.string.settings_search_hint),
                    tint = NeoColors.iconTint
                )
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 4.dp),
                placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 40.dp)
        ) {
            if (visible.isEmpty()) {
                Text(
                    stringResource(R.string.settings_search_empty),
                    fontSize = 16.sp,
                    color = NeoColors.textSecondary,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
            groups.forEach { group ->
                val groupEntries = visible.filter { it.group == group }
                if (groupEntries.isNotEmpty()) {
                    GroupLabel(group)
                    groupEntries.forEach { e ->
                        SettingItem(e.icon, e.title, e.subtitle, onClick = e.onClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = NeoColors.title,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun SettingItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(NeoColors.tile),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 20.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 13.sp, color = NeoColors.textSecondary)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
        }
        Box(Modifier.fillMaxWidth().padding(start = 72.dp).height(1.dp).background(NeoColors.divider))
    }
}

@Composable
private fun SettingsSub(
    title: String,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    onOpenWallpaper: () -> Unit = {}
) {
    val context = LocalContext.current
    val koin = GlobalContext.get()
    val advanced: AdvancedPreferences = koin.get()
    val decoderPrefs: DecoderPreferences = koin.get()
    val playerPrefs: PlayerPreferences = koin.get()
    val uiPrefs: UiPreferences = koin.get()
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = NeoColors.title)
            }
            Spacer(Modifier.width(6.dp))
            val headerText = when (title) {
                "PRO 版本" -> stringResource(R.string.settings_pro_title)
                "切换语言" -> stringResource(R.string.settings_language_title)
                "播放器布局" -> stringResource(R.string.settings_player_layout_title)
                "手势" -> stringResource(R.string.settings_gestures_title)
                "外观" -> stringResource(R.string.settings_appearance_title)
                "媒体库" -> stringResource(R.string.settings_library_cfg_title)
                "播放器" -> stringResource(R.string.settings_player_title)
                "OpenList" -> stringResource(R.string.settings_openlist_title)
                "DLNA" -> stringResource(R.string.settings_dlna_title)
                "dandanplay 凭据" -> stringResource(R.string.settings_dandanplay_title)
                else -> title
            }
            Text(headerText, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (title) {
                "PRO 版本" -> {
                    Box(
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(NeoColors.logo),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color(0xFFEDE6FF), modifier = Modifier.size(44.dp))
                    }
                    Text(stringResource(R.string.pro_hero_subtitle), fontSize = 17.sp, color = NeoColors.textDark)
                    listOf(
                        R.string.pro_benefit_1, R.string.pro_benefit_2, R.string.pro_benefit_3,
                        R.string.pro_benefit_4, R.string.pro_benefit_5
                    ).forEach { res ->
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✓", fontSize = 17.sp, color = NeoColors.title, modifier = Modifier.width(28.dp))
                            Text(stringResource(res), fontSize = 16.sp, color = NeoColors.textDark)
                        }
                    }
                    InfoText(stringResource(R.string.pro_note))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 14.dp)) {
                        Button(
                            onClick = { onMessage(context.getString(R.string.pro_billing_unavailable)) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeoColors.title, contentColor = Color.White)
                        ) { Text(stringResource(R.string.pro_buy)) }
                        OutlinedButton(
                            onClick = { onMessage(context.getString(R.string.pro_billing_unavailable)) }
                        ) { Text(stringResource(R.string.pro_restore), color = NeoColors.title) }
                    }
                }
                "切换语言" -> {
                    val tag by uiPrefs.appLocale.collectAsState(initial = "")
                    InfoText(stringResource(R.string.language_note))
                    val opts = listOf(
                        "" to stringResource(R.string.language_follow_system),
                        "zh-CN" to stringResource(R.string.language_chinese),
                        "en-US" to "English (US)"
                    )
                    opts.forEach { (value, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    uiPrefs.setAppLocale(value)
                                    onMessage(context.getString(R.string.language_applied))
                                    (context as? Activity)?.window?.decorView?.post {
                                        (context as? Activity)?.recreate()
                                    }
                                }
                            }.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label,
                                fontSize = 18.sp,
                                color = if (tag == value) NeoColors.title else NeoColors.textDark,
                                fontWeight = if (tag == value) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (tag == value) Text("✓", fontSize = 18.sp, color = NeoColors.title)
                        }
                    }
                }
                "播放器布局" -> PlayerLayoutEditor()
                "手势" -> {
                    val seekOn by uiPrefs.gestureSeek.collectAsState(initial = true)
                    val vertOn by uiPrefs.gestureVertical.collectAsState(initial = true)
                    val dblOn by uiPrefs.gestureDoubleTap.collectAsState(initial = true)
                    val lpOn by uiPrefs.gestureLongPress.collectAsState(initial = true)
                    InfoText("播放器画面手势：单击显示/隐藏控件、双击播放/暂停、左右滑动寻道、左半屏上下滑动调亮度、右半屏上下滑动调音量、长按 2 倍速。")
                    SwitchRow("滑动寻道", "左右滑动快进/快退，松手生效", seekOn) { scope.launch { uiPrefs.setGestureSeek(it) } }
                    SwitchRow("亮度 / 音量滑动", "左半屏调亮度，右半屏调音量", vertOn) { scope.launch { uiPrefs.setGestureVertical(it) } }
                    SwitchRow("双击播放/暂停", "双击画面切换暂停状态", dblOn) { scope.launch { uiPrefs.setGestureDoubleTap(it) } }
                    SwitchRow("长按 2x 倍速", "按住画面临时以 2 倍速播放", lpOn) { scope.launch { uiPrefs.setGestureLongPress(it) } }
                }
                "外观" -> {
                    val theme by advanced.theme.collectAsState(initial = ThemeMode.SYSTEM)
                    val tls by advanced.tlsVerify.collectAsState(initial = true)
                    val verbose by advanced.verboseLogging.collectAsState(initial = false)
                    ActionRow("壁纸主题", "预设渐变 / 相册图片") { onOpenWallpaper() }
                    ActionRow("主题", theme.name) {
                        scope.launch {
                            advanced.setTheme(
                                when (theme) {
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                }
                            )
                        }
                    }
                    SwitchRow("TLS 校验", if (tls) "开启" else "关闭", tls) { scope.launch { advanced.setTlsVerify(it) } }
                    SwitchRow("详细日志", "msg-level=all=v", verbose) { scope.launch { advanced.setVerboseLogging(it) } }
                }
                "媒体库" -> {
                    val dlnaOn by advanced.enableDlnaReceiver.collectAsState(initial = false)
                    ActionRow("弹幕服务器", "服务器管理 / 样式 / 本地导入") {
                        com.example.alistmpv.ui.danmu.DanmakuManagerActivity.start(context)
                    }
                    ActionRow("在线字幕", "4 个在线字幕源") {
                        com.example.alistmpv.ui.subtitle.SubtitleSearchActivity.start(context)
                    }
                    ActionRow("AI 字幕与翻译", "语音转字幕 / 文本翻译") {
                        com.example.alistmpv.ui.ai.AiSubtitleActivity.start(context)
                    }
                    ActionRow("下载管理", "HTTP 分片 / HLS") {
                        com.example.alistmpv.ui.download.DownloadActivity.start(context)
                    }
                    SwitchRow("DLNA 接收端", "局域网投屏接收（端口 45123）", dlnaOn) { v ->
                        scope.launch {
                            advanced.setEnableDlnaReceiver(v)
                            if (v) DlnaReceiverService.start(context) else DlnaReceiverService.stop(context)
                        }
                    }
                    ActionRow("DLNA 投屏发送", "搜索 MediaRenderer 并投屏") { DlnaCastActivity.start(context) }
                }
                "播放器" -> {
                    val vo by decoderPrefs.vo.collectAsState(initial = "gpu")
                    val hwdec by decoderPrefs.hwdec.collectAsState(initial = "mediacodec")
                    val cacheEnabled by playerPrefs.cacheEnabled.collectAsState(initial = false)
                    val hrSeek by playerPrefs.hrSeek.collectAsState(initial = true)
                    val hdrOn by advanced.enableHdrToys.collectAsState(initial = false)
                    val anime4kOn by advanced.enableAnime4k.collectAsState(initial = false)
                    val frcOn by advanced.enableFrc.collectAsState(initial = false)
                    ActionRow("视频输出 vo", vo) {
                        scope.launch { decoderPrefs.setVo(if (vo == "gpu") "mediacodec_embed" else "gpu") }
                    }
                    ActionRow("硬解 hwdec", hwdec) {
                        scope.launch {
                            val next = when (hwdec) {
                                "mediacodec" -> "mediacodec-copy"
                                "mediacodec-copy" -> "no"
                                else -> "mediacodec"
                            }
                            decoderPrefs.setHwdec(next)
                        }
                    }
                    SwitchRow("缓存", "demuxer 缓存", cacheEnabled) { scope.launch { playerPrefs.setCacheEnabled(it) } }
                    SwitchRow("精确 seek", "hr-seek", hrSeek) { scope.launch { playerPrefs.setHrSeek(it) } }
                    SwitchRow("HDR Toys", "HDR 色调映射 shader", hdrOn) { scope.launch { advanced.setEnableHdrToys(it) } }
                    SwitchRow("Anime4K", "动画超分 shader（B+ 均衡）", anime4kOn) { scope.launch { advanced.setEnableAnime4k(it) } }
                    SwitchRow(
                        "FRC 运动补帧",
                        if (live.alist.mpv.ui.player.frc.FrcNativeBridge.isAvailable) "libmpvex_frc 已加载" else "libmpvex_frc 未加载",
                        frcOn
                    ) { scope.launch { advanced.setEnableFrc(it) } }
                }
                "OpenList" -> {
                    InfoText("地址: ${Openlistlib.DEFAULT_ADDRESS}  libgojni: ${if (Openlistlib.isAvailable) "已加载" else "未加载"}")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                context.startForegroundService(Intent(context, AlistService::class.java).setAction(AlistService.ACTION_STARTUP))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeoColors.tile, contentColor = NeoColors.textDark)
                        ) { Text("启动服务") }
                        OutlinedButton(onClick = {
                            context.startService(Intent(context, AlistService::class.java).setAction(AlistService.ACTION_SHUTDOWN))
                        }) { Text("停止服务") }
                    }
                }
                "DLNA" -> {
                    val dlnaOn by advanced.enableDlnaReceiver.collectAsState(initial = false)
                    InfoText("接收端状态: ${DlnaReceiverService.lastStatus}")
                    SwitchRow("DLNA 接收端", "端口 45123", dlnaOn) { v ->
                        scope.launch {
                            advanced.setEnableDlnaReceiver(v)
                            if (v) DlnaReceiverService.start(context) else DlnaReceiverService.stop(context)
                        }
                    }
                    ActionRow("打开 DLNA 投屏", "搜索设备并投屏") { DlnaCastActivity.start(context) }
                }
                "dandanplay 凭据" -> {
                    var appId by remember { mutableStateOf("") }
                    var appSecret by remember { mutableStateOf("") }
                    val idFlow by advanced.dandanplayAppId.collectAsState(initial = "")
                    val secFlow by advanced.dandanplayAppSecret.collectAsState(initial = "")
                    LaunchedEffect(idFlow, secFlow) {
                        appId = idFlow
                        appSecret = secFlow
                    }
                    InfoText("自申请凭据，仅保存在本机 DataStore；也可用 -PdandanplayAppId=... 注入构建。")
                    OutlinedTextField(
                        value = appId, onValueChange = { appId = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("dandanplay AppId") }
                    )
                    OutlinedTextField(
                        value = appSecret, onValueChange = { appSecret = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("dandanplay AppSecret") }
                    )
                    Button(onClick = {
                        scope.launch {
                            advanced.setDandanplayCredentials(appId.trim(), appSecret.trim())
                            onMessage("已保存 dandanplay 凭据")
                        }
                    }) { Text("保存凭据") }
                }
                else -> InfoText("未实现")
            }
        }
    }
}

@Composable
private fun InfoText(text: String) {
    Text(text, fontSize = 15.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, color = NeoColors.textDark)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = NeoColors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = NeoColors.title, checkedThumbColor = Color.White)
        )
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp, color = NeoColors.textDark)
            Text(subtitle, fontSize = 13.sp, color = NeoColors.textSecondary)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
    }
}

/** 设置 → 播放器布局：调整底部图标工具栏顺序与显隐（对应原版「自定义播放器按钮布局」）。 */
@Composable
private fun PlayerLayoutEditor() {
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    val orderPref by uiPrefs.playerToolOrder.collectAsState(initial = emptyList())
    val disabled by uiPrefs.playerToolDisabled.collectAsState(initial = emptySet())
    val order = orderPref.ifEmpty { PlayerToolId.defaultOrder }

    Column {
        InfoText("播放器底部工具栏顺序与显隐：上下箭头调整顺序，右侧开关控制是否显示，共 ${order.size} 项。")
        Spacer(Modifier.height(8.dp))
        order.forEachIndexed { index, id ->
            val meta = PlayerToolId.byId(id) ?: return@forEachIndexed
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(meta.label, fontSize = 17.sp, color = NeoColors.textDark)
                    Text(
                        if (id in disabled) "已隐藏" else "显示在工具栏",
                        fontSize = 12.sp,
                        color = NeoColors.textSecondary
                    )
                }
                IconButton(
                    onClick = {
                        if (index > 0) {
                            val next = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                            scope.launch { uiPrefs.setPlayerToolOrder(next) }
                        }
                    },
                    enabled = index > 0
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "上移 ${meta.label}", tint = NeoColors.title)
                }
                IconButton(
                    onClick = {
                        if (index < order.lastIndex) {
                            val next = order.toMutableList().apply { add(index + 1, removeAt(index)) }
                            scope.launch { uiPrefs.setPlayerToolOrder(next) }
                        }
                    },
                    enabled = index < order.lastIndex
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "下移 ${meta.label}", tint = NeoColors.title)
                }
                Switch(
                    checked = id !in disabled,
                    onCheckedChange = { checked ->
                        scope.launch {
                            uiPrefs.setPlayerToolDisabled(if (checked) disabled - id else disabled + id)
                        }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = NeoColors.title, checkedThumbColor = Color.White)
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(NeoColors.divider))
        }
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = { scope.launch { uiPrefs.resetPlayerLayout() } },
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("恢复默认布局", color = NeoColors.title)
        }
    }
}
