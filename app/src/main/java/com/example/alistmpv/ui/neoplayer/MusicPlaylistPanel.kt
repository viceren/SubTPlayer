package com.example.alistmpv.ui.neoplayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alistmpv.database.MusicPlaylistDao
import com.example.alistmpv.database.MusicPlaylistEntity
import com.example.alistmpv.database.MusicPlaylistSongEntity
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** 音乐歌单面板（对应原版「列表」页签与「我的 → 播放列表」）：持久化于 Room。 */
@Composable
fun PlaylistPanel(
    allSongs: List<NeoSong>,
    initialPlaylistId: Long? = null,
    onPlay: (List<NeoSong>, Int) -> Unit
) {
    val dao: MusicPlaylistDao = GlobalContext.get().get()
    val scope = rememberCoroutineScope()
    val playlists by dao.playlistSummaries().collectAsState(initial = emptyList())
    var newName by remember { mutableStateOf("") }
    var selectedId by remember(initialPlaylistId) { mutableStateOf(initialPlaylistId) }
    var showPicker by remember { mutableStateOf(false) }

    val openPlaylist = playlists.firstOrNull { it.id == selectedId }
    if (openPlaylist != null) {
        val list by dao.songs(openPlaylist.id).collectAsState(initial = emptyList())
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selectedId = null }) { Text(L("← 返回", "← Back"), maxLines = 1, softWrap = false) }
                Text(openPlaylist.name, fontSize = 20.sp, modifier = Modifier.weight(1f), color = NeoColors.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { scope.launch { dao.deletePlaylist(openPlaylist.id); dao.deleteSongsOf(openPlaylist.id); selectedId = null } }) { Text(L("删除歌单", "Delete playlist"), maxLines = 1, softWrap = false) }
            }
                    Button(onClick = { showPicker = !showPicker }) { Text(if (showPicker) L("收起添加歌曲", "Hide song picker") else L("从曲库添加歌曲", "Add songs from library")) }
            if (showPicker) {
                if (allSongs.isEmpty()) {
                    Text(
                        L("曲库暂无歌曲，请先到音乐页完成本地音乐扫描", "No songs in library; scan local music on the Music page first"),
                        fontSize = 13.sp,
                        color = NeoColors.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(0.6f)) {
                        items(allSongs.take(200), key = { it.id }) { s ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    scope.launch {
                                        dao.upsertSong(
                                            MusicPlaylistSongEntity(
                                                playlistId = openPlaylist.id, audioId = s.id, title = s.title,
                                                artist = s.artist, uri = s.uri.toString(), durationMs = s.durationMs
                                            )
                                        )
                                    }
                                }.padding(vertical = 8.dp)
                            ) { Text("+ ${s.title}", fontSize = 15.sp, color = NeoColors.textDark) }
                        }
                    }
                }
            }
            if (list.isEmpty()) {
                    Text(L("歌单暂无歌曲，点击上方按钮添加", "No songs in this playlist; tap the button above to add"), fontSize = 14.sp, color = NeoColors.textSecondary, modifier = Modifier.padding(top = 12.dp))
            } else {
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    itemsIndexed(list, key = { _, item -> item.id }) { index, item ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                val ns = list.map { MusicPlaylistPanelBridge.toNeoSong(it) }
                                onPlay(ns, index)
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, fontSize = 17.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.artist.isNotBlank()) Text(item.artist, fontSize = 12.sp, color = NeoColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { scope.launch { dao.deleteSong(item.id) } }) { Text(L("移除", "Remove"), maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text(L("播放列表", "Playlists"), fontSize = 22.sp, color = NeoColors.title)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newName, { newName = it }, placeholder = { Text(L("新歌单名称", "New playlist name")) }, modifier = Modifier.weight(1f), singleLine = true)
                Button(enabled = newName.isNotBlank(), onClick = {
                    val name = newName.trim()
                    newName = ""
                    scope.launch { dao.upsertPlaylist(MusicPlaylistEntity(name = name)) }
                }) { Text(L("创建", "Create"), maxLines = 1, softWrap = false) }
            }
            if (playlists.isEmpty()) {
                Text(L("还没有播放列表，创建的播放列表会显示在这里", "No playlists yet; playlists you create will appear here"), fontSize = 14.sp, color = NeoColors.textSecondary)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(playlists, key = { it.id }) { p ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selectedId = p.id }.padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("▶ ${p.name}", fontSize = 18.sp, color = NeoColors.textDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(L("${p.songCount} 首歌曲", "${p.songCount} songs"), fontSize = 12.sp, color = NeoColors.textSecondary)
                        }
                        Text(">", fontSize = 18.sp, color = NeoColors.textSecondary)
                    }
                }
            }
        }
    }
}

object MusicPlaylistPanelBridge {
    fun toNeoSong(e: MusicPlaylistSongEntity): NeoSong = NeoSong(
        id = e.audioId, title = e.title, artist = e.artist, album = "", folder = "",
        durationMs = e.durationMs, uri = android.net.Uri.parse(e.uri)
    )
}
