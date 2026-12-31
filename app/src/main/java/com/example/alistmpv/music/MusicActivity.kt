package com.example.alistmpv.music

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

data class SongRow(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri
)

/** 本地音乐库（对应原版 musiclc 本地音乐页的精简实现：MediaStore 扫描 + Media3 播放）。 */
class MusicActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NeoContent { MusicScreen() } }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(android.content.Intent(context, MusicActivity::class.java))
        }
    }
}

private fun audioPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

private fun querySongs(context: Context): List<SongRow> {
    val out = ArrayList<SongRow>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DISPLAY_NAME
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, selection, null, sort
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val title = c.getString(titleCol)?.takeIf { it.isNotBlank() }
                    ?: c.getString(nameCol).orEmpty()
                out.add(
                    SongRow(
                        id = id,
                        title = title,
                        artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty(),
                        durationMs = c.getLong(durCol),
                        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    )
                )
            }
        }
    }
    return out
}

private fun fmtMs(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    return "%02d:%02d".format(total / 60, total % 60)
}

@Composable
private fun MusicScreen() {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
        )
    }
    var reload by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        reload++
    }
    LaunchedEffect(granted) {
        if (!granted) runCatching { launcher.launch(audioPermission()) }
    }

    var songs by remember { mutableStateOf<List<SongRow>>(emptyList()) }
    var scanError by remember { mutableStateOf("") }
    LaunchedEffect(granted, reload) {
        if (granted) {
            runCatching { withContext(Dispatchers.IO) { querySongs(context) } }
                .onSuccess { songs = it; scanError = "" }
                .onFailure { scanError = NeoL10n.t(context, "扫描失败: ${it.message}", "Scan failed: ${it.message}") }
        }
    }

    var controller by remember { mutableStateOf<MediaController?>(null) }
    var nowTitle by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf(0L) }
    var serviceStatus by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val appContext = context.applicationContext
        val token = SessionToken(appContext, ComponentName(appContext, MusicService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        val c = withContext(Dispatchers.IO) { runCatching { future.get() }.getOrNull() }
        if (c == null) {
            serviceStatus = NeoL10n.t(context, "无法连接 MusicService", "Unable to connect MusicService")
            return@LaunchedEffect
        }
        if (!isActive) { runCatching { c.release() }; return@LaunchedEffect }
        controller = c
        try {
            serviceStatus = NeoL10n.t(context, "MusicService 已连接", "MusicService connected")
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                }
            })
            while (isActive) {
                val item = c.currentMediaItem
                nowTitle = item?.mediaMetadata?.title?.toString()
                    ?: item?.localConfiguration?.uri?.lastPathSegment
                    ?: NeoL10n.t(context, "未播放", "Not playing")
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

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(L("本地音乐", "Local Music"), style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(nowTitle.ifBlank { L("未播放", "Not playing") }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    L("${fmtMs(posMs)} / ${fmtMs(durMs)}  ·  ${if (playing) "播放中" else "已暂停"}  ·  $serviceStatus  ·  曲目 ${songs.size}", "${fmtMs(posMs)} / ${fmtMs(durMs)}  ·  ${if (playing) "Playing" else "Paused"}  ·  $serviceStatus  ·  ${songs.size} tracks"),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val c = controller ?: return@Button
                        if (c.isPlaying) c.pause() else if (c.mediaItemCount == 0 && songs.isNotEmpty()) {
                            c.setMediaItems(songs.toMediaItems(), 0, 0L); c.prepare(); c.play()
                        } else c.play()
                    }) { Text(if (playing) L("暂停", "Pause") else L("播放", "Play")) }
                    Button(onClick = { controller?.seekToPreviousMediaItem() }) { Text(L("上一首", "Previous")) }
                    Button(onClick = { controller?.seekToNextMediaItem() }) { Text(L("下一首", "Next")) }
                    Button(onClick = { controller?.stop(); controller?.clearMediaItems() }) { Text(L("停止", "Stop")) }
                }
            }
        }
        if (!granted) {
            Text(L("需要音频读取权限（READ_MEDIA_AUDIO）才能扫描本地音乐", "READ_MEDIA_AUDIO permission is required to scan local music"), style = MaterialTheme.typography.bodyMedium)
        }
        if (scanError.isNotBlank()) Text(scanError, color = MaterialTheme.colorScheme.error)
        if (granted && songs.isEmpty()) {
            Text(L("未发现本地音频文件（MediaStore 为空）", "No local audio files found (MediaStore is empty)"), style = MaterialTheme.typography.bodySmall)
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            itemsIndexed(songs, key = { _, s -> s.id }) { index, s ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable {
                            val c = controller ?: return@clickable
                            c.setMediaItems(songs.toMediaItems(), index, 0L)
                            c.prepare()
                            c.play()
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (s.artist.isNotBlank()) {
                            Text(s.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                    }
                    Text(fmtMs(s.durationMs), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

private fun List<SongRow>.toMediaItems(): List<MediaItem> = map { s ->
    MediaItem.Builder()
        .setUri(s.uri)
        .setMediaId(s.id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(s.title)
                .setArtist(s.artist)
                .build()
        )
        .build()
}
