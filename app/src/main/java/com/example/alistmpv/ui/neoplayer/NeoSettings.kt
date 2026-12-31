package com.example.alistmpv.ui.neoplayer

import android.app.Activity
import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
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
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.R
import com.example.alistmpv.database.PlaybackStateDao
import com.example.alistmpv.database.RecentPlayedDao
import com.example.alistmpv.dlna.DlnaCastActivity
import com.example.alistmpv.dlna.DlnaReceiverService
import com.example.alistmpv.openlist.AlistService
import com.example.alistmpv.openlist.Openlistlib
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.AppLocaleOptions
import com.example.alistmpv.prefs.DecoderPreferences
import com.example.alistmpv.prefs.PlayerPreferences
import com.example.alistmpv.prefs.SettingsBackup
import com.example.alistmpv.prefs.ThemeMode
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.prefs.settingsDataStore
import com.example.alistmpv.prefs.WebDavSettingsBackup
import com.example.alistmpv.ui.player.MpvCacheCleaner
import com.example.alistmpv.ui.player.MpvConfigStorage
import com.example.alistmpv.ui.player.PlayerToolId
import com.example.alistmpv.util.AppLog
import com.example.alistmpv.util.LogDumper
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
                fontSize = 12.sp,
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
    val scope = rememberCoroutineScope()
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val advanced: AdvancedPreferences = GlobalContext.get().get()
    val autoStartLast by advanced.autoStartLastPlayed.collectAsState(initial = false)
    val luaScriptsEnabled by advanced.enableLuaScripts.collectAsState(initial = true)
    val notificationStyle by advanced.notificationStyle.collectAsState(initial = "media_controls")
    val localeTag by uiPrefs.appLocale.collectAsState(initial = "")
    val expressiveLayout by uiPrefs.expressiveLayout.collectAsState(initial = "default")
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val mpvConfigDir = java.io.File(context.filesDir, "mpv")
    var showInputConfRoot by remember { mutableStateOf(false) }
    var showMpvConfRoot by remember { mutableStateOf(false) }
    var showLuaManager by remember { mutableStateOf(false) }
    var showNotificationStyle by remember { mutableStateOf(false) }
    var showConfigStorage by remember { mutableStateOf(false) }
    var luaVersion by remember { mutableStateOf(0) }
    var inputConfSummary by remember { mutableStateOf(com.example.alistmpv.ui.player.InputConfStore.summary(mpvConfigDir)) }
    var mpvConfSummary by remember { mutableStateOf(com.example.alistmpv.ui.player.MpvConfStore.summary(mpvConfigDir)) }
    var luaSummary by remember { mutableStateOf(com.example.alistmpv.ui.player.LuaScriptStore.summary(mpvConfigDir)) }
    var cacheSummary by remember { mutableStateOf(MpvCacheCleaner.formatSize(MpvCacheCleaner.totalSize(context))) }
    val mpvStorageUri by advanced.mpvConfigStorageUri.collectAsState(initial = "")
    val pickConfigTree = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            scope.launch {
                advanced.setMpvConfigStorageUri(uri.toString())
                val count = withContext(Dispatchers.IO) { MpvConfigStorage.exportToTree(context, uri, mpvConfigDir) }
                onMessage(NeoL10n.t(context, "已选择配置文件夹并导出 $count 个文件", "Folder selected; exported $count files"))
            }
        }
    }
    val exportLogsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val logcat = withContext(Dispatchers.IO) {
                        runCatching {
                            Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "2000")).inputStream
                                .bufferedReader().use { it.readText() }
                        }.getOrDefault("")
                    }
                    val text = LogDumper.collect(AppLog.snapshot(), logcat)
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) }
                        ?: error(NeoL10n.t(context, "无法写入", "Unable to write"))
                    text.lineSequence().count()
                }
                onMessage(result.fold(
                    { NeoL10n.t(context, "已导出 $it 行诊断日志", "Exported $it log lines") },
                    { NeoL10n.t(context, "日志导出失败：${it.message ?: "未知错误"}", "Log export failed: ${it.message ?: "unknown error"}") }
                ))
            }
        }
    }
    fun launchConfigTreePicker() {
        val initial = runCatching {
            if (mpvStorageUri.isBlank()) error("no saved uri")
            val current = android.net.Uri.parse(mpvStorageUri)
            android.provider.DocumentsContract.buildDocumentUriUsingTree(
                current, android.provider.DocumentsContract.getTreeDocumentId(current)
            )
        }.getOrNull() ?: android.net.Uri.parse(
            "content://com.android.externalstorage.documents/document/primary%3ADownload%2FSubTPlayerConfig"
        )
        pickConfigTree.launch(
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
                putExtra("android.provider.extra.INITIAL_URI", initial)
            }
        )
    }
    var showWebDavBackup by remember { mutableStateOf(false) }
    var webDavUrl by remember { mutableStateOf("") }
    var webDavUser by remember { mutableStateOf("") }
    var webDavPass by remember { mutableStateOf("") }
    LaunchedEffect(showWebDavBackup) {
        if (showWebDavBackup) {
            webDavUrl = advanced.webDavBackupUrl.first()
            webDavUser = advanced.webDavBackupUser.first()
            webDavPass = advanced.webDavBackupPass.first()
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = SettingsBackup.encode(SettingsBackup.readFrom(context.settingsDataStore))
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        ?: error(NeoL10n.t(context, "无法写入", "Unable to write"))
                }.isSuccess
                onMessage(if (ok) NeoL10n.t(context, "设置已导出", "Settings exported") else NeoL10n.t(context, "设置导出失败", "Settings export failed"))
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error(NeoL10n.t(context, "无法读取", "Unable to read"))
                    val entries = SettingsBackup.decode(text)
                    SettingsBackup.applyTo(context.settingsDataStore, entries)
                }
                onMessage(result.fold(
                    { NeoL10n.t(context, "已导入 $it 项设置", "Imported $it settings") },
                    { NeoL10n.t(context, "导入失败：${it.message ?: "文件无效"}", "Import failed: ${it.message ?: "invalid file"}") }
                ))
            }
        }
    }
    val luaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "script.lua"
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content == null) {
                onMessage(NeoL10n.t(context, "读取 Lua 脚本失败", "Failed to read Lua script"))
            } else {
                val file = com.example.alistmpv.ui.player.LuaScriptStore.import(mpvConfigDir, name, content)
                if (file != null) {
                    luaSummary = com.example.alistmpv.ui.player.LuaScriptStore.summary(mpvConfigDir)
                    luaVersion++
                    if (mpvStorageUri.isNotBlank()) scope.launch {
                        withContext(Dispatchers.IO) {
                            MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                        }
                    }
                    onMessage(NeoL10n.t(context, "已导入 Lua 脚本：${file.name}", "Lua script imported: ${file.name}"))
                } else {
                    onMessage(NeoL10n.t(context, "导入 Lua 脚本失败", "Failed to import Lua script"))
                }
            }
        }
    }

    val groupPro = stringResource(R.string.settings_group_pro)
    val groupInterface = stringResource(R.string.settings_group_interface)
    val groupPlayback = stringResource(R.string.settings_group_playback)
    val groupAdvanced = stringResource(R.string.settings_group_advanced)
    val languageSubtitle = when (localeTag) {
        "" -> stringResource(R.string.language_follow_system)
        else -> com.example.alistmpv.prefs.AppLocaleOptions.labelFor(localeTag)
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
        SettingsEntry(groupAdvanced, Icons.Filled.Language, stringResource(R.string.settings_dandanplay_title), stringResource(R.string.settings_dandanplay_subtitle)) { onOpen("dandanplay 凭据") },
        SettingsEntry(
            groupAdvanced,
            Icons.Filled.PlayCircle,
            L("自动播放上次视频", "Auto-start last played video"),
            if (autoStartLast) L("已开启：打开应用自动播放最近一次视频", "On: plays the last video when the app opens")
            else L("已关闭：点击开启", "Off: tap to enable")
        ) {
            scope.launch { advanced.setAutoStartLastPlayed(!autoStartLast) }
        },
        SettingsEntry(
            groupAdvanced,
            Icons.Filled.Settings,
            L("通知样式", "Notification style"),
            com.example.alistmpv.ui.player.NotificationStyle.fromPref(notificationStyle).label
        ) { showNotificationStyle = true },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("编辑 mpv.conf", "Edit mpv.conf"), L("MPV 配置（$mpvConfSummary）", "MPV config ($mpvConfSummary)")) { showMpvConfRoot = true },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("编辑 input.conf", "Edit input.conf"), L("自定义按键绑定（$inputConfSummary）", "Custom key bindings ($inputConfSummary)")) { showInputConfRoot = true },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("Lua 脚本", "Lua scripts"), luaSummary) { showLuaManager = true },
        SettingsEntry(
            groupAdvanced,
            Icons.Filled.Settings,
            L("启用 Lua/JS 脚本", "Enable Lua/JS scripts"),
            if (luaScriptsEnabled) L("已开启：加载 config-dir/scripts 下的脚本", "On: loads scripts from config-dir/scripts")
            else L("已关闭：点击开启", "Off: tap to enable")
        ) {
            scope.launch { advanced.setEnableLuaScripts(!luaScriptsEnabled) }
        },
        SettingsEntry(
            groupAdvanced,
            Icons.Filled.Settings,
            L("配置存储位置", "Config storage location"),
            if (mpvStorageUri.isBlank()) L("默认：应用私有 mpv 目录", "Default: app-private mpv folder")
            else L("自定义文件夹：${MpvConfigStorage.folderLabel(android.net.Uri.parse(mpvStorageUri))}", "Custom folder: ${MpvConfigStorage.folderLabel(android.net.Uri.parse(mpvStorageUri))}")
        ) { showConfigStorage = true },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("清除缓存", "Clear cache"), L("mpv / 字体 / 导入字幕缓存（$cacheSummary）", "mpv / fonts / imported subtitle cache ($cacheSummary)")) {
            val freed = MpvCacheCleaner.clearAll(context)
            cacheSummary = MpvCacheCleaner.formatSize(MpvCacheCleaner.totalSize(context))
            onMessage(NeoL10n.t(context, "已清除缓存 ${MpvCacheCleaner.formatSize(freed)}", "Cache cleared: ${MpvCacheCleaner.formatSize(freed)}"))
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("清除播放历史", "Clear playback history"), L("清空播放进度与最近播放记录", "Clear playback progress and recent history")) {
            scope.launch {
                runCatching {
                    GlobalContext.get().get<PlaybackStateDao>().clearAll()
                    GlobalContext.get().get<RecentPlayedDao>().clearAll()
                }.onSuccess { onMessage(NeoL10n.t(context, "播放历史已清除", "Playback history cleared")) }
                    .onFailure { onMessage(NeoL10n.t(context, "清除播放历史失败：${it.message ?: "未知错误"}", "Failed to clear playback history: ${it.message ?: "unknown error"}")) }
            }
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("导出设置", "Export settings"), L("导出全部偏好到 JSON 文件", "Export all preferences to a JSON file")) {
            exportLauncher.launch("subplayer-settings.json")
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("导入设置", "Import settings"), L("从 JSON 文件导入偏好", "Import preferences from a JSON file")) {
            importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Settings, L("WebDAV 备份与恢复", "WebDAV backup & restore"), L("上传或恢复设置 JSON 备份", "Upload or restore a JSON settings backup")) {
            showWebDavBackup = true
        },
        SettingsEntry(groupAdvanced, Icons.Filled.Info, L("导出日志", "Export logs"), L("导出应用日志与最近 logcat 供排查", "Export app logs and recent logcat for diagnostics")) {
            exportLogsLauncher.launch("subplayer-logs.txt")
        }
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
                Icon(Icons.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
            }
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_title), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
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
                    fontSize = 14.sp,
                    color = NeoColors.textSecondary,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
            groups.forEach { group ->
                val groupEntries = visible.filter { it.group == group }
                if (groupEntries.isNotEmpty()) {
                    GroupLabel(group)
                    groupEntries.forEach { e ->
                        SettingItem(e.icon, e.title, e.subtitle, showDivider = expressiveLayout != "minimal", onClick = e.onClick)
                    }
                }
            }
        }
    }
    if (showMpvConfRoot) {
        MpvConfigEditorDialog(
            title = L("编辑 mpv.conf", "Edit mpv.conf"),
            filePath = com.example.alistmpv.ui.player.MpvConfStore.fileFor(mpvConfigDir).absolutePath,
            initialContent = com.example.alistmpv.ui.player.MpvConfStore.read(mpvConfigDir)
                .ifBlank { com.example.alistmpv.ui.player.MpvConfStore.TEMPLATE },
            onDismiss = { showMpvConfRoot = false },
            onSave = { content ->
                val ok = com.example.alistmpv.ui.player.MpvConfStore.save(mpvConfigDir, content)
                if (ok) mpvConfSummary = com.example.alistmpv.ui.player.MpvConfStore.summary(mpvConfigDir)
                if (ok && mpvStorageUri.isNotBlank()) scope.launch {
                    withContext(Dispatchers.IO) {
                        MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                    }
                }
                ok
            },
            onMessage = onMessage
        )
    }
    if (showInputConfRoot) {
        MpvConfigEditorDialog(
            title = L("编辑 input.conf", "Edit input.conf"),
            filePath = com.example.alistmpv.ui.player.InputConfStore.fileFor(mpvConfigDir).absolutePath,
            initialContent = com.example.alistmpv.ui.player.InputConfStore.read(mpvConfigDir)
                .ifBlank { com.example.alistmpv.ui.player.InputConfStore.TEMPLATE },
            onDismiss = { showInputConfRoot = false },
            onSave = { content ->
                val ok = com.example.alistmpv.ui.player.InputConfStore.save(mpvConfigDir, content)
                if (ok) inputConfSummary = com.example.alistmpv.ui.player.InputConfStore.summary(mpvConfigDir)
                if (ok && mpvStorageUri.isNotBlank()) scope.launch {
                    withContext(Dispatchers.IO) {
                        MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                    }
                }
                ok
            },
            onMessage = onMessage
        )
    }
    if (showLuaManager) {
        val scripts = remember(luaVersion, showLuaManager) {
            com.example.alistmpv.ui.player.LuaScriptStore.list(mpvConfigDir)
        }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showLuaManager = false },
            title = { Text(L("Lua 脚本", "Lua scripts"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        L("脚本目录：${com.example.alistmpv.ui.player.LuaScriptStore.dirFor(mpvConfigDir).absolutePath}，下次打开播放器生效。", "Script folder: ${com.example.alistmpv.ui.player.LuaScriptStore.dirFor(mpvConfigDir).absolutePath}; takes effect next time the player opens."),
                        fontSize = 11.sp,
                        color = NeoColors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    if (scripts.isEmpty()) {
                        Text(L("尚未添加 Lua 脚本", "No Lua scripts added"), fontSize = 13.sp, color = NeoColors.textSecondary)
                    } else {
                        scripts.forEach { script ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    script.name,
                                    fontSize = 13.sp,
                                    color = NeoColors.textDark,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                OutlinedButton(onClick = {
                                    if (com.example.alistmpv.ui.player.LuaScriptStore.delete(mpvConfigDir, script)) {
                                        luaSummary = com.example.alistmpv.ui.player.LuaScriptStore.summary(mpvConfigDir)
                                        luaVersion++
                                        if (mpvStorageUri.isNotBlank()) scope.launch {
                                            withContext(Dispatchers.IO) {
                                                MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                                            }
                                        }
                                        onMessage(NeoL10n.t(context, "已删除 ${script.name}", "Deleted ${script.name}"))
                                    } else {
                                        onMessage(NeoL10n.t(context, "删除 Lua 脚本失败", "Failed to delete Lua script"))
                                    }
                                }) { Text(L("删除", "Delete"), fontSize = 12.sp) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { luaLauncher.launch(arrayOf("*/*")) }) { Text(L("导入 Lua 脚本", "Import Lua script")) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLuaManager = false }) { Text(L("关闭", "Close")) }
            }
        )
    }
    if (showWebDavBackup) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showWebDavBackup = false },
            title = { Text(L("WebDAV 备份与恢复", "WebDAV backup & restore"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        L("填写指向备份 JSON 文件的 WebDAV URL（支持 Basic Auth）。上传会覆盖该文件；下载后会立即恢复全部 DataStore 偏好。", "Enter a WebDAV URL pointing to the backup JSON file (Basic Auth supported). Upload overwrites the file; download restores all DataStore preferences immediately."),
                        fontSize = 11.sp,
                        color = NeoColors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        webDavUrl,
                        { webDavUrl = it },
                        label = { Text("WebDAV URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        webDavUser,
                        { webDavUser = it },
                        label = { Text(L("用户名（可选）", "Username (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        webDavPass,
                        { webDavPass = it },
                        label = { Text(L("密码（可选）", "Password (optional)")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            scope.launch {
                                val url = webDavUrl.trim()
                                val user = webDavUser.trim()
                                val pass = webDavPass
                                advanced.setWebDavBackupConfig(url, user, pass)
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val json = SettingsBackup.encode(SettingsBackup.readFrom(context.settingsDataStore))
                                        WebDavSettingsBackup.upload(url, user, pass, json).getOrThrow()
                                    }
                                }
                                onMessage(res.fold(
                                    { NeoL10n.t(context, "设置备份已上传到 WebDAV", "Settings backup uploaded to WebDAV") },
                                    { NeoL10n.t(context, "WebDAV 上传失败：${it.message ?: "未知错误"}", "WebDAV upload failed: ${it.message ?: "unknown error"}") }
                                ))
                            }
                        }) { Text(L("上传备份", "Upload backup")) }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val url = webDavUrl.trim()
                                val user = webDavUser.trim()
                                val pass = webDavPass
                                advanced.setWebDavBackupConfig(url, user, pass)
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val json = WebDavSettingsBackup.download(url, user, pass).getOrThrow()
                                        val entries = SettingsBackup.decode(json)
                                        SettingsBackup.applyTo(context.settingsDataStore, entries)
                                    }
                                }
                                onMessage(res.fold(
                                    { NeoL10n.t(context, "已从 WebDAV 恢复 $it 项设置", "Restored $it settings from WebDAV") },
                                    { NeoL10n.t(context, "WebDAV 恢复失败：${it.message ?: "未知错误"}", "WebDAV restore failed: ${it.message ?: "unknown error"}") }
                                ))
                            }
                        }) { Text(L("下载并恢复", "Download & restore")) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        advanced.setWebDavBackupConfig(webDavUrl.trim(), webDavUser.trim(), webDavPass)
                        onMessage(NeoL10n.t(context, "WebDAV 备份配置已保存", "WebDAV backup settings saved"))
                    }
                }) { Text(L("保存配置", "Save settings")) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showWebDavBackup = false }) { Text(L("关闭", "Close")) }
            }
        )
    }
    if (showConfigStorage) {
        val label = if (mpvStorageUri.isBlank()) L("应用私有目录（默认）", "App-private folder (default)") else MpvConfigStorage.folderLabel(android.net.Uri.parse(mpvStorageUri))
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showConfigStorage = false },
            title = { Text(L("配置存储位置", "Config storage location"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(L("当前：$label", "Current: $label"), fontSize = 13.sp, color = NeoColors.textDark)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        L("mpv 运行时使用应用私有 configDir；每次打开播放器前会从所选文件夹导入 mpv.conf / input.conf / scripts，保存配置或手动导出时写回该文件夹。", "mpv uses the app-private configDir at runtime; before opening the player it imports mpv.conf / input.conf / scripts from the selected folder and writes back on save or manual export."),
                        fontSize = 11.sp,
                        color = NeoColors.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { launchConfigTreePicker() }, modifier = Modifier.fillMaxWidth()) {
                        Text(L("选择配置文件夹", "Choose config folder"))
                    }
                    if (mpvStorageUri.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                scope.launch {
                                    val n = withContext(Dispatchers.IO) {
                                        MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                                    }
                                    onMessage(NeoL10n.t(context, "已导出 $n 个文件", "Exported $n files"))
                                }
                            }) { Text(L("导出当前配置", "Export current config")) }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val n = withContext(Dispatchers.IO) {
                                        MpvConfigStorage.importFromTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                                    }
                                    inputConfSummary = com.example.alistmpv.ui.player.InputConfStore.summary(mpvConfigDir)
                                    mpvConfSummary = com.example.alistmpv.ui.player.MpvConfStore.summary(mpvConfigDir)
                                    luaSummary = com.example.alistmpv.ui.player.LuaScriptStore.summary(mpvConfigDir)
                                    onMessage(NeoL10n.t(context, "已从文件夹恢复 $n 个文件", "Restored $n files from folder"))
                                }
                            }) { Text(L("从文件夹恢复", "Restore from folder")) }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            scope.launch {
                                advanced.setMpvConfigStorageUri("")
                                onMessage(NeoL10n.t(context, "已恢复默认配置位置", "Default config location restored"))
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(L("使用默认位置", "Use default location")) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showConfigStorage = false }) { Text(L("关闭", "Close")) }
            }
        )
    }
    if (showNotificationStyle) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNotificationStyle = false },
            title = { Text(L("通知样式", "Notification style"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    com.example.alistmpv.ui.player.NotificationStyle.entries.forEach { opt ->
                        val selected = com.example.alistmpv.ui.player.NotificationStyle.fromPref(notificationStyle) == opt
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (selected) NeoColors.navSelected else Color.Transparent)
                                .clickable {
                                    scope.launch { advanced.setNotificationStyle(opt.pref) }
                                    showNotificationStyle = false
                                    onMessage(NeoL10n.t(context, "通知样式已设为 ${opt.label}（下次播放生效）", "Notification style set to ${opt.label} (applies on next playback)"))
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(opt.label, fontSize = 14.sp, color = NeoColors.textDark, modifier = Modifier.weight(1f))
                            if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = NeoColors.title)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showNotificationStyle = false }) { Text(L("取消", "Cancel")) }
            }
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = NeoColors.title,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 4.dp)
    )
}

@Composable
private fun SettingItem(icon: ImageVector, title: String, subtitle: String, showDivider: Boolean = true, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(NeoColors.tile),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(1.dp))
                Text(subtitle, fontSize = 12.sp, color = NeoColors.textSecondary)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 54.dp).height(1.dp).background(NeoColors.divider))
        }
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
    val mpvStorageUri by advanced.mpvConfigStorageUri.collectAsState(initial = "")

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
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
            Text(headerText, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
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
                    Text(stringResource(R.string.pro_hero_subtitle), fontSize = 14.sp, color = NeoColors.textDark)
                    listOf(
                        R.string.pro_benefit_1, R.string.pro_benefit_2, R.string.pro_benefit_3,
                        R.string.pro_benefit_4, R.string.pro_benefit_5
                    ).forEach { res ->
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("✓", fontSize = 14.sp, color = NeoColors.title, modifier = Modifier.width(28.dp))
                            Text(stringResource(res), fontSize = 14.sp, color = NeoColors.textDark)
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
                    com.example.alistmpv.prefs.AppLocaleOptions.ALL.forEach { option ->
                        val (value, label) = option.tag to option.label
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    uiPrefs.setAppLocale(value)
                                    onMessage(
                                        if (option.translated) context.getString(R.string.language_applied)
                                        else NeoL10n.t(context, "$label：界面语言已切换，完整译文待补充", "$label: UI language switched; full translation pending")
                                    )
                                    (context as? Activity)?.window?.decorView?.post {
                                        (context as? Activity)?.recreate()
                                    }
                                }
                            }.padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label,
                                fontSize = 15.sp,
                                color = if (tag == value) NeoColors.title else NeoColors.textDark,
                                fontWeight = if (tag == value) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (tag == value) Text("✓", fontSize = 15.sp, color = NeoColors.title)
                            if (!option.translated) {
                                Spacer(Modifier.width(8.dp))
                                Text(L("部分", "Partial"), fontSize = 10.sp, color = NeoColors.textSecondary)
                            }
                        }
                    }
                }
                "播放器布局" -> PlayerLayoutEditor()
                "手势" -> {
                    val seekOn by uiPrefs.gestureSeek.collectAsState(initial = true)
                    val vertOn by uiPrefs.gestureVertical.collectAsState(initial = true)
                    val dblOn by uiPrefs.gestureDoubleTap.collectAsState(initial = true)
                    val lpOn by uiPrefs.gestureLongPress.collectAsState(initial = true)
                    val sensitivity by uiPrefs.seekSensitivity.collectAsState(initial = 16)
                    val showBar by uiPrefs.showSeekBarOnSwipe.collectAsState(initial = true)
                    val negBri by uiPrefs.allowNegativeBrightness.collectAsState(initial = false)
                    val swapped by uiPrefs.swapVolumeBrightness.collectAsState(initial = false)
                    val sliderWidth by uiPrefs.sliderWidthDp.collectAsState(initial = 15)
                    SectionLabel(L("滑动与调节", "Swipe & adjust"))
                    SwitchRow(L("左右滑动以快进/快退", "Swipe horizontally to seek"), L("左右滑动屏幕以向前或向后跳转播放进度", "Swipe left or right to jump playback position"), seekOn) { scope.launch { uiPrefs.setGestureSeek(it) } }
                    ActionRow(L("左右滑动灵敏度", "Horizontal swipe sensitivity"), L("当前: $sensitivity/100 (${if (sensitivity < 34) "低" else if (sensitivity < 67) "中" else "高"})", "Current: $sensitivity/100 (${if (sensitivity < 34) "Low" else if (sensitivity < 67) "Medium" else "High"})")) {
                        scope.launch { uiPrefs.setSeekSensitivity(if (sensitivity >= 100) 1 else sensitivity + 8) }
                    }
                    SwitchRow(L("滑动快进/快退时显示进度条", "Show seek bar while swiping"), L("在左右滑动快进或快退时自动弹出进度条", "Show the progress bar while swiping to seek"), showBar) { scope.launch { uiPrefs.setShowSeekBarOnSwipe(it) } }
                    SectionLabel(L("亮度手势", "Brightness gesture"))
                    SwitchRow(L("允许负亮度", "Allow negative brightness"), L("垂直下滑时允许低于屏幕最低亮度，通过压暗画面进一步降低观影亮度", "Allow dimming below minimum brightness by swiping down"), negBri) { scope.launch { uiPrefs.setAllowNegativeBrightness(it) } }
                    SectionLabel(L("音量手势", "Volume gesture"))
                    SwitchRow(L("交换音量与亮度滑块", "Swap volume and brightness sliders"), L("左右半屏对调", "Swap left and right halves"), swapped) { scope.launch { uiPrefs.setSwapVolumeBrightness(it) } }
                    ActionRow(L("音量与亮度滑块宽度", "Volume/brightness slider width"), "${sliderWidth}dp") {
                        scope.launch { uiPrefs.setSliderWidthDp(if (sliderWidth >= 40) 8 else sliderWidth + 3) }
                    }
                    SectionLabel(L("其他手势（复刻版）", "Other gestures (replica)"))
                    SwitchRow(L("亮度 / 音量滑动", "Brightness / volume swipe"), L("左半屏调亮度，右半屏调音量", "Left half adjusts brightness, right half adjusts volume"), vertOn) { scope.launch { uiPrefs.setGestureVertical(it) } }
                    SwitchRow(L("双击（中间）播放/暂停", "Double-tap center to play/pause"), L("双击画面中间切换暂停状态", "Double-tap the center to toggle pause"), dblOn) { scope.launch { uiPrefs.setGestureDoubleTap(it) } }
                    val dblSeek by uiPrefs.doubleTapSeek.collectAsState(initial = true)
                    SwitchRow(L("双击（左）快退 / 双击（右）快进", "Double-tap left to rewind / right to forward"), L("双击左右侧按自定义快进时长跳转", "Double-tap sides to seek by the custom step"), dblSeek) { scope.launch { uiPrefs.setDoubleTapSeek(it) } }
                    val centerSingle by uiPrefs.centerSingleTapPlayPause.collectAsState(initial = false)
                    SwitchRow(L("中间区域使用单击手势", "Single-tap center gesture"), L("将中间区域的播放/暂停由双击改为单击", "Use single tap instead of double tap for center play/pause"), centerSingle) { scope.launch { uiPrefs.setCenterSingleTapPlayPause(it) } }
                    SwitchRow(L("长按 2x 倍速", "Long-press 2x speed"), L("按住画面临时以设定倍速播放", "Hold the screen to play temporarily at the configured speed"), lpOn) { scope.launch { uiPrefs.setGestureLongPress(it) } }
                    SectionLabel(L("长按与倍速", "Long-press & speed"))
                    val lpSpeed by uiPrefs.longPressSpeedPct.collectAsState(initial = 200)
                    ActionRow(L("按住时多倍速", "Long-press speed"), "%.2fx".format(lpSpeed / 100f)) {
                        val options = listOf(150, 200, 250, 300, 400)
                        val next = options[(options.indexOf(lpSpeed).coerceAtLeast(0) + 1).mod(options.size)]
                        scope.launch { uiPrefs.setLongPressSpeedPct(next) }
                    }
                    SectionLabel(L("缩放与其他手势", "Zoom & other gestures"))
                    val pinchOn by uiPrefs.pinchZoomEnabled.collectAsState(initial = true)
                    SwitchRow(L("双指缩放", "Pinch to zoom"), L("面板内允许手势，双指捏合缩放画面", "Allow pinch-to-zoom gestures on the video"), pinchOn) { scope.launch { uiPrefs.setPinchZoomEnabled(it) } }
                    SectionLabel(L("自定义按键绑定", "Custom key bindings"))
                    val mpvConfigDir = java.io.File(context.filesDir, "mpv")
                    var inputConfSummary by remember { mutableStateOf(com.example.alistmpv.ui.player.InputConfStore.summary(mpvConfigDir)) }
                    var showInputConfEditor by remember { mutableStateOf(false) }
                    Text(
                        L("可在 input.conf 中为双击手势绑定自定义动作：左 MBTN_LEFT_DBL / 中 MBTN_MID_DBL / 右 MBTN_RIGHT_DBL；媒体控制：PREV / PLAYPAUSE / NEXT。", "Bind custom actions in input.conf for double-taps: left MBTN_LEFT_DBL / center MBTN_MID_DBL / right MBTN_RIGHT_DBL; media keys: PREV / PLAYPAUSE / NEXT."),
                        fontSize = 12.sp,
                        color = NeoColors.textSecondary
                    )
                    ActionRow(L("编辑 input.conf", "Edit input.conf"), inputConfSummary) { showInputConfEditor = true }
                    if (showInputConfEditor) {
                        MpvConfigEditorDialog(
                            title = L("编辑 input.conf", "Edit input.conf"),
                            filePath = com.example.alistmpv.ui.player.InputConfStore.fileFor(mpvConfigDir).absolutePath,
                            initialContent = com.example.alistmpv.ui.player.InputConfStore.read(mpvConfigDir)
                                .ifBlank { com.example.alistmpv.ui.player.InputConfStore.TEMPLATE },
                            onDismiss = { showInputConfEditor = false },
                            onSave = { content ->
                                val ok = com.example.alistmpv.ui.player.InputConfStore.save(mpvConfigDir, content)
                                if (ok) inputConfSummary = com.example.alistmpv.ui.player.InputConfStore.summary(mpvConfigDir)
                                if (ok && mpvStorageUri.isNotBlank()) scope.launch {
                                    withContext(Dispatchers.IO) {
                                        MpvConfigStorage.exportToTree(context, android.net.Uri.parse(mpvStorageUri), mpvConfigDir)
                                    }
                                }
                                ok
                            },
                            onMessage = onMessage
                        )
                    }
                }
                "外观" -> {
                    val theme by advanced.theme.collectAsState(initial = ThemeMode.SYSTEM)
                    val tls by advanced.tlsVerify.collectAsState(initial = true)
                    val verbose by advanced.verboseLogging.collectAsState(initial = false)
                    val wallpaper by uiPrefs.wallpaper.collectAsState(initial = "default")
                    val amoled by uiPrefs.amoledBlack.collectAsState(initial = false)
                    val uiScale by uiPrefs.uiScalePercent.collectAsState(initial = 100)
                    val themeSeed by uiPrefs.themeSeed.collectAsState(initial = "lavender")
                    val expressive by uiPrefs.expressiveLayout.collectAsState(initial = "default")
                    val iconVariant by uiPrefs.appIconVariant.collectAsState(initial = "default")
                    var showIconPicker by remember { mutableStateOf(false) }
                    val seedOptions = listOf(
                        "dynamic" to L("动态（系统）", "Dynamic (system)"),
                        "lavender" to L("淡紫", "Lavender"),
                        "ocean" to L("海洋蓝", "Ocean blue"),
                        "mint" to L("薄荷绿", "Mint"),
                        "peach" to L("暖橙", "Warm orange")
                    )
                    SectionLabel(L("主题", "Theme"))
                    ActionRow(L("深色模式", "Dark mode"), when (theme) {
                        ThemeMode.SYSTEM -> L("跟随系统", "Follow system")
                        ThemeMode.LIGHT -> L("浅色", "Light")
                        ThemeMode.DARK -> L("深色", "Dark")
                    }) {
                        scope.launch {
                            advanced.setTheme(when (theme) {
                                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.SYSTEM
                            })
                        }
                    }
                    ActionRow(L("应用主题", "App theme"), L("当前：${seedOptions.firstOrNull { it.first == themeSeed }?.second ?: themeSeed}", "Current: ${seedOptions.firstOrNull { it.first == themeSeed }?.second ?: themeSeed}")) {
                        val idx = seedOptions.indexOfFirst { it.first == themeSeed }
                        val next = seedOptions[(idx + 1).mod(seedOptions.size)].first
                        scope.launch { uiPrefs.setThemeSeed(next) }
                    }
                    ActionRow(L("应用图标", "App icon"), L("当前：${AppIconManager.labelOf(iconVariant)}", "Current: ${AppIconManager.labelOf(iconVariant)}")) { showIconPicker = true }
                    SwitchRow(L("AMOLED 纯黑模式", "AMOLED pure black"), L("在深色主题中使用纯黑背景", "Use pure black background in dark theme"), amoled) { scope.launch { uiPrefs.setAmoledBlack(it) } }
                    ActionRow(L("表现力布局风格", "Expressive layout style"), if (expressive == "minimal") L("当前：极简纯平", "Current: minimal flat") else L("当前：默认", "Current: default")) {
                        scope.launch { uiPrefs.setExpressiveLayout(if (expressive == "minimal") "default" else "minimal") }
                    }
                    ActionRow(L("应用界面缩放", "UI scale"), L("调整主界面卡片、列表与文字的显示比例（$uiScale%）", "Adjust scale of cards, lists and text ($uiScale%)")) {
                        scope.launch { uiPrefs.setUiScalePercent(if (uiScale >= 125) 80 else uiScale + 5) }
                    }
                    SectionLabel(L("壁纸", "Wallpaper"))
                    ActionRow(L("壁纸", "Wallpaper"), if (wallpaper == "default") L("无", "None") else wallpaper) { onOpenWallpaper() }
                    SectionLabel(L("文件浏览器", "File browser"))
                    SwitchRow(L("TLS 校验", "TLS verification"), if (tls) L("开启", "On") else L("关闭", "Off"), tls) { scope.launch { advanced.setTlsVerify(it) } }
                    SwitchRow(L("详细日志", "Verbose logging"), "msg-level=all=v", verbose) { scope.launch { advanced.setVerboseLogging(it) } }

                    if (showIconPicker) {
                        val iconColors = mapOf(
                            "default" to Color(0xFFBCCAFB),
                            "ocean" to Color(0xFF42A5F5),
                            "mint" to Color(0xFF66BB6A),
                            "peach" to Color(0xFFFFAB91),
                            "dark" to Color(0xFF37474F)
                        )
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showIconPicker = false },
                            title = { Text(L("应用图标", "App icon"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
                            text = {
                                Column {
                                    AppIconManager.variants.forEach { variant ->
                                        val selected = variant == iconVariant
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (selected) NeoColors.navSelected else Color.Transparent)
                                                .clickable {
                                                    AppIconManager.applyVariant(context, variant)
                                                    scope.launch { uiPrefs.setAppIconVariant(variant) }
                                                    showIconPicker = false
                                                    onMessage(NeoL10n.t(context, "应用图标已切换为 ${AppIconManager.labelOf(variant)}", "App icon changed to ${AppIconManager.labelOf(variant)}"))
                                                }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp))
                                                    .background(iconColors[variant] ?: NeoColors.tile),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.PlayCircle,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Text(
                                                AppIconManager.labelOf(variant),
                                                fontSize = 14.sp,
                                                color = NeoColors.textDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) Text("✓", fontSize = 14.sp, color = NeoColors.title)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = { showIconPicker = false }) {
                                    Text(L("取消", "Cancel"), color = NeoColors.title)
                                }
                            },
                            containerColor = NeoColors.bg
                        )
                    }
                }
                "媒体库" -> {
                    val dlnaOn by advanced.enableDlnaReceiver.collectAsState(initial = false)
                    ActionRow(L("弹幕服务器", "Danmaku servers"), L("服务器管理 / 样式 / 本地导入", "Server management / styles / local import")) {
                        com.example.alistmpv.ui.danmu.DanmakuManagerActivity.start(context)
                    }
                    ActionRow(L("在线字幕", "Online subtitles"), L("4 个在线字幕源", "4 online subtitle sources")) {
                        com.example.alistmpv.ui.subtitle.SubtitleSearchActivity.start(context)
                    }
                    ActionRow(L("AI 字幕与翻译", "AI subtitles & translation"), L("语音转字幕 / 文本翻译", "Speech-to-text / text translation")) {
                        com.example.alistmpv.ui.ai.AiSubtitleActivity.start(context)
                    }
                    ActionRow(L("下载管理", "Downloads"), L("HTTP 分片 / HLS", "HTTP chunks / HLS")) {
                        com.example.alistmpv.ui.download.DownloadActivity.start(context)
                    }
                    SwitchRow(L("DLNA 接收端", "DLNA receiver"), L("局域网投屏接收（端口 45123）", "LAN casting receiver (port 45123)"), dlnaOn) { v ->
                        scope.launch {
                            advanced.setEnableDlnaReceiver(v)
                            if (v) DlnaReceiverService.start(context) else DlnaReceiverService.stop(context)
                        }
                    }
                    ActionRow(L("DLNA 投屏发送", "DLNA casting"), L("搜索 MediaRenderer 并投屏", "Search MediaRenderer and cast")) { DlnaCastActivity.start(context) }
                }
                "播放器" -> {
                    val vo by decoderPrefs.vo.collectAsState(initial = "gpu")
                    val hwdec by decoderPrefs.hwdec.collectAsState(initial = "mediacodec")
                    val orientation by uiPrefs.playerOrientation.collectAsState(initial = "跟随视频")
                    val saveProgress by uiPrefs.saveProgressOnExit.collectAsState(initial = true)
                    val resumeHint by uiPrefs.showResumeFromStartHint.collectAsState(initial = true)
                    val closeOnEnd by uiPrefs.closeOnPlaybackEnd.collectAsState(initial = false)
                    val autoNext by uiPrefs.autoPlayNext.collectAsState(initial = true)
                    val prevNext by uiPrefs.enablePrevNextNav.collectAsState(initial = true)
                    val rememberBri by uiPrefs.rememberBrightness.collectAsState(initial = true)
                    val autoPip by uiPrefs.autoPip.collectAsState(initial = false)
                    val showSeekTime by uiPrefs.showSeekTime.collectAsState(initial = true)
                    val showTimeSwipe by uiPrefs.showTimeOnHorizontalSwipe.collectAsState(initial = true)
                    val hrSeek by uiPrefs.useHrSeek.collectAsState(initial = true)
                    val seekStep by uiPrefs.seekStepSeconds.collectAsState(initial = 90)
                    val cacheEnabled by uiPrefs.enableCacheConfig.collectAsState(initial = false)
                    val defaultCache by uiPrefs.useDefaultCachePolicy.collectAsState(initial = true)
                    val skipIntro by uiPrefs.skipIntroSeconds.collectAsState(initial = 0)
                    val skipOutro by uiPrefs.skipOutroSeconds.collectAsState(initial = 0)
                    val controlSize by uiPrefs.playerControlSize.collectAsState(initial = 100)
                    val hdrOn by advanced.enableHdrToys.collectAsState(initial = false)
                    val anime4kOn by advanced.enableAnime4k.collectAsState(initial = false)
                    val frcOn by advanced.enableFrc.collectAsState(initial = false)

                    SectionLabel(L("通用", "General"))
                    NeoSettingRow(Icons.Filled.ScreenRotation, L("方向", "Orientation"), when (orientation) {
                        "跟随视频" -> L("跟随视频", "Follow video")
                        "横屏" -> L("横屏", "Landscape")
                        "竖屏" -> L("竖屏", "Portrait")
                        else -> L("自动", "Auto")
                    }, onClick = {
                        val next = when (orientation) {
                            "跟随视频" -> "横屏"
                            "横屏" -> "竖屏"
                            "竖屏" -> "自动"
                            else -> "跟随视频"
                        }
                        scope.launch { uiPrefs.setPlayerOrientation(next) }
                    })
                    NeoSettingRow(Icons.Filled.History, L("退出时保存进度", "Save progress on exit"), L("退出播放器时记录当前播放位置", "Record playback position when exiting the player"),
                        checked = saveProgress) { scope.launch { uiPrefs.setSaveProgressOnExit(it) } }
                    NeoSettingRow(Icons.Filled.Refresh, L("续播时显示从头播放提示", "Show resume-from-start hint"), L("自动续播历史进度时，短暂显示「从头播放」快捷胶囊", "Briefly show a play-from-start chip when resuming"),
                        checked = resumeHint) { scope.launch { uiPrefs.setShowResumeFromStartHint(it) } }
                    NeoSettingRow(Icons.Filled.ExitToApp, L("播放结束后关闭", "Close on playback end"), L("播放结束后直接退出播放器", "Exit the player when playback ends"),
                        checked = closeOnEnd) { scope.launch { uiPrefs.setCloseOnPlaybackEnd(it) } }
                    val exitPrompt by uiPrefs.exitPlaybackPrompt.collectAsState(initial = false)
                    NeoSettingRow(Icons.Filled.HelpOutline, L("退出播放提示", "Exit playback prompt"), L("单次点击返回键直接退出", "Exit immediately on single back press"),
                        checked = exitPrompt) { scope.launch { uiPrefs.setExitPlaybackPrompt(it) } }
                    NeoSettingRow(Icons.Filled.PlayArrow, L("自动播放下一个视频", "Auto-play next video"), L("当前视频结束后自动播放下一个视频", "Play the next video when the current one ends"),
                        checked = autoNext) { scope.launch { uiPrefs.setAutoPlayNext(it) } }
                    NeoSettingRow(Icons.Filled.SkipNext, L("启用上一个/下一个导航", "Enable prev/next navigation"), L("为文件夹中的所有视频显示上一个/下一个按钮", "Show previous/next buttons for videos in a folder"),
                        checked = prevNext) { scope.launch { uiPrefs.setEnablePrevNextNav(it) } }
                    NeoSettingRow(Icons.Filled.Palette, L("记住显示亮度", "Remember screen brightness"), L("记住上次播放时的屏幕亮度", "Remember the last screen brightness"),
                        checked = rememberBri) { scope.launch { uiPrefs.setRememberBrightness(it) } }
                    NeoSettingRow(Icons.Filled.GridView, L("自动画中画", "Auto picture-in-picture"), L("按下主页或返回键时自动进入画中画模式", "Enter picture-in-picture when Home or Back is pressed"),
                        checked = autoPip) { scope.launch { uiPrefs.setAutoPip(it) } }
                    NeoSettingRow(Icons.Filled.VideoLibrary, L("画中画模式", "Picture-in-picture mode"), if (autoPip) L("自动", "Auto") else L("手动", "Manual")) {
                        scope.launch { uiPrefs.setAutoPip(!autoPip) }
                    }
                    val keepScreenPaused by uiPrefs.keepScreenOnWhilePaused.collectAsState(initial = false)
                    val autoUnlock by uiPrefs.autoPlayAfterUnlock.collectAsState(initial = false)
                    NeoSettingRow(Icons.Filled.WbSunny, L("暂停时保持屏幕常亮", "Keep screen on while paused"), L("视频暂停时屏幕可自动熄屏", "Allow the screen to turn off while paused"),
                        checked = keepScreenPaused) { scope.launch { uiPrefs.setKeepScreenOnWhilePaused(it) } }
                    NeoSettingRow(Icons.Filled.LockOpen, L("解锁后自动播放", "Auto-play after unlock"), L("解锁后保持暂停状态", "Stay paused after unlock"),
                        checked = autoUnlock) { scope.launch { uiPrefs.setAutoPlayAfterUnlock(it) } }

                    SectionLabel(L("显示", "Display"))
                    val statusBarMode by uiPrefs.statusInfoBarMode.collectAsState(initial = "无")
                    val badgesOn by uiPrefs.mediaInfoBadges.collectAsState(initial = true)
                    val panelOpacity by uiPrefs.panelOpacityPercent.collectAsState(initial = 100)
                    val showStatusBar by uiPrefs.showSystemStatusBar.collectAsState(initial = false)
                    val showNavBar by uiPrefs.showNavBarWithControls.collectAsState(initial = false)
                    val safeArea by uiPrefs.safeAreaWindow.collectAsState(initial = false)
                    ActionRow(L("常驻状态信息条", "Persistent status bar"), when (statusBarMode) {
                        "精简" -> L("精简", "Compact")
                        "详细" -> L("详细", "Detailed")
                        else -> L("无（隐藏）", "None (hidden)")
                    }) {
                        scope.launch {
                            uiPrefs.setStatusInfoBarMode(
                                when (statusBarMode) {
                                    "无" -> "精简"
                                    "精简" -> "详细"
                                    else -> "无"
                                }
                            )
                        }
                    }
                    SwitchRow(L("媒体信息徽章", "Media info badges"), L("已开启 · 配置显示位置与外部徽章包", "On · configure position and external badge packs"), badgesOn) { scope.launch { uiPrefs.setMediaInfoBadges(it) } }
                    ActionRow(L("面板不透明度", "Panel opacity"), "$panelOpacity%") {
                        val options = listOf(50, 65, 70, 85, 100)
                        val next = options[(options.indexOf(panelOpacity).coerceAtLeast(0) + 1).mod(options.size)]
                        scope.launch { uiPrefs.setPanelOpacityPercent(next) }
                    }
                    SwitchRow(L("显示系统状态栏", "Show system status bar"), L("在沉浸播放时保留系统状态栏", "Keep the system status bar during immersive playback"), showStatusBar) { scope.launch { uiPrefs.setShowSystemStatusBar(it) } }
                    SwitchRow(L("显示带控件的导航栏", "Show navigation bar with controls"), L("控件显示时同时显示系统导航栏", "Show the system navigation bar while controls are visible"), showNavBar) { scope.launch { uiPrefs.setShowNavBarWithControls(it) } }
                    SwitchRow(L("安全区域窗口", "Safe-area window"), L("将播放器控件和统计信息内嵌至摄像头挖孔周围", "Inset player controls and stats around the camera cutout"), safeArea) { scope.launch { uiPrefs.setSafeAreaWindow(it) } }

                    SectionLabel(L("控制与寻道", "Controls & seeking"))
                    SwitchRow(L("显示快进/快退时间", "Show seek time"), L("拖动时显示目标时间", "Show target time while dragging"), showSeekTime) { scope.launch { uiPrefs.setShowSeekTime(it) } }
                    SwitchRow(L("水平滑动时显示时间", "Show time on horizontal swipe"), L("滑动寻道时显示进度时间", "Show progress time while swiping to seek"), showTimeSwipe) { scope.launch { uiPrefs.setShowTimeOnHorizontalSwipe(it) } }
                    SwitchRow(L("使用精确搜索", "Use exact seek"), "hr-seek", hrSeek) { scope.launch { uiPrefs.setUseHrSeek(it) } }
                    ActionRow(L("自定义快进时长", "Custom seek step"), L("单次向前跳过的时长 ($seekStep s)", "Seconds skipped per forward seek ($seekStep s)")) {
                        scope.launch { uiPrefs.setSeekStepSeconds(if (seekStep >= 300) 10 else seekStep + 10) }
                    }
                    val dblRipple by uiPrefs.doubleTapRipple.collectAsState(initial = true)
                    SwitchRow(L("双击快进/快退显示涟漪", "Show double-tap ripple"), L("双击左右侧快进/快退时显示反馈", "Show feedback on double-tap seek"), dblRipple) { scope.launch { uiPrefs.setDoubleTapRipple(it) } }
                    SectionLabel(L("缓存", "Cache"))
                    SwitchRow(L("启用缓存配置", "Enable cache configuration"), L("使用 demuxer 缓存", "Use demuxer cache"), cacheEnabled) { scope.launch { uiPrefs.setEnableCacheConfig(it) } }
                    SwitchRow(L("使用默认缓存策略", "Use default cache policy"), if (defaultCache) L("默认", "Default") else L("自定义", "Custom"), defaultCache) { scope.launch { uiPrefs.setUseDefaultCachePolicy(it) } }
                    SectionLabel(L("片头片尾设置", "Intro & outro"))
                    ActionRow(L("跳过片头", "Skip intro"), L("当前：$skipIntro 秒", "Current: $skipIntro s")) {
                        scope.launch { uiPrefs.setSkipIntroSeconds(if (skipIntro >= 60) 0 else skipIntro + 5) }
                    }
                    ActionRow(L("跳过片尾", "Skip outro"), L("当前：$skipOutro 秒", "Current: $skipOutro s")) {
                        scope.launch { uiPrefs.setSkipOutroSeconds(if (skipOutro >= 60) 0 else skipOutro + 5) }
                    }
                    ActionRow(L("播放器控件大小", "Player control size"), L("$controlSize%（75%–150%）", "$controlSize% (75%–150%)")) {
                        scope.launch { uiPrefs.setPlayerControlSize(if (controlSize >= 150) 75 else controlSize + 25) }
                    }
                    SectionLabel(L("解码与画质（复刻版）", "Decoding & quality (replica)"))
                    ActionRow(L("视频输出 vo", "Video output vo"), vo) {
                        val next = when (vo) {
                            "gpu" -> "gpu-next"
                            "gpu-next" -> "mediacodec_embed"
                            else -> "gpu"
                        }
                        scope.launch { decoderPrefs.setVo(next) }
                    }
                    ActionRow(L("硬解 hwdec", "Hardware decoding hwdec"), hwdec) {
                        scope.launch {
                            val next = when (hwdec) {
                                "mediacodec" -> "mediacodec-copy"
                                "mediacodec-copy" -> "no"
                                else -> "mediacodec"
                            }
                            decoderPrefs.setHwdec(next)
                        }
                    }
                    SwitchRow("HDR Toys", L("HDR 色调映射 shader", "HDR tone-mapping shaders"), hdrOn) { scope.launch { advanced.setEnableHdrToys(it) } }
                    val a4kMode by uiPrefs.anime4kMode.collectAsState(initial = "B_PLUS")
                    val a4kQuality by uiPrefs.anime4kQuality.collectAsState(initial = "BALANCED")
                    val hdrtTone by uiPrefs.hdrtTone.collectAsState(initial = "BT2390")
                    val hdrtGamut by uiPrefs.hdrtGamut.collectAsState(initial = "JEDYPOD")
                    if (hdrOn) {
                        val toneNow = com.example.alistmpv.domain.hdr.HdrToysManager.resolveTone(hdrtTone)
                        val gamutNow = com.example.alistmpv.domain.hdr.HdrToysManager.resolveGamut(hdrtGamut)
                        ActionRow(L("HDR 色调映射", "HDR tone mapping"), toneNow.name) {
                            val entries = com.example.alistmpv.domain.hdr.HdrToysManager.supportedTones()
                            val next = entries[(entries.indexOf(toneNow) + 1) % entries.size]
                            scope.launch { uiPrefs.setHdrtTone(next.name) }
                        }
                        ActionRow(L("HDR 色域映射", "HDR gamut mapping"), gamutNow.name) {
                            val entries = com.example.alistmpv.domain.hdr.HdrToysManager.supportedGamuts()
                            val next = entries[(entries.indexOf(gamutNow) + 1) % entries.size]
                            scope.launch { uiPrefs.setHdrtGamut(next.name) }
                        }
                    }
                    SwitchRow("Anime4K", L("动画超分 shader", "Anime upscaling shaders"), anime4kOn) { scope.launch { advanced.setEnableAnime4k(it) } }
                    if (anime4kOn) {
                        ActionRow(L("Anime4K 模式", "Anime4K mode"), com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.entries
                            .firstOrNull { it.name == a4kMode }?.label ?: a4kMode) {
                            val entries = com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.entries
                            val next = entries[(entries.indexOfFirst { it.name == a4kMode } + 1) % entries.size]
                            scope.launch { uiPrefs.setAnime4kMode(next.name) }
                        }
                        ActionRow(L("Anime4K 画质", "Anime4K quality"), com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.entries
                            .firstOrNull { it.name == a4kQuality }?.label ?: a4kQuality) {
                            val entries = com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.entries
                            val next = entries[(entries.indexOfFirst { it.name == a4kQuality } + 1) % entries.size]
                            scope.launch { uiPrefs.setAnime4kQuality(next.name) }
                        }
                    }
                    SwitchRow(
                        L("FRC 运动补帧", "FRC frame interpolation"),
                        if (live.alist.mpv.ui.player.frc.FrcNativeBridge.isAvailable) L("libmpvex_frc 已加载", "libmpvex_frc loaded") else L("libmpvex_frc 不可用（纯源码构建不含）", "libmpvex_frc unavailable (not in source builds)"),
                        frcOn
                    ) { scope.launch { advanced.setEnableFrc(it) } }
                }
                "OpenList" -> {
                    InfoText(L("地址: ${Openlistlib.DEFAULT_ADDRESS}  libgojni: ${if (Openlistlib.isAvailable) "已加载" else "未加载"}", "Address: ${Openlistlib.DEFAULT_ADDRESS}  libgojni: ${if (Openlistlib.isAvailable) "loaded" else "not loaded"}"))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                context.startForegroundService(Intent(context, AlistService::class.java).setAction(AlistService.ACTION_STARTUP))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeoColors.tile, contentColor = NeoColors.textDark)
                        ) { Text(L("启动服务", "Start service")) }
                        OutlinedButton(onClick = {
                            context.startService(Intent(context, AlistService::class.java).setAction(AlistService.ACTION_SHUTDOWN))
                        }) { Text(L("停止服务", "Stop service")) }
                    }
                }
                "DLNA" -> {
                    val dlnaOn by advanced.enableDlnaReceiver.collectAsState(initial = false)
                    InfoText(L("接收端状态: ${DlnaReceiverService.lastStatus}", "Receiver status: ${DlnaReceiverService.lastStatus}"))
                    SwitchRow(L("DLNA 接收端", "DLNA receiver"), L("端口 45123", "Port 45123"), dlnaOn) { v ->
                        scope.launch {
                            advanced.setEnableDlnaReceiver(v)
                            if (v) DlnaReceiverService.start(context) else DlnaReceiverService.stop(context)
                        }
                    }
                    ActionRow(L("打开 DLNA 投屏", "Open DLNA casting"), L("搜索设备并投屏", "Search devices and cast")) { DlnaCastActivity.start(context) }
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
                    InfoText(L("自申请凭据，仅保存在本机 DataStore；也可用 -PdandanplayAppId=... 注入构建。", "Use your own credentials; stored locally in DataStore only. You can also inject them via -PdandanplayAppId=... at build time."))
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
                            onMessage(NeoL10n.t(context, "已保存 dandanplay 凭据", "dandanplay credentials saved"))
                        }
                    }) { Text(L("保存凭据", "Save credentials")) }
                }
                else -> InfoText(L("未实现", "Not implemented"))
            }
        }
    }
}

/** 对齐原版设置行：左侧 26dp 图标 + 缩进文本 + 右侧开关/箭头 + 底部细分隔线。 */
@Composable
private fun NeoSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean? = null,
    onClick: () -> Unit = {},
    onChange: (Boolean) -> Unit = {}
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .clickable { if (checked == null) onClick() else onChange(!checked) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(4.dp))
            Icon(icon, contentDescription = null, tint = NeoColors.title, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(1.dp))
                Text(subtitle, fontSize = 12.sp, color = NeoColors.textSecondary)
            }
            if (checked == null) {
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
            } else {
                Switch(
                    checked = checked,
                    onCheckedChange = onChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = NeoColors.title, checkedThumbColor = Color.White)
                )
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 44.dp).height(1.dp).background(NeoColors.divider))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = NeoColors.title,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp)
    )
}

@Composable
private fun MpvConfigEditorDialog(
    title: String,
    filePath: String,
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf(initialContent) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = NeoColors.title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    L("保存到 $filePath，下次打开播放器生效；清空后保存可恢复默认。", "Saved to $filePath; takes effect next time the player opens. Save empty to restore defaults."),
                    fontSize = 11.sp,
                    color = NeoColors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    draft,
                    { draft = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val ok = onSave(draft)
                onMessage(
                    if (ok) NeoL10n.t(context, "$title 已保存，下次打开播放器生效", "$title saved; takes effect next time the player opens")
                    else NeoL10n.t(context, "$title 保存失败", "$title save failed")
                )
                if (ok) onDismiss()
            }) { Text(L("保存", "Save")) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(L("取消", "Cancel")) }
        }
    )
}

@Composable
private fun InfoText(text: String) {
    Text(text, fontSize = 13.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = NeoColors.textDark)
            if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = NeoColors.textSecondary)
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
            Text(title, fontSize = 15.sp, color = NeoColors.textDark)
            Text(subtitle, fontSize = 12.sp, color = NeoColors.textSecondary)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
    }
}

/** 设置 → 播放器布局：实景布局沙盘 + 分区控件数 + 底部图标工具栏顺序与显隐。 */
@Composable
private fun PlayerLayoutEditor() {
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    val orderPref by uiPrefs.playerToolOrder.collectAsState(initial = emptyList())
    val disabled by uiPrefs.playerToolDisabled.collectAsState(initial = emptySet())
    val controlSize by uiPrefs.playerControlSize.collectAsState(initial = 100)
    val order = orderPref.ifEmpty { PlayerToolId.defaultOrder }
    val enabledCount = order.count { it !in disabled }
    var sandboxOrientation by remember { mutableStateOf("横屏态") }

    Column {
        // 实景布局沙盘
        SectionLabel(L("实景布局沙盘", "Live layout sandbox"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            listOf("横屏态" to L("横屏态", "Landscape"), "竖屏态" to L("竖屏态", "Portrait")).forEach { (label, text) ->
                val sel = sandboxOrientation == label
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) NeoColors.navSelected else NeoColors.badge)
                        .clickable { sandboxOrientation = label }
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) { Text(text, fontSize = 14.sp, color = if (sel) NeoColors.title else NeoColors.textDark) }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (sandboxOrientation == "横屏态") 180.dp else 240.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF20222B))
                .padding(12.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF3A3E4C)))
            Text(
                "NeoPlayer · 1080P UltraHD",
                color = Color(0xFFD8DDF0),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 12.dp, start = 8.dp)
            )
            Text("+$enabledCount", color = Color(0xFF9FB0F0), fontSize = 11.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 8.dp))
            Box(
                modifier = Modifier
                    .align(if (sandboxOrientation == "横屏态") Alignment.BottomCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x66BCCAFB))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(L("底部工具栏 · $enabledCount 项 · ${controlSize}%", "Bottom toolbar · $enabledCount items · ${controlSize}%"), color = Color.White, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(10.dp))

        val zoneCounts = if (sandboxOrientation == "横屏态") {
            listOf(L("右上角控件", "Top-right controls") to 10, L("右下角控件", "Bottom-right controls") to 6, L("左下角控件", "Bottom-left controls") to 8)
        } else {
            listOf(L("竖屏底部控件", "Portrait bottom controls") to 22)
        }
        zoneCounts.forEach { (label, count) ->
            NeoSettingRow(Icons.Filled.GridView, label, L("已配置 $count 项控件", "$count controls configured"), onClick = {})
        }

        SectionLabel(L("控件大小", "Control size"))
        ActionRow(L("播放器控件大小", "Player control size"), L("调整播放器中按钮与控件的显示大小（$controlSize%）", "Adjust display size of player buttons and controls ($controlSize%)")) {
            scope.launch { uiPrefs.setPlayerControlSize(if (controlSize >= 150) 75 else controlSize + 25) }
        }
        Spacer(Modifier.height(8.dp))

        SectionLabel(L("底部工具栏顺序与显隐", "Bottom toolbar order & visibility"))
        InfoText(L("上下箭头调整顺序，右侧开关控制是否显示，共 ${order.size} 项。", "Use arrows to reorder and switches to show/hide; ${order.size} items total."))
        Spacer(Modifier.height(8.dp))
        order.forEachIndexed { index, id ->
            val meta = PlayerToolId.byId(id) ?: return@forEachIndexed
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(meta.label, fontSize = 14.sp, color = NeoColors.textDark)
                    Text(
                        if (id in disabled) L("已隐藏", "Hidden") else L("显示在工具栏", "Shown in toolbar"),
                        fontSize = 11.sp,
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
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = L("上移 ${meta.label}", "Move up ${meta.label}"), tint = NeoColors.title)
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
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = L("下移 ${meta.label}", "Move down ${meta.label}"), tint = NeoColors.title)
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
            Text(L("恢复默认布局", "Restore default layout"), color = NeoColors.title)
        }
    }
}
