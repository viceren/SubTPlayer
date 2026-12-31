package com.example.alistmpv.ui.neoplayer

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.alistmpv.music.MusicService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@Composable
fun MusicTab(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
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
    var songs by remember { mutableStateOf<List<NeoSong>>(emptyList()) }
    LaunchedEffect(granted, reload) {
        if (granted) songs = withContext(Dispatchers.IO) { queryNeoSongs(context) }
    }
    val tabs = listOf(L("歌曲", "Songs"), L("专辑", "Albums"), L("歌手", "Artists"), L("流派", "Genres"), L("列表", "Playlists"), L("文件夹", "Folders"))
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabCounts = remember(songs) {
        listOf(
            songs.size,
        songs.map { it.album.ifBlank { NeoL10n.t(context, "未知专辑", "Unknown album") } }.distinct().size,
        songs.map { it.artist.ifBlank { NeoL10n.t(context, "未知歌手", "Unknown artist") } }.distinct().size,
            0,
            0,
            songs.map { it.folder }.distinct().size
        )
    }

    // 迷你播放器：MediaController 连接 MusicService
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var nowTitle by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val appContext = context.applicationContext
        val token = SessionToken(appContext, ComponentName(appContext, MusicService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        val c = withContext(Dispatchers.IO) { runCatching { future.get() }.getOrNull() } ?: return@LaunchedEffect
        if (!isActive) { runCatching { c.release() }; return@LaunchedEffect }
        controller = c
        try {
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                }
            })
            while (isActive) {
                val item = c.currentMediaItem
                nowTitle = item?.mediaMetadata?.title?.toString()
                    ?: item?.localConfiguration?.uri?.lastPathSegment
                    ?: ""
                playing = c.isPlaying
                posMs = c.currentPosition.coerceAtLeast(0L)
                durMs = c.duration.takeIf { it > 0 } ?: 0L
                delay(500)
            }
        } finally {
            runCatching { c.release() }
            if (controller === c) controller = null
        }
    }

    // 定时关闭（原版音乐页 Timer 图标）：倒计时结束暂停播放
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var sleepMinutesSel by remember { mutableIntStateOf(0) }
    var sleepSession by remember { mutableIntStateOf(0) }
    var showSleepDialog by remember { mutableStateOf(false) }
    LaunchedEffect(sleepSession) {
        val hadTimer = sleepRemainingSec > 0
        while (sleepRemainingSec > 0) {
            delay(1000)
            sleepRemainingSec--
        }
        if (hadTimer) {
            controller?.pause()
            sleepMinutesSel = 0
        }
    }

    fun playSongs(list: List<NeoSong>, index: Int) {
        val c = controller ?: return
        c.setMediaItems(list.map { s ->
            MediaItem.Builder()
                .setUri(s.uri)
                .setMediaId(s.id.toString())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(s.title).setArtist(s.artist).setAlbumTitle(s.album).build())
                .build()
        }, index, 0L)
        c.prepare()
        c.play()
    }

    Column(Modifier.fillMaxSize()) {
        val narrowMusic = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 340
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = if (narrowMusic) 12.dp else 32.dp, end = if (narrowMusic) 4.dp else 8.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoTitle(L("本地音乐", "Local Music"), dropdown = true, titleSize = 24.sp)
            Spacer(Modifier.weight(1f))
            NeoTopIcon(Icons.Filled.Sort, L("排序", "Sort"))
            NeoTopIcon(
                Icons.Filled.Timer,
            if (sleepRemainingSec > 0) L("定时关闭 ${formatDurationShort(sleepRemainingSec * 1000L)}", "Sleep timer ${formatDurationShort(sleepRemainingSec * 1000L)}") else L("定时关闭", "Sleep timer")
            ) { showSleepDialog = true }
            NeoTopIcon(Icons.Filled.Search, L("搜索", "Search"))
            NeoTopIcon(Icons.Filled.Settings, L("设置", "Settings"), onClick = onOpenSettings)
        }
        MusicCategoryTabBar(
            tabs = tabs,
            selectedIndex = tabIndex,
            narrow = narrowMusic,
            onSelect = { tabIndex = it }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                tabIndex == 4 -> PlaylistPanel(songs) { list, idx -> playSongs(list, idx) }
                tabIndex == 0 && songs.isNotEmpty() -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 26.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    itemsIndexed(songs, key = { _, s -> s.id }) { index, s ->
                    MusicRow(s.title, s.artist.ifBlank { L("未知歌手", "Unknown artist") }, s.durationMs) { playSongs(songs, index) }
                    }
                }
            tabIndex == 1 && songs.isNotEmpty() -> GroupList(songs.groupBy { it.album.ifBlank { L("未知专辑", "Unknown album") } }) { list, idx ->
                    playSongs(list, idx)
                }
            tabIndex == 2 && songs.isNotEmpty() -> GroupList(songs.groupBy { it.artist.ifBlank { L("未知歌手", "Unknown artist") } }) { list, idx ->
                    playSongs(list, idx)
                }
            tabIndex == 3 && songs.isNotEmpty() -> GroupList(songs.groupBy { L("未知流派", "Unknown genre") }) { list, idx -> playSongs(list, idx) }
                tabIndex == 5 && songs.isNotEmpty() -> GroupList(songs.groupBy { it.folder }) { list, idx -> playSongs(list, idx) }
                else -> EmptyMusic(onScan = { reload++ })
            }
        }
        // 底部迷你播放器
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 12.dp, bottom = 12.dp, top = 4.dp)
                .clickable { com.example.alistmpv.music.MusicPlayerActivity.start(context) }
                .height(58.dp)
                .shadow(6.dp, RoundedCornerShape(29.dp))
                .clip(RoundedCornerShape(29.dp))
                .background(NeoColors.card)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color0xE2E5F4),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color0xFF74777F, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                nowTitle.ifBlank { L("未播放", "Not playing") },
                    fontSize = 13.sp,
                    color = if (nowTitle.isBlank()) NeoColors.textSecondary else NeoColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (nowTitle.isNotBlank() && durMs > 0) {
                    val base = "${formatDurationShort(posMs)} / ${formatDurationShort(durMs)}"
                    Text(
                if (sleepRemainingSec > 0) L("$base · 定时关闭 ${formatDurationShort(sleepRemainingSec * 1000L)}", "$base · Sleep timer ${formatDurationShort(sleepRemainingSec * 1000L)}") else base,
                        fontSize = 11.sp, color = NeoColors.textMuted
                    )
                }
            }
            IconButton(onClick = {
                val c = controller ?: return@IconButton
                if (c.isPlaying) c.pause()
                else if (c.mediaItemCount == 0 && songs.isNotEmpty()) playSongs(songs, 0)
                else c.play()
            }) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playing) L("暂停", "Pause") else L("播放", "Play"),
                    tint = NeoColors.textDark
                )
            }
            IconButton(onClick = { controller?.seekToNextMediaItem() }) {
                Icon(Icons.Filled.SkipNext, contentDescription = L("下一首", "Next"), tint = NeoColors.textDark)
            }
        }
    }

    if (showSleepDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSleepDialog = false },
        title = { Text(L("定时关闭", "Sleep timer"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                listOf(0 to L("关闭定时", "Off"), 10 to L("10 分钟后暂停", "Pause after 10 min"), 20 to L("20 分钟后暂停", "Pause after 20 min"), 30 to L("30 分钟后暂停", "Pause after 30 min"), 45 to L("45 分钟后暂停", "Pause after 45 min"), 60 to L("60 分钟后暂停", "Pause after 60 min")).forEach { (minutes, label) ->
                        val selected = minutes == sleepMinutesSel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) NeoColors.navSelected else Color.Transparent)
                                .clickable {
                                    sleepRemainingSec = minutes * 60
                                    sleepMinutesSel = minutes
                                    sleepSession++
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 13.sp, color = if (selected) NeoColors.title else NeoColors.textDark, modifier = Modifier.weight(1f))
                            if (selected) Text("✓", fontSize = 13.sp, color = NeoColors.title)
                        }
                    }
                    if (sleepRemainingSec > 0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                    L("剩余 ${formatDurationShort(sleepRemainingSec * 1000L)}", "Remaining ${formatDurationShort(sleepRemainingSec * 1000L)}"),
                            fontSize = 11.sp,
                            color = NeoColors.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showSleepDialog = false }) {
                    Text(L("取消", "Cancel"), color = NeoColors.title)
                }
            },
            containerColor = NeoColors.bg
        )
    }
}

@Composable
private fun MusicCategoryTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    narrow: Boolean,
    onSelect: (Int) -> Unit
) {
    val itemContent: @Composable (Int, Modifier) -> Unit = { i, itemModifier ->
        val selected = i == selectedIndex
        Column(
            modifier = itemModifier.clickable { onSelect(i) }.padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                tabs[i],
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) NeoColors.title else NeoColors.textSecondary,
                maxLines = 1,
                softWrap = false
            )
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .width(if (narrow) 24.dp else 28.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (selected) NeoColors.title else Color.Transparent)
            )
        }
    }
    if (narrow) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp)) {
            tabs.forEachIndexed { i, _ ->
                itemContent(i, Modifier.widthIn(min = 54.dp))
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            tabs.forEachIndexed { i, _ ->
                itemContent(i, Modifier.weight(1f))
            }
        }
    }
}

private val Color0xE2E5F4 = androidx.compose.ui.graphics.Color(0xFFE2E5F4)
private val Color0xFF74777F = androidx.compose.ui.graphics.Color(0xFF74777F)

@Composable
private fun MusicRow(title: String, subtitle: String, durationMs: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, fontSize = 12.sp, color = NeoColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(formatDurationShort(durationMs), fontSize = 12.sp, color = NeoColors.textMuted)
    }
}

@Composable
private fun GroupList(groups: Map<String, List<NeoSong>>, onPick: (List<NeoSong>, Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 26.dp, end = 20.dp, top = 12.dp, bottom = 12.dp)
    ) {
        items(groups.keys.toList()) { key ->
            val list = groups[key].orEmpty()
            MusicRow(key, L("${list.size} 首歌曲", "${list.size} songs"), 0L) { onPick(list, 0) }
        }
    }
}

@Composable
private fun EmptyMusic(onScan: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(88.dp).clip(CircleShape).background(NeoColors.badge),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFF5B6591), modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(20.dp))
                Text(L("暂无歌曲", "No songs"), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
        Spacer(Modifier.height(10.dp))
        Text(L("暂无本地音乐内容，可点击下方按钮重新扫描曲库。", "No local music found. Tap below to rescan your library."), fontSize = 13.sp, color = NeoColors.textSecondary)
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onScan,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeoColors.navSelected, contentColor = NeoColors.textDark),
            modifier = Modifier.height(48.dp)
        ) {
            Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
                Text(L("扫描曲库", "Scan library"), fontSize = 13.sp)
        }
    }
}

@Composable
private fun PlaylistPlaceholder() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(L("还没有播放列表", "No playlists yet"), fontSize = 18.sp, fontWeight = FontWeight.Medium, color = NeoColors.textDark)
        Spacer(Modifier.height(8.dp))
        Text(L("创建的播放列表会显示在这里", "Playlists you create will appear here"), fontSize = 13.sp, color = NeoColors.textSecondary)
    }
}
