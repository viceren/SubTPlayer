package com.example.alistmpv.ui.neoplayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.LibraryMusic as OutlinedLibraryMusic
import androidx.compose.material.icons.outlined.Public as OutlinedPublic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.alistmpv.R
import com.example.alistmpv.database.MusicPlaylistDao
import com.example.alistmpv.database.NetworkConnectionDao
import com.example.alistmpv.database.RecentPlayedDao
import com.example.alistmpv.domain.library.LibraryClient
import com.example.alistmpv.domain.library.FeiniuClient
import com.example.alistmpv.domain.library.LibraryInfo
import com.example.alistmpv.domain.library.LibraryKind
import com.example.alistmpv.domain.library.LibraryMediaItem
import com.example.alistmpv.domain.library.normalizeLibraryBaseUrl
import com.example.alistmpv.domain.library.plexPinLink
import com.example.alistmpv.prefs.LibraryPreferences
import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.prefs.UiPreferences
import com.example.alistmpv.ui.player.PlayerActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext

enum class NeoTab(val labelZh: String, val labelEn: String, val icon: ImageVector) {
    VIDEOS("视频", "Videos", Icons.Filled.Home),
    MUSIC("音乐", "Music", Icons.Outlined.OutlinedLibraryMusic),
    NETWORK("网络", "Network", Icons.Outlined.OutlinedPublic),
    LIBRARY("媒体库", "Library", Icons.Filled.VideoLibrary),
    PROFILE("我的", "Profile", Icons.Filled.Person);

    val label: String get() = AppText.t(labelZh, labelEn)
}

@Composable
fun NeoHomeScreen() {
    val context = LocalContext.current
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    val wallpaper by uiPrefs.wallpaper.collectAsState(initial = "default")
    var tab by remember { mutableStateOf(NeoTab.VIDEOS) }
    var showSettings by remember { mutableStateOf(false) }
    var showWallpaper by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val pickWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            scope.launch { uiPrefs.setWallpaper("uri:$uri") }
            showWallpaper = false
        }
    }

    androidx.activity.compose.BackHandler(enabled = showSettings) { showSettings = false }

    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            kotlinx.coroutines.delay(2500)
            message = ""
        }
    }

    Box(Modifier.fillMaxSize()) {
        NeoWallpaperBackground(wallpaper)
        Scaffold(containerColor = Color.Transparent) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (showSettings) {
                    NeoSettingsPage(
                        onBack = { showSettings = false },
                        onOpenWallpaper = { showWallpaper = true }
                    )
                } else {
                    Row(Modifier.fillMaxSize()) {
                        NeoNavRail(selected = tab, onSelect = { tab = it })
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            when (tab) {
                                NeoTab.VIDEOS -> VideosTab(onOpenSettings = { showSettings = true })
                                NeoTab.MUSIC -> MusicTab(onOpenSettings = { showSettings = true })
                                NeoTab.NETWORK -> NetworkTab(onOpenSettings = { showSettings = true })
                                NeoTab.LIBRARY -> LibraryTab()
                                NeoTab.PROFILE -> ProfileTab(
                                    onOpenSettings = { showSettings = true },
                                    onOpenWallpaper = { showWallpaper = true },
                                    onMessage = { message = it }
                                )
                            }
                        }
                    }
                }
                if (message.isNotBlank()) {
                    Text(
                        text = message,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 110.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xCC1B1B1F))
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
        if (showWallpaper) {
            WallpaperPickerDialog(
                current = wallpaper,
                onPick = { key ->
                    scope.launch { uiPrefs.setWallpaper(key) }
                    showWallpaper = false
                },
                onPickImage = { runCatching { pickWallpaper.launch(arrayOf("image/*")) } },
                onDismiss = { showWallpaper = false }
            )
        }
    }
}

@Composable
fun NeoNavRail(selected: NeoTab, onSelect: (NeoTab) -> Unit) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    Column(
        modifier = Modifier.fillMaxHeight().width(if (narrow) 54.dp else 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(if (narrow) 8.dp else 12.dp))
        Box(
            modifier = Modifier
                .size(if (narrow) 40.dp else 48.dp)
                .clip(CircleShape)
                .background(NeoColors.navSelected)
                .clickable { },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(if (narrow) 25.dp else 30.dp).clip(RoundedCornerShape(8.dp)).background(NeoColors.logo),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.nav_switch_style), tint = Color(0xFFEDE6FF), modifier = Modifier.size(if (narrow) 15.dp else 18.dp))
            }
        }
        Spacer(Modifier.weight(0.29f))
        NeoTab.entries.forEach { t ->
            Box(
                modifier = Modifier
                    .padding(vertical = if (narrow) 6.dp else 8.dp)
                    .size(if (narrow) 44.dp else 56.dp)
                    .clip(CircleShape)
                    .background(if (t == selected) NeoColors.navSelected else Color.Transparent)
                    .clickable { onSelect(t) },
                contentAlignment = Alignment.Center
            ) {
                val tabLabel = when (t) {
                    NeoTab.VIDEOS -> stringResource(R.string.nav_videos)
                    NeoTab.MUSIC -> stringResource(R.string.nav_music)
                    NeoTab.NETWORK -> stringResource(R.string.nav_network)
                    NeoTab.LIBRARY -> stringResource(R.string.nav_library)
                    NeoTab.PROFILE -> stringResource(R.string.nav_profile)
                }
                Icon(
                    t.icon,
                    contentDescription = tabLabel,
                    tint = if (t == selected) Color(0xFF1B2A5B) else NeoColors.iconTint,
                    modifier = Modifier.size(if (narrow) 22.dp else 26.dp)
                )
            }
        }
        Spacer(Modifier.weight(0.43f))
    }
}

@Composable
fun NeoTitle(title: String, modifier: Modifier = Modifier, dropdown: Boolean = false, titleSize: androidx.compose.ui.unit.TextUnit = 28.sp) {
    // 窄屏（<400dp，如折叠外屏 360dp）标题上限 24sp，避免顶栏放不下；标题过长时省略而不是挤压图标
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val maxSize = when {
        widthDp < 340 -> 18.sp
        widthDp < 400 -> 22.sp
        else -> titleSize
    }
    val effectiveSize = if (titleSize.value > maxSize.value) maxSize else titleSize
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            fontSize = effectiveSize,
            fontWeight = FontWeight.Bold,
            color = NeoColors.title,
            letterSpacing = (-0.4).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (dropdown) {
            Spacer(Modifier.width(if (widthDp < 340) 2.dp else 6.dp))
            Text("▾", fontSize = if (widthDp < 340) 13.sp else 18.sp, color = NeoColors.title, softWrap = false)
        }
    }
}

@Composable
fun NeoTopIcon(icon: ImageVector, desc: String, onClick: () -> Unit = {}) {
    // 窄屏（<400dp，如折叠外屏 360dp）收紧按钮尺寸，避免顶栏图标被挤出屏幕
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val buttonSize = when {
        widthDp < 340 -> 30.dp
        widthDp < 400 -> 34.dp
        else -> 40.dp
    }
    val iconSize = when {
        widthDp < 340 -> 19.dp
        widthDp < 400 -> 21.dp
        else -> 24.dp
    }
    IconButton(onClick = onClick, modifier = Modifier.size(buttonSize)) {
        Icon(icon, contentDescription = desc, tint = NeoColors.iconTint, modifier = Modifier.size(iconSize))
    }
}

// ============================== 视频 ==============================

@Composable
fun VideosTab(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED)
    }
    var reload by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        reload++
    }
    LaunchedEffect(granted) {
        if (!granted) runCatching { launcher.launch(perm) }
    }
    var videos by remember { mutableStateOf<List<NeoVideo>>(emptyList()) }
    LaunchedEffect(granted, reload) {
        if (granted) videos = withContext(Dispatchers.IO) { queryNeoVideos(context) }
    }
    val uiPrefs: UiPreferences = GlobalContext.get().get()
    val hiddenBuckets by uiPrefs.privacyHiddenBuckets.collectAsState(initial = emptySet())
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var searchField by remember { mutableStateOf(com.example.alistmpv.ui.player.VideoSearchFilter.Field.ALL) }
    var searchHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(query.trim()) {
        val q = query.trim()
        if (q.length >= 2) {
            kotlinx.coroutines.delay(700)
            if (q == query.trim()) {
                searchHistory = com.example.alistmpv.ui.player.VideoSearchFilter.recordHistory(searchHistory, q)
            }
        }
    }
    var sortMode by remember { mutableStateOf(NeoVideoSort.NAME_ASC) }
    var showSort by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf("文件夹") }
    var layoutMode by remember { mutableStateOf("列表") }
    // 隐私文件夹内的视频从首页过滤掉；搜索按所选筛选字段过滤；按所选方式排序文件夹
    val folders = remember(videos, hiddenBuckets, query, searchField, sortMode) {
        val base = videos.filter { it.bucketId !in hiddenBuckets }
        val q = query.trim()
        val filtered = if (q.isEmpty()) base else {
            base.filter {
                com.example.alistmpv.ui.player.VideoSearchFilter.matches(
                    com.example.alistmpv.ui.player.VideoSearchFilter.VideoFields(
                        it.name, it.bucketName, it.path
                    ), q, searchField
                )
            }
        }
        groupNeoVideos(filtered, sortMode)
    }
    var openFolderId by remember { mutableStateOf<Long?>(null) }
    androidx.activity.compose.BackHandler(enabled = searchOpen || openFolderId != null || viewMode != "文件夹") {
        when {
            searchOpen -> { query = ""; searchOpen = false }
            viewMode != "文件夹" -> { viewMode = "文件夹" }
            else -> openFolderId = null
        }
    }

    val openFolder = folders.firstOrNull { it.bucketId == openFolderId }

    Column(Modifier.fillMaxSize()) {
        val narrowWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = if (narrowWidth) 12.dp else 32.dp, end = if (narrowWidth) 4.dp else 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoTitle("NeoPlayer", modifier = Modifier.weight(1f))
            NeoTopIcon(Icons.Filled.Shield, L("隐私文件夹", "隱私資料夾", "Private folder")) {
                com.example.alistmpv.ui.privacy.PrivacyActivity.start(context)
            }
            NeoTopIcon(Icons.Filled.Search, if (searchOpen) L("关闭搜索", "Close search") else "Search") {
                searchOpen = !searchOpen
                if (!searchOpen) query = ""
            }
            NeoTopIcon(Icons.Filled.ViewAgenda, "${L("排序", "排序", "Sort", "Sortieren", "並べ替え", "Trier", "Ordenar")}：${sortMode.label}") { showSort = true }
            NeoTopIcon(Icons.Filled.Settings, L("设置", "設定", "Settings", "Einstellungen", "設定", "Paramètres", "Ajustes"), onClick = onOpenSettings)
        }
        if (searchOpen && openFolder == null) {
            // 对齐原版 NeoPlayer：搜索模式用整行圆角胶囊搜索栏替换标题栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(76.dp)
                        .clip(RoundedCornerShape(38.dp))
                        .background(NeoColors.badge)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { query = ""; searchOpen = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.iconTint)
                        }
                        Spacer(Modifier.width(4.dp))
                        androidx.compose.foundation.text.BasicTextField(
                            value = query,
                            onValueChange = { v ->
                                query = v
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, color = NeoColors.textDark),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text(L("搜索视频...", "Search videos..."), fontSize = 18.sp, color = NeoColors.textSecondary)
                                }
                                inner()
                            }
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                NeoTopIcon(Icons.Filled.Close, L("清空搜索", "Clear search")) {
                    query = ""
                    searchOpen = false
                }
            }
            if (searchHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(L("历史", "History"), fontSize = 11.sp, color = NeoColors.textSecondary)
                    searchHistory.take(6).forEach { h ->
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(NeoColors.badge)
                                .clickable { query = h }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(h, fontSize = 11.sp, color = NeoColors.textDark, maxLines = 1)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L("筛选", "Filter"), fontSize = 11.sp, color = NeoColors.textSecondary)
                com.example.alistmpv.ui.player.VideoSearchFilter.Field.entries.forEach { f ->
                    val selected = searchField == f
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NeoColors.navSelected else NeoColors.badge)
                            .clickable { searchField = f }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(f.label, fontSize = 11.sp, color = if (selected) NeoColors.title else NeoColors.textSecondary, maxLines = 1)
                    }
                }
            }
        }
        if (openFolder != null) {
            FolderDetail(
                folder = openFolder,
                onBack = { openFolderId = null }
            )
        } else {
            Box(Modifier.fillMaxSize()) {
                if (folders.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(24.dp)).background(NeoColors.badge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NeoColors.folder, modifier = Modifier.size(46.dp))
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            if (query.isNotBlank()) L("未找到匹配的视频", "No matching videos") else L("暂无本地视频", "No local videos"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = NeoColors.textDark
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (query.isNotBlank()) L("换个关键字试试", "Try another keyword") else if (granted) L("未发现本地视频文件，或视频文件夹已加入隐私文件夹", "No video files found, or folders are in the private folder") else L("授予视频读取权限后即可浏览本地视频", "Grant video permission to browse local videos"),
                            fontSize = 12.sp,
                            color = NeoColors.textSecondary
                        )
                    }
                } else {
                    val visibleVideos = remember(folders, viewMode, query) {
                        val base = folders.flatMap { it.videos }
                        val q = query.trim()
                        val filtered = if (q.isEmpty()) base else base.filter {
                            com.example.alistmpv.ui.player.VideoSearchFilter.matches(
                                com.example.alistmpv.ui.player.VideoSearchFilter.VideoFields(
                                    it.name, it.bucketName, it.path
                                ), q, searchField
                            )
                        }
                        when (viewMode) {
                            "文件" -> filtered
                            else -> filtered.sortedBy { it.path }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 26.dp, end = 14.dp, top = 10.dp, bottom = 110.dp)
                    ) {
                        if (viewMode == "文件夹") {
                            if (layoutMode == "网格") {
                                val rows = folders.chunked(2)
                                items(rows.size) { r ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        rows[r].forEach { folder ->
                                            Box(Modifier.weight(1f)) {
                                                FolderGridCard(folder) { openFolderId = folder.bucketId }
                                            }
                                        }
                                        if (rows[r].size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(folders, key = { it.bucketId }) { folder ->
                                    FolderCard(folder) { openFolderId = folder.bucketId }
                                }
                            }
                        } else if (viewMode == "文件") {
                            items(visibleVideos, key = { it.id }) { v ->
                                val idx = visibleVideos.indexOf(v)
                                VideoRow(v) {
                                    PlayerActivity.startPlaylist(context, ArrayList(visibleVideos.map { it.path }), idx)
                                }
                            }
                        } else {
                            // 树形：展示文件夹层级节点，点击节点列出该层文件（进入文件夹）
                            val byDir = visibleVideos.groupBy { it.relPath.trimEnd('/').ifBlank { NeoL10n.t(context, "其它目录", "Other folders") } }.toSortedMap()
                            items(byDir.keys.toList(), key = { it }) { dir ->
                                val list = byDir[dir].orEmpty()
                                val folder = folders.firstOrNull { f -> list.firstOrNull { it.bucketId == f.bucketId } != null }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { folder?.let { openFolderId = it.bucketId } }
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Folder, contentDescription = "Folder", tint = NeoColors.folder, modifier = Modifier.size(38.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(dir, fontSize = 14.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${list.size} ${L("个文件", "files")}", fontSize = 11.sp, color = NeoColors.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 110.dp)
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NeoColors.fab)
                        .clickable {
                            folders.firstOrNull()?.let { f ->
                                f.videos.firstOrNull()?.let { v ->
                                    PlayerActivity.startPlaylist(
                                        context,
                                        ArrayList(f.videos.map { it.path }),
                                        0
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = L("播放", "Play"), tint = NeoColors.fabIcon, modifier = Modifier.size(30.dp))
                }
            }
        }
    }

    if (showSort) {
        // 对齐原版「排序和视图选项」弹窗：排序方式（标题/日期/大小 + A-Z/Z-A）、视图模式、布局
        Dialog(onDismissRequest = { showSort = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(NeoColors.bg)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(L("排序和视图选项", "Sort & View Options"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NeoColors.textDark)
                Spacer(Modifier.height(18.dp))
                Text(L("排序方式", "Sort by"), fontSize = 15.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(10.dp))
                val sortKeys = listOf(
                    Triple(L("标题", "Title"), NeoVideoSort.NAME_ASC, NeoVideoSort.NAME_DESC),
                    Triple(L("日期", "Date"), NeoVideoSort.DATE_DESC, NeoVideoSort.DATE_DESC),
                    Triple(L("大小", "Size"), NeoVideoSort.SIZE_DESC, NeoVideoSort.SIZE_DESC)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    sortKeys.forEach { (label, asc, _) ->
                        val active = sortMode == asc || (asc == NeoVideoSort.DATE_DESC && sortMode == NeoVideoSort.DATE_DESC)
                        Column(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                .background(if (active) NeoColors.navSelected else NeoColors.badge)
                                .clickable { sortMode = asc }
                                .padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(label.first().toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold,
                                color = if (active) NeoColors.title else NeoColors.iconTint)
                            Spacer(Modifier.height(4.dp))
                            Text(label, fontSize = 14.sp, color = NeoColors.textDark)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .border(1.dp, Color(0xFF8B8E9A), RoundedCornerShape(28.dp))
                ) {
                    val asc = sortMode in listOf(NeoVideoSort.NAME_ASC, NeoVideoSort.DATE_DESC, NeoVideoSort.SIZE_DESC, NeoVideoSort.RECENT)
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(28.dp))
                            .background(if (asc) NeoColors.navSelected else Color.Transparent)
                            .clickable {
                                sortMode = when (sortMode) {
                                    NeoVideoSort.NAME_DESC -> NeoVideoSort.NAME_ASC
                                    else -> NeoVideoSort.NAME_ASC
                                }
                            }.padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("∧  A-Z", fontSize = 15.sp, color = NeoColors.textDark) }
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(28.dp))
                            .background(if (!asc) NeoColors.navSelected else Color.Transparent)
                            .clickable { sortMode = NeoVideoSort.NAME_DESC }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("∨  Z-A", fontSize = 15.sp, color = NeoColors.textDark) }
                }
                Spacer(Modifier.height(22.dp))
                Text(L("视图模式", "View mode"), fontSize = 15.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .border(1.dp, Color(0xFF8B8E9A), RoundedCornerShape(28.dp))
                ) {
                    val viewModes = listOf("文件夹" to L("文件夹", "Folders"), "树形" to L("树形", "Tree"), "文件" to L("文件", "Files"))
                    viewModes.forEachIndexed { i, (key, t) ->
                        Box(
                            modifier = Modifier.weight(1f)
                                .background(if (viewMode == key) NeoColors.navSelected else Color.Transparent)
                                .clickable { viewMode = key }.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(t, fontSize = 14.sp, color = NeoColors.textDark) }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(L("布局", "Layout"), fontSize = 15.sp, color = NeoColors.textDark)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                        .border(1.dp, Color(0xFF8B8E9A), RoundedCornerShape(28.dp))
                ) {
                    listOf("列表" to L("列表", "List"), "网格" to L("网格", "Grid")).forEach { (key, t) ->
                        Box(
                            modifier = Modifier.weight(1f)
                                .background(if (layoutMode == key) NeoColors.navSelected else Color.Transparent)
                                .clickable { layoutMode = key }.padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(t, fontSize = 14.sp, color = NeoColors.textDark) }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun FolderGridCard(folder: NeoFolder, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NeoColors.card)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(Icons.Filled.Folder, contentDescription = "Folder", tint = NeoColors.folder, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(8.dp))
        Text(folder.name, fontSize = 15.sp, color = Color(0xFF68587D), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text("${folder.countLabel()} · ${formatBytes(folder.totalSize)}", fontSize = 11.sp, color = NeoColors.textSecondary)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun FolderCard(folder: NeoFolder, onClick: () -> Unit) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Folder,
            contentDescription = "Folder",
            tint = NeoColors.folder,
            modifier = Modifier.size(if (narrow) 56.dp else 76.dp)
        )
        Spacer(Modifier.width(if (narrow) 8.dp else 12.dp))
        Column(Modifier.weight(1f)) {
            Text(folder.name, fontSize = 16.sp, color = Color(0xFF68587D), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                folder.path,
                fontSize = 12.sp,
                color = NeoColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { NeoBadge(folder.countLabel()) }
                item { NeoBadge(formatBytes(folder.totalSize)) }
            }
        }
    }
}

@Composable
private fun NeoBadge(text: String) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    Text(
        text = text,
        fontSize = 11.sp,
        color = NeoColors.textDark,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(NeoColors.badge)
            .padding(horizontal = if (narrow) 6.dp else 10.dp, vertical = 3.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun FolderDetail(folder: NeoFolder, onBack: () -> Unit) {
    val context = LocalContext.current
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.iconTint)
            }
            Text(folder.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NeoColors.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(8.dp))
            Text(folder.countLabel(), fontSize = 12.sp, color = NeoColors.textSecondary, maxLines = 1, softWrap = false)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = if (narrow) 12.dp else 18.dp, end = if (narrow) 10.dp else 16.dp, top = 4.dp, bottom = 110.dp)
        ) {
            itemsIndexed(folder.videos, key = { _, v -> v.id }) { index, v ->
                VideoRow(v) {
                    PlayerActivity.startPlaylist(context, ArrayList(folder.videos.map { it.path }), index)
                }
            }
        }
    }
}

@Composable
private fun VideoRow(video: NeoVideo, onClick: () -> Unit) {
    val context = LocalContext.current
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    val thumb by produceState<Bitmap?>(initialValue = null, video.id) {
        value = withContext(Dispatchers.IO) { loadVideoThumb(context, video.uri, 320) }
    }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(width = if (narrow) 84.dp else 108.dp, height = if (narrow) 48.dp else 60.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2B2B33)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Thumbnail", tint = Color(0x88FFFFFF), modifier = Modifier.size(32.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xB3000000))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(formatDurationBadge(video.durationMs), fontSize = 11.sp, color = Color.White)
            }
        }
        Spacer(Modifier.width(if (narrow) 8.dp else 14.dp))
        Column(Modifier.weight(1f)) {
            Text(video.name, fontSize = 15.sp, color = NeoColors.textDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val resBadge = resolutionBadge(video.width, video.height)
                if (resBadge.isNotBlank()) {
                    NeoBadge(resBadge)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    formatBytes(video.size),
                    fontSize = 12.sp,
                    color = NeoColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ============================== 网络 ==============================

@Composable
fun NetworkTab(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val dao: NetworkConnectionDao = GlobalContext.get().get()
    val connections by dao.all().collectAsState(initial = emptyList())
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoTitle(L("本地网络", "Local Network"))
            Spacer(Modifier.weight(1f))
            NeoTopIcon(Icons.Filled.GridView, L("切换为网格视图", "Switch to grid view"))
            NeoTopIcon(Icons.Filled.Cloud, "OpenList") {
                runCatching {
                    context.startForegroundService(
                        Intent(context, com.example.alistmpv.openlist.AlistService::class.java)
                            .setAction(com.example.alistmpv.openlist.AlistService.ACTION_STARTUP)
                    )
                }
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("http://127.0.0.1:5244/"))
                    )
                }
            }
            NeoTopIcon(Icons.Filled.Settings, L("设置", "Settings"), onClick = onOpenSettings)
        }
        if (connections.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(92.dp).clip(RoundedCornerShape(24.dp)).background(NeoColors.badge),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Dns, contentDescription = null, tint = NeoColors.iconTint, modifier = Modifier.size(36.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text(L("未添加网络连接", "No network connections"), fontSize = 22.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
                Spacer(Modifier.height(10.dp))
                Text(
                    L("添加 SMB、FTP 或 WebDAV 连接以浏览网络文件", "Add SMB, FTP or WebDAV to browse network files"),
                    fontSize = 13.sp,
                    color = NeoColors.textSecondary
                )
                Spacer(Modifier.height(20.dp))
                OutlinedButton(
                    onClick = { com.example.alistmpv.ui.network.NetworkBrowserActivity.start(context) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFC5C6D0)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoColors.textDark),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L("添加", "Add"), fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 22.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(connections, key = { it.id }) { conn ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            com.example.alistmpv.ui.network.NetworkBrowserActivity.start(context)
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = NeoColors.card)
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(NeoColors.tile),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Public, contentDescription = null, tint = NeoColors.logo)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(conn.name, fontSize = 15.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${conn.protocol} · ${conn.host}:${conn.port}",
                                    fontSize = 11.sp,
                                    color = NeoColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeoColors.textMuted)
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
                        OutlinedButton(
                            onClick = { com.example.alistmpv.ui.network.NetworkBrowserActivity.start(context) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFC5C6D0)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoColors.textDark)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L("添加", "Add"))
                        }
                    }
                }
            }
        }
    }
}

// ============================== 媒体库 ==============================

@Composable
fun LibraryTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val libPrefs: LibraryPreferences = GlobalContext.get().get()
    val client: LibraryClient = GlobalContext.get().get()
    val feiniu: FeiniuClient = GlobalContext.get().get()

    var kind by remember { mutableStateOf(LibraryKind.JELLYFIN) }
    var server by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // 会话态
    var baseUrl by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf("") }
    var connectedName by remember { mutableStateOf("") }
    var views by remember { mutableStateOf<List<LibraryInfo>>(emptyList()) }
    var currentView by remember { mutableStateOf<LibraryInfo?>(null) }
    var items by remember { mutableStateOf<List<LibraryMediaItem>>(emptyList()) }
    var restored by remember { mutableStateOf(false) }
    var loginVisible by remember { mutableStateOf(false) }
    var showPlexPin by remember { mutableStateOf(false) }
    var plexPinId by remember { mutableStateOf<Long?>(null) }
    var plexPinCode by remember { mutableStateOf("") }
    var plexPinStatus by remember { mutableStateOf("") }

    suspend fun loadViews(base: String, tok: String, uid: String, k: LibraryKind): List<LibraryInfo> = when (k) {
        LibraryKind.PLEX -> client.plexSections(base, tok)
        LibraryKind.FEINIU -> feiniu.libraries(base, tok)
        else -> client.jellyfinViews(base, tok, uid)
    }

    LaunchedEffect(Unit) {
        runCatching {
            server = libPrefs.server.first()
            kind = LibraryKind.fromPref(libPrefs.kind.first())
            username = libPrefs.username.first()
            val tok = libPrefs.token.first()
            val uid = libPrefs.userId.first()
            val base = normalizeLibraryBaseUrl(server)
            if (tok.isNotBlank() && base != null && (kind == LibraryKind.PLEX || kind == LibraryKind.FEINIU || uid.isNotBlank())) {
                baseUrl = base
                token = tok
                userId = uid
                connectedName = username.ifBlank { "Plex" }
                views = loadViews(base, tok, uid, kind)
                status = NeoL10n.t(context, "已连接 $connectedName", "Connected: $connectedName")
            }
        }.onFailure { status = NeoL10n.t(context, "恢复会话失败：${it.message}", "Failed to restore session: ${it.message}") }
        restored = true
    }

    fun connect() {
        val base = normalizeLibraryBaseUrl(server)
        if (base == null) {
            status = NeoL10n.t(context, "请输入有效的服务器地址（如 http://192.168.1.10:8096）", "Enter a valid server address (e.g. http://192.168.1.10:8096)")
            return
        }
        if (busy) return
        scope.launch {
            busy = true
            try {
                if (kind == LibraryKind.JELLYFIN) {
                    if (username.isBlank()) { status = NeoL10n.t(context, "请输入用户名", "Enter your username"); return@launch }
                    val auth = client.authenticateJellyfin(base, username.trim(), password)
                    val tok = auth.accessToken ?: error(NeoL10n.t(context, "服务器未返回 AccessToken", "Server did not return AccessToken"))
                    val uid = auth.user?.id ?: error(NeoL10n.t(context, "服务器未返回用户 ID", "Server did not return user ID"))
                    token = tok
                    userId = uid
                    connectedName = auth.user.name ?: username
                    views = client.jellyfinViews(base, tok, uid)
                    libPrefs.save(base, kind.pref, username.trim(), tok, uid)
                } else if (kind == LibraryKind.FEINIU) {
                    if (username.isBlank()) { status = NeoL10n.t(context, "请输入飞牛账号", "Enter your Feiniu account"); return@launch }
                    val tok = feiniu.login(base, username.trim(), password)
                    token = tok
                    userId = ""
                    connectedName = username.trim().ifBlank { NeoL10n.t(context, "飞牛影视", "Feiniu") }
                    views = feiniu.libraries(base, tok)
                    libPrefs.save(base, kind.pref, username.trim(), tok, "")
                } else {
                    val tok = password.trim()
                    if (tok.isBlank()) { status = NeoL10n.t(context, "请输入 Plex 的 X-Plex-Token", "Enter your Plex X-Plex-Token"); return@launch }
                    token = tok
                    userId = ""
                    connectedName = "Plex"
                    views = client.plexSections(base, tok)
                    libPrefs.save(base, kind.pref, username.trim(), tok, "")
                }
                baseUrl = base
                currentView = null
                items = emptyList()
                status = NeoL10n.t(context, "已连接，共 ${views.size} 个媒体库", "Connected · ${views.size} libraries")
            } catch (e: Exception) {
                status = NeoL10n.t(context, "连接失败：${e.message ?: e.javaClass.simpleName}", "Connection failed: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = false
            }
        }
    }

    fun probeServer() {
        val base = normalizeLibraryBaseUrl(server)
        if (base == null) {
            status = NeoL10n.t(context, "请输入有效的服务器地址（如 http://192.168.1.10:8096）", "Enter a valid server address (e.g. http://192.168.1.10:8096)")
            return
        }
        if (busy) return
        scope.launch {
            busy = true
            status = NeoL10n.t(context, "正在识别服务器类型…", "Detecting server type…")
            try {
                val detected = client.probeLibraryKind(base)
                if (detected != null) kind = detected
                loginVisible = true
                status = when (detected) {
                    LibraryKind.PLEX -> NeoL10n.t(context, "已识别 Plex 服务器，请输入 X-Plex-Token 或使用 Plex 账号一键登录", "Plex server detected; enter X-Plex-Token or use Plex sign-in")
                    LibraryKind.JELLYFIN -> NeoL10n.t(context, "已识别 Emby 兼容服务器，请输入用户名和密码登录", "Emby-compatible server detected; enter username and password")
                    LibraryKind.FEINIU -> NeoL10n.t(context, "已识别飞牛影视服务器，请输入飞牛账号和密码登录", "Feiniu server detected; enter your Feiniu account and password")
                    null -> NeoL10n.t(context, "未能自动识别服务器类型，请选择类型并填写登录信息", "Could not detect server type; choose one and enter login details")
                }
            } catch (e: Exception) {
                loginVisible = true
                status = NeoL10n.t(context, "探测失败，请手动选择服务器类型后登录", "Detection failed; choose server type manually and sign in")
            } finally {
                busy = false
            }
        }
    }

    fun openView(view: LibraryInfo) {
        if (busy) return
        scope.launch {
            busy = true
            try {
                items = when (kind) {
                    LibraryKind.PLEX -> client.plexItems(baseUrl, token, view.id)
                    LibraryKind.FEINIU -> feiniu.items(baseUrl, token, view.id)
                    else -> client.jellyfinItems(baseUrl, token, userId, view.id)
                }
                currentView = view
                status = if (items.isEmpty()) {
                    NeoL10n.t(context, "「${view.name}」暂无视频", "\"${view.name}\" has no videos")
                } else {
                    NeoL10n.t(context, "${items.size} 个视频", "${items.size} videos")
                }
            } catch (e: Exception) {
                status = NeoL10n.t(context, "加载失败：${e.message ?: e.javaClass.simpleName}", "Load failed: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = false
            }
        }
    }

    // Plex 一键登录：弹窗打开后轮询 PIN 状态（约每 2 秒，最多 2 分钟）
    LaunchedEffect(showPlexPin, plexPinId) {
        val pid = plexPinId ?: return@LaunchedEffect
        if (!showPlexPin) return@LaunchedEffect
        val clientId = runCatching { libPrefs.plexClientIdOrCreate() }.getOrNull() ?: return@LaunchedEffect
        var tries = 0
        while (showPlexPin && tries < 60) {
            tries++
            kotlinx.coroutines.delay(2000)
            val tok = runCatching { client.plexPollPin(clientId, pid) }.getOrNull()
            if (!tok.isNullOrBlank()) {
                password = tok
                showPlexPin = false
                val base = normalizeLibraryBaseUrl(server)
                if (base != null) {
                    scope.launch {
                        busy = true
                        try {
                            token = tok
                            userId = ""
                            connectedName = "Plex"
                            baseUrl = base
                            views = client.plexSections(base, tok)
                            libPrefs.save(base, LibraryKind.PLEX.pref, username.trim(), tok, "")
                            status = NeoL10n.t(context, "已通过 Plex 一键登录并连接，共 ${views.size} 个媒体库", "Signed in with Plex · ${views.size} libraries")
                        } catch (e: Exception) {
                            status = NeoL10n.t(context, "已取得 Plex Token，但连接服务器失败：${e.message ?: e.javaClass.simpleName}", "Got Plex token but failed to connect: ${e.message ?: e.javaClass.simpleName}")
                        } finally {
                            busy = false
                        }
                    }
                } else {
                    status = NeoL10n.t(context, "Plex 一键登录成功：Token 已填入，请填写服务器地址后点击「连接服务器」", "Plex sign-in succeeded; token filled in. Enter the server address and connect.")
                }
                break
            }
            plexPinStatus = NeoL10n.t(context, "等待在浏览器完成授权…（${tries * 2} 秒）", "Waiting for browser authorization… (${tries * 2}s)")
        }
        if (showPlexPin) plexPinStatus = NeoL10n.t(context, "等待超时，请取消后重新获取 PIN 码", "Timed out; cancel and request a new PIN")
    }

    Column(Modifier.fillMaxSize()) {
        if (token.isBlank()) {
            val narrowWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = if (narrowWidth) 14.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(if (narrowWidth) 18.dp else 28.dp))
                Box(
                    modifier = Modifier.size(if (narrowWidth) 72.dp else 96.dp).clip(RoundedCornerShape(24.dp)).background(NeoColors.logo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFFEDE6FF), modifier = Modifier.size(if (narrowWidth) 42.dp else 56.dp))
                }
                Spacer(Modifier.height(if (narrowWidth) 16.dp else 22.dp))
                Text(L("连接你的服务器", "Connect your server"), fontSize = if (narrowWidth) 22.sp else 28.sp, fontWeight = FontWeight.Bold, color = NeoColors.textDark, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    L("设置 Jellyfin、Emby、Plex、飞牛影视或绿联影视服务器地址即可开始串流", "Enter your Jellyfin, Emby, Plex or NAS server address to start streaming"),
                    fontSize = if (narrowWidth) 14.sp else 16.sp,
                    color = NeoColors.textSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(if (narrowWidth) 18.dp else 26.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = NeoColors.card),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(Modifier.padding(if (narrowWidth) 14.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(L("连接设置", "Connection settings"), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
                        OutlinedTextField(
                            value = server,
                            onValueChange = { server = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(L("服务器地址", "Server address"), fontSize = 16.sp, color = NeoColors.textSecondary) },
                            label = { Text(L("服务器地址", "Server address"), fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                        if (loginVisible) {
                            // 窄屏（如 360dp 外屏）下协议较多时横向滚动，避免标签被折行裁切
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LibraryKind.entries.forEach { k ->
                                    val selected = kind == k
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) NeoColors.navSelected else Color.Transparent)
                                            .clickable { kind = k; status = "" }
                                            .padding(horizontal = if (narrowWidth) 12.dp else 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            k.label,
                                            fontSize = 13.sp,
                                            color = if (selected) NeoColors.title else NeoColors.textSecondary,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (kind == LibraryKind.JELLYFIN || kind == LibraryKind.FEINIU) {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text(L("用户名", "Username"), fontSize = 16.sp, color = NeoColors.textSecondary) },
                                    label = { Text(L("用户名", "Username"), fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text(L("密码", "Password"), fontSize = 16.sp, color = NeoColors.textSecondary) },
                                    label = { Text(L("密码", "Password"), fontSize = 12.sp) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),
                                    shape = RoundedCornerShape(16.dp)
                                )
                            } else {
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text(L("X-Plex-Token（在 plex.tv 取得）", "X-Plex-Token (from plex.tv)"), fontSize = 13.sp, color = NeoColors.textSecondary) },
                                    label = { Text("X-Plex-Token", fontSize = 12.sp) },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }
                            Button(
                                onClick = { connect() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeoColors.tonal,
                                    contentColor = NeoColors.textSecondary
                                )
                            ) { Text(if (busy) L("连接中…", "Connecting...") else L("登录并连接", "Sign in"), fontSize = 14.sp) }
                            OutlinedButton(
                                onClick = { loginVisible = false; status = "" },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) { Text(L("返回修改服务器地址", "Back to server address"), fontSize = 13.sp) }
                        } else {
                            Button(
                                onClick = { probeServer() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeoColors.tonal,
                                    contentColor = NeoColors.textSecondary
                                )
                            ) { Text(if (busy) L("探测中…", "Probing...") else L("连接服务器", "Connect"), fontSize = 14.sp) }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(NeoColors.divider))
                        OutlinedButton(
                            onClick = {
                                kind = LibraryKind.PLEX
                                status = NeoL10n.t(context, "正在向 plex.tv 申请登录 PIN…", "Requesting Plex PIN…")
                                scope.launch {
                                    runCatching {
                                        val cid = libPrefs.plexClientIdOrCreate()
                                        val pin = client.plexRequestPin(cid)
                                        val code = pin.code ?: error(NeoL10n.t(context, "服务器未返回 PIN 码", "Server did not return a PIN code"))
                                        plexPinId = pin.id
                                        plexPinCode = code
                                        plexPinStatus = NeoL10n.t(context, "等待在浏览器完成授权…", "Waiting for browser authorization…")
                                        showPlexPin = true
                                        status = ""
                                    }.onFailure {
                                        status = NeoL10n.t(context, "获取 PIN 失败：${it.message ?: it.javaClass.simpleName}", "Failed to get PIN: ${it.message ?: it.javaClass.simpleName}")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NeoColors.plexGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeoColors.textDark)
                        ) { Text(L("Plex 账号一键登录", "Plex sign in"), fontSize = 14.sp) }
                    }
                }
                if (status.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(status, fontSize = 11.sp, color = NeoColors.textSecondary)
                }
                Spacer(Modifier.height(30.dp))
            }
        } else {
            val narrowHeader = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = if (narrowHeader) 12.dp else 24.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentView != null) {
                    IconButton(onClick = { currentView = null; items = emptyList(); status = "" }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回媒体库列表", "Back to libraries"), tint = NeoColors.title)
                    }
                }
                NeoTitle(currentView?.name ?: L("媒体库", "Library"))
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    scope.launch {
                        libPrefs.clearSession()
                        token = ""; userId = ""; connectedName = ""
                        views = emptyList(); currentView = null; items = emptyList(); password = ""; loginVisible = false
                        status = NeoL10n.t(context, "已断开连接", "Disconnected")
                    }
                }) { Text(L("断开连接", "Disconnect"), color = NeoColors.title, fontSize = 13.sp) }
            }
            Text(
                L("已连接 $connectedName · $baseUrl", "Connected: $connectedName · $baseUrl"),
                fontSize = 11.sp,
                color = NeoColors.textSecondary,
                modifier = Modifier.padding(start = 28.dp, bottom = 4.dp)
            )
            if (status.isNotBlank()) {
                Text(status, fontSize = 11.sp, color = NeoColors.textMuted, modifier = Modifier.padding(start = 28.dp, bottom = 6.dp))
            }
            if (busy) {
                Text(L("加载中…", "Loading…"), fontSize = 12.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(start = 28.dp, top = 10.dp))
            }
            if (currentView == null) {
                if (views.isEmpty() && !busy && restored) {
                    Column(Modifier.padding(start = 28.dp, top = 24.dp)) {
                        Text(L("暂无媒体库", "No libraries"), fontSize = 14.sp, color = NeoColors.textDark)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = {
                            if (!busy) scope.launch {
                                busy = true
                                runCatching { views = loadViews(baseUrl, token, userId, kind) }
                                    .onFailure { status = NeoL10n.t(context, "刷新失败：${it.message}", "Refresh failed: ${it.message}") }
                                busy = false
                            }
                        }) { Text(L("刷新", "Refresh"), color = NeoColors.title) }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 110.dp)
                    ) {
                        items(views, key = { it.id }) { view ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { openView(view) }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(NeoColors.tile),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NeoColors.folder, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(view.name, fontSize = 15.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (view.type.isNotBlank()) {
                                        Text(view.type, fontSize = 11.sp, color = NeoColors.textSecondary)
                                    }
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFF9A9CA6))
                            }
                        }
                    }
                }
            } else {
                if (items.isEmpty() && !busy) {
                    Text(L("该媒体库暂无视频", "No videos in this library"), fontSize = 13.sp, color = NeoColors.textMuted, modifier = Modifier.padding(start = 28.dp, top = 20.dp))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 24.dp, end = 16.dp, top = 10.dp, bottom = 110.dp)
                    ) {
                        itemsIndexed(items, key = { _, item -> item.id.ifBlank { item.streamUrl } }) { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        val headers = if (kind == LibraryKind.FEINIU) {
                                            feiniu.playbackHeaders(baseUrl, token, items[index].streamUrl)
                                                .map { "${it.key}: ${it.value}" }
                                        } else emptyList()
                                        PlayerActivity.startPlaylist(
                                            context,
                                            ArrayList(items.map { it.streamUrl }),
                                            index,
                                            ArrayList(headers)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(NeoColors.navSelected),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, fontSize = 14.sp, color = NeoColors.textDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    val sub = listOf(item.type, if (item.durationMs > 0) formatDurationShort(item.durationMs) else "").filter { it.isNotBlank() }.joinToString(" · ")
                                    if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = NeoColors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPlexPin) {
        AlertDialog(
            onDismissRequest = { showPlexPin = false },
            title = { Text(L("Plex 一键登录", "Plex sign-in"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        L("请在浏览器打开授权页，输入以下 PIN 码完成授权：", "Open the authorization page in a browser and enter this PIN:"),
                        fontSize = 12.sp,
                        color = NeoColors.textSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        plexPinCode,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeoColors.textDark
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        plexPinLink(plexPinCode),
                        fontSize = 11.sp,
                        color = NeoColors.textMuted
                    )
                    if (plexPinStatus.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(plexPinStatus, fontSize = 11.sp, color = NeoColors.textSecondary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(plexPinLink(plexPinCode)))
                        )
                    }
                }) { Text(L("打开授权页", "Open authorization page")) }
            },
            dismissButton = {
                    TextButton(onClick = { showPlexPin = false }) { Text(L("取消", "Cancel"), color = NeoColors.title) }
            },
            containerColor = NeoColors.bg
        )
    }
}

// ============================== 我的 ==============================

@Composable
fun ProfileTab(onOpenSettings: () -> Unit, onOpenWallpaper: () -> Unit = {}, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val recentDao: RecentPlayedDao = GlobalContext.get().get()
    val playlistDao: MusicPlaylistDao = GlobalContext.get().get()
    val recent by recentDao.recent(20).collectAsState(initial = emptyList())
    val playlists by playlistDao.playlistSummaries().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val recentRowState = androidx.compose.foundation.lazy.rememberLazyListState()
    var showAllRecent by remember { mutableStateOf(false) }
    var showAllPlaylists by remember { mutableStateOf(false) }
    var playlistDialogInitialId by remember { mutableStateOf<Long?>(null) }
    var playlistLibrarySongs by remember { mutableStateOf<List<NeoSong>>(emptyList()) }

    fun openPlaylistPanel(initialPlaylistId: Long? = null) {
        playlistDialogInitialId = initialPlaylistId
        showAllPlaylists = true
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            scope.launch {
                playlistLibrarySongs = withContext(Dispatchers.IO) { queryNeoSongs(context) }
            }
        } else {
            playlistLibrarySongs = emptyList()
        }
    }

    Column(Modifier.fillMaxSize()) {
        val narrowProfile = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = if (narrowProfile) 12.dp else 32.dp, end = 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoTitle(L("我的", "Profile"))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = if (narrowProfile) 14.dp else 24.dp, end = if (narrowProfile) 12.dp else 16.dp, top = 8.dp, bottom = 110.dp)
        ) {
            item {
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier.size(if (narrowProfile) 52.dp else 64.dp).clip(CircleShape).border(1.dp, Color(0xFFC9CCD6), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = Color(0xFF44464E), modifier = Modifier.size(if (narrowProfile) 24.dp else 28.dp))
                        }
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape).background(NeoColors.bg).border(1.dp, Color(0xFFC9CCD6), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = Color(0xFF44464E), modifier = Modifier.size(12.dp))
                        }
                    }
                    Spacer(Modifier.width(if (narrowProfile) 12.dp else 20.dp))
                    Column(Modifier.weight(1f)) {
                    Text(L("用户", "User"), fontSize = 15.sp, color = NeoColors.textDark)
                        Spacer(Modifier.height(4.dp))
                        Text(L("${recent.size} 最近播放 · ${playlists.size} 播放列表", "${recent.size} recently played · ${playlists.size} playlists"), fontSize = 12.sp, color = NeoColors.textSecondary, maxLines = 2)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ProfileShortcut(Icons.Filled.Download, L("下载", "Downloads"), Modifier.weight(1f)) {
                        com.example.alistmpv.ui.download.DownloadActivity.start(context)
                    }
            ProfileShortcut(Icons.Filled.Public, L("网络串流", "Network stream"), Modifier.weight(1f)) {
                        com.example.alistmpv.ui.network.NetworkBrowserActivity.start(context)
                    }
            ProfileShortcut(Icons.Filled.Lock, L("隐私文件夹", "Private folders"), Modifier.weight(1f)) {
                        com.example.alistmpv.ui.privacy.PrivacyActivity.start(context)
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${L("最近播放", "Recently played")} ${recent.size}", fontSize = if (narrowProfile) 14.sp else 16.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        modifier = Modifier.size(if (narrowProfile) 32.dp else 40.dp),
                        onClick = {
                            scope.launch {
                                val target = (recentRowState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                recentRowState.animateScrollToItem(target)
                            }
                        },
                        enabled = recent.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = L("向左滚动", "Scroll left"), tint = NeoColors.textMuted, modifier = Modifier.size(if (narrowProfile) 20.dp else 24.dp))
                    }
                    IconButton(
                        modifier = Modifier.size(if (narrowProfile) 32.dp else 40.dp),
                        onClick = {
                            scope.launch {
                                val target = (recentRowState.firstVisibleItemIndex + 1).coerceAtMost((recent.size - 1).coerceAtLeast(0))
                                recentRowState.animateScrollToItem(target)
                            }
                        },
                        enabled = recent.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = L("向右滚动", "Scroll right"), tint = NeoColors.textMuted, modifier = Modifier.size(if (narrowProfile) 20.dp else 24.dp))
                    }
                    IconButton(onClick = { showAllRecent = true }, enabled = recent.isNotEmpty(), modifier = Modifier.size(if (narrowProfile) 32.dp else 40.dp)) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = L("查看全部", "View all"), tint = NeoColors.textMuted, modifier = Modifier.size(if (narrowProfile) 20.dp else 24.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            item {
                if (recent.isEmpty()) {
                    Text(L("暂无最近播放", "No recent plays"), fontSize = 12.sp, color = NeoColors.textMuted, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    LazyRow(state = recentRowState, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recent.take(12), key = { it.id }) { item ->
                            RecentCard(item.title, item.uri) {
                                PlayerActivity.start(context, item.uri)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(L("播放列表", "Playlists"), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { openPlaylistPanel() }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = L("查看全部", "View all"), tint = NeoColors.textMuted)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (playlists.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                Text(L("还没有播放列表", "No playlists yet"), fontSize = 14.sp, color = NeoColors.textDark)
                Text(L("创建的播放列表会显示在这里", "Playlists you create will appear here"), fontSize = 12.sp, color = NeoColors.textSecondary)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        playlists.take(3).forEach { playlist ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .clickable { openPlaylistPanel(playlist.id) }
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(NeoColors.tile),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = NeoColors.title, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        playlist.name,
                                        fontSize = 14.sp,
                                        color = NeoColors.textDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (playlist.songCount == 1) L("1 首歌曲", "1 song") else L("${playlist.songCount} 首歌曲", "${playlist.songCount} songs"),
                                        fontSize = 12.sp,
                                        color = NeoColors.textSecondary
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeoColors.textMuted, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (playlists.size > 3) {
                            TextButton(onClick = { openPlaylistPanel() }, modifier = Modifier.padding(start = 0.dp)) {
                                Text(L("还有 ${playlists.size - 3} 个播放列表", "${playlists.size - 3} more playlists"), fontSize = 12.sp, color = NeoColors.title)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(NeoColors.divider))
            }
            item { ProfileRow(Icons.Filled.Wallpaper, L("壁纸主题", "Wallpaper & Theme")) { onOpenWallpaper() } }
            item { ProfileRow(Icons.Filled.Settings, L("设置", "Settings")) { onOpenSettings() } }
            item { ProfileRow(Icons.Filled.Info, L("关于", "About")) { onMessage(NeoL10n.t(context, "AlistMpv 复刻 0.1.0-replica", "AlistMpv Replica 0.1.0-replica")) } }
        }
    }

    if (showAllRecent) {
        AlertDialog(
            onDismissRequest = { showAllRecent = false },
            title = { Text("${L("最近播放", "Recently played")} ${recent.size}", color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                if (recent.isEmpty()) {
                Text(L("暂无最近播放", "No recent plays"), color = NeoColors.textSecondary, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        items(recent, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        showAllRecent = false
                                        PlayerActivity.start(context, item.uri)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(item.title, fontSize = 14.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
            TextButton(onClick = { showAllRecent = false }) { Text(L("关闭", "Close"), color = NeoColors.title) }
            },
            containerColor = NeoColors.bg
        )
    }

    if (showAllPlaylists) {
        Dialog(onDismissRequest = { showAllPlaylists = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = NeoColors.bg)
            ) {
                PlaylistPanel(
                    allSongs = playlistLibrarySongs,
                    initialPlaylistId = playlistDialogInitialId
                ) { list, idx ->
                    showAllPlaylists = false
                    if (list.isNotEmpty()) {
                        com.example.alistmpv.music.MusicService.playUris(
                            context,
                            ArrayList(list.map { it.title }),
                            ArrayList(list.map { it.uri.toString() }),
                            idx
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileShortcut(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = if (narrow) 2.dp else 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = NeoColors.textDark, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, fontSize = if (narrow) 11.sp else 12.sp, color = NeoColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = NeoColors.textDark, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(24.dp))
        Text(label, fontSize = 16.sp, color = NeoColors.textDark, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeoColors.textMuted)
    }
}

@Composable
private fun RecentCard(title: String, uri: String, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (uri.startsWith("content://")) loadVideoThumb(context, Uri.parse(uri), 320)
                else android.media.ThumbnailUtils.createVideoThumbnail(
                    java.io.File(uri), android.util.Size(320, 320), null
                )
            }.getOrNull()
        }
    }
    // 原版最近播放卡片右下角时长徽标（「Ns」格式），时长由 MediaMetadataRetriever 读取
    val badgeText by produceState(initialValue = "", uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = android.media.MediaMetadataRetriever()
                if (uri.startsWith("content://")) retriever.setDataSource(context, Uri.parse(uri))
                else retriever.setDataSource(uri)
                val dur = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                retriever.release()
                if (dur > 0) formatDurationBadge(dur) else ""
            }.getOrDefault("")
        }
    }
    Column(
        modifier = Modifier.width(120.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF2B2B33)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0x88FFFFFF), modifier = Modifier.size(28.dp))
            }
            if (badgeText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xB3000000))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(badgeText, fontSize = 9.sp, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 12.sp, color = NeoColors.textDark, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
