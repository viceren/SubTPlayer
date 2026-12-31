package com.example.alistmpv.music

import android.content.ComponentName
import android.os.Bundle
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.alistmpv.ui.neoplayer.NeoColors
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import com.example.alistmpv.ui.neoplayer.NeoSubActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 音乐全屏播放页（封面 + 歌词 + 进度 + 播放模式 + 队列）。 */
class MusicPlayerActivity : NeoSubActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent { MusicPlayerScreen(onBack = { finish() }) }
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, MusicPlayerActivity::class.java))
        }
    }
}

@Composable
private fun MusicPlayerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf(0L) }
    var lyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricStatus by remember { mutableStateOf("") }
    var onlineHits by remember { mutableStateOf<List<OnlineLyrics.LyricHit>>(emptyList()) }
    var showOnlineLyrics by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var shuffle by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    BackHandler {
        if (showQueue) showQueue = false else onBack()
    }

    LaunchedEffect(Unit) {
        val appContext = context.applicationContext
        val token = SessionToken(appContext, ComponentName(appContext, MusicService::class.java))
        val c = withContext(Dispatchers.IO) { runCatching { MediaController.Builder(appContext, token).buildAsync().get() }.getOrNull() }
            ?: return@LaunchedEffect
        if (!isActive) { runCatching { c.release() }; return@LaunchedEffect }
        controller = c
        try {
            while (isActive) {
                val item = c.currentMediaItem
                title = item?.mediaMetadata?.title?.toString() ?: NeoL10n.t(context, "未播放", "Not playing")
                artist = item?.mediaMetadata?.artist?.toString().orEmpty()
                playing = c.isPlaying
                posMs = c.currentPosition.coerceAtLeast(0L)
                durMs = c.duration.takeIf { it > 0 } ?: 0L
                repeatMode = c.repeatMode
                shuffle = c.shuffleModeEnabled
                queue = (0 until c.mediaItemCount).mapNotNull { c.getMediaItemAt(it) }
                delay(250)
            }
        } finally {
            runCatching { c.release() }
            if (controller === c) controller = null
        }
    }

    LaunchedEffect(controller, title, artist) {
        val c = controller ?: return@LaunchedEffect
        val uri = c.currentMediaItem?.localConfiguration?.uri
        lyrics = LocalLyrics.loadForAudio(context, uri, title)
        lyricStatus = ""
    }

    val activeLine = LocalLyrics.activeIndex(lyrics, posMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF3A3C64), Color(0xFFFAF8FE))
                )
            )
    ) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("返回", "Back"), tint = NeoColors.title)
                }
                Text(L("正在播放", "Now playing"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = NeoColors.title, modifier = Modifier.weight(1f))
                Text(L("队列 ${queue.size}", "Queue ${queue.size}"), fontSize = 14.sp, color = NeoColors.title,
                    modifier = Modifier.clickable { showQueue = !showQueue }.padding(8.dp))
                Text(L("在线歌词", "Online lyrics"), fontSize = 14.sp, color = NeoColors.title,
                    modifier = Modifier.clickable { showOnlineLyrics = !showOnlineLyrics }.padding(8.dp))
            }

            // 封面占位
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFE4E8F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NeoColors.logo, modifier = Modifier.size(96.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(title.ifBlank { L("未播放", "Not playing") }, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = NeoColors.textDark, maxLines = 1, modifier = Modifier.fillMaxWidth())
            Text(artist.ifBlank { L("未知歌手", "Unknown artist") }, fontSize = 15.sp, color = NeoColors.textSecondary, maxLines = 1)

            // 歌词区
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
                if (lyrics.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            L("未找到同名 .lrc 歌词文件\n点击右上角「在线歌词」搜索", "No matching .lrc file found\nTap \"Online lyrics\" at the top right to search"),
                            fontSize = 14.sp, color = NeoColors.textMuted, textAlign = TextAlign.Center
                        )
                        Button(onClick = {
                            scope.launch {
                                lyricStatus = NeoL10n.t(context, "正在搜索在线歌词…", "Searching online lyrics…")
                                onlineHits = OnlineLyrics.search(title, artist)
                                lyricStatus = if (onlineHits.isEmpty()) NeoL10n.t(context, "未找到在线歌词", "No online lyrics found") else NeoL10n.t(context, "找到 ${onlineHits.size} 条在线歌词", "Found ${onlineHits.size} online lyrics")
                                if (onlineHits.isNotEmpty()) {
                                    lyrics = LocalLyrics.parse(onlineHits[0].lrc)
                                    showOnlineLyrics = true
                                }
                            }
                        }, modifier = Modifier.padding(top = 12.dp)) { Text(L("搜索在线歌词", "Search online lyrics"), fontSize = 13.sp) }
                        if (lyricStatus.isNotBlank()) Text(lyricStatus, fontSize = 12.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(top = 6.dp))
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        itemsIndexed(lyrics, key = { i, l -> "$i-${l.timeMs}" }) { i, l ->
                            val active = i == activeLine
                            Text(
                                l.text,
                                fontSize = if (active) 20.sp else 16.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) NeoColors.title else NeoColors.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { controller?.seekTo(l.timeMs) }
                                    .padding(vertical = 8.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }
            }

            // 进度条
            Column {
                Slider(
                    value = if (durMs > 0) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f,
                    onValueChange = { f -> controller?.seekTo((f * durMs).toLong()) }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(LocalLyrics.formatStamp(posMs), fontSize = 12.sp, color = NeoColors.textSecondary)
                    Text(LocalLyrics.formatStamp(durMs), fontSize = 12.sp, color = NeoColors.textSecondary)
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { controller?.shuffleModeEnabled = !shuffle }) {
                    Icon(Icons.Filled.Shuffle, contentDescription = L("随机", "Shuffle"), tint = if (shuffle) NeoColors.title else NeoColors.textMuted)
                }
                IconButton(onClick = { controller?.seekToPreviousMediaItem() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = L("上一首", "Previous"), tint = NeoColors.textDark, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(NeoColors.title)
                        .clickable { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) L("暂停", "Pause") else L("播放", "Play"),
                        tint = Color.White, modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { controller?.seekToNextMediaItem() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = L("下一首", "Next"), tint = NeoColors.textDark, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = {
                    controller?.repeatMode = when (repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                        Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                        else -> Player.REPEAT_MODE_OFF
                    }
                }) {
                    Icon(Icons.Filled.Repeat, contentDescription = L("循环", "Repeat"), tint = if (repeatMode != Player.REPEAT_MODE_OFF) NeoColors.title else NeoColors.textMuted)
                }
            }
        }

        if (showOnlineLyrics) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showOnlineLyrics = false },
                title = { Text(L("在线歌词", "Online lyrics"), color = NeoColors.title) },
                text = {
                    Column {
                        if (lyricStatus.isNotBlank()) Text(lyricStatus, fontSize = 13.sp, color = NeoColors.textSecondary)
                        Button(onClick = {
                            scope.launch {
                                lyricStatus = NeoL10n.t(context, "正在搜索…", "Searching…")
                                onlineHits = OnlineLyrics.search(title, artist)
                                lyricStatus = if (onlineHits.isEmpty()) NeoL10n.t(context, "未找到在线歌词", "No online lyrics found") else NeoL10n.t(context, "找到 ${onlineHits.size} 条", "Found ${onlineHits.size} results")
                            }
                        }) { Text(L("搜索「$title」", "Search \"$title\"")) }
                        LazyColumn {
                            items(onlineHits, key = { it.title + it.artist }) { hit ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        lyrics = LocalLyrics.parse(hit.lrc)
                                        showOnlineLyrics = false
                                    }.padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(hit.title, fontSize = 16.sp)
                                        Text(hit.artist, fontSize = 12.sp, color = NeoColors.textMuted)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { androidx.compose.material3.TextButton(onClick = { showOnlineLyrics = false }) { Text(L("关闭", "Close")) } }
            )
        }

        if (showQueue) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(380.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(NeoColors.bg)
                    .padding(16.dp)
            ) {
                Column {
                    Text(L("播放队列 (${queue.size})", "Queue (${queue.size})"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NeoColors.title)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn {
                        itemsIndexed(queue, key = { i, _ -> i }) { i, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { controller?.seekTo(i, 0L) }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${i + 1}.", fontSize = 13.sp, color = NeoColors.textMuted, modifier = Modifier.width(32.dp))
                                Text(item.mediaMetadata.title?.toString().orEmpty(), fontSize = 16.sp, color = NeoColors.textDark, maxLines = 1, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
