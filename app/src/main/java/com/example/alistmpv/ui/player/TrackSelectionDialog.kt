package com.example.alistmpv.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.alistmpv.player.MPVView
import com.example.alistmpv.ui.neoplayer.L
import java.util.Locale

/** 音轨/字幕选择弹窗：音轨与字幕分开显示；字幕页可跳转在线字幕搜索。 */
@Composable
fun TrackSelectionDialog(
    tracks: List<MPVView.TrackInfo>,
    onSelect: (MPVView.TrackInfo) -> Unit,
    onDismiss: () -> Unit,
    title: String = "",
    onSearchSubtitle: (() -> Unit)? = null,
    onTranslateSubtitle: (() -> Unit)? = null
) {
    val shownTitle = when (title) {
        "", "轨道选择" -> L("轨道选择", "Track selection")
        "音轨" -> L("音轨", "Audio tracks")
        "字幕" -> L("字幕", "Subtitles")
        else -> title
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(shownTitle, style = MaterialTheme.typography.titleMedium)
                if (tracks.isEmpty()) {
                    Text(
                        if (title == "音轨") L("无可用音轨", "No audio tracks available") else L("无可用字幕轨道", "No subtitle tracks available"),
                        modifier = Modifier.padding(vertical = 16.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(tracks, key = { "${it.type}-${it.id}" }) { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(track) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = track.selected, onCheckedChange = { onSelect(track) })
                            Text(
                                text = buildString {
                                    append(track.title.ifBlank { track.codec })
                                    if (track.lang.isNotBlank()) append(" · ${track.lang}")
                                    if (track.codec.isNotBlank() && track.title.isNotBlank()) append(" (${track.codec})")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (track.selected) Color(0xFF4C6485) else Color.Unspecified
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (onSearchSubtitle != null || onTranslateSubtitle != null) {
                        Row {
                            if (onSearchSubtitle != null) {
                                TextButton(onClick = onSearchSubtitle) { Text(L("在线字幕", "Online subtitles")) }
                            }
                            if (onTranslateSubtitle != null) {
                                TextButton(onClick = onTranslateSubtitle) { Text(L("翻译字幕", "Translate subtitles")) }
                            }
                        }
                    } else {
                        TextButton(onClick = {}) { Text("") }
                    }
                    TextButton(onClick = onDismiss) { Text(L("关闭", "Close")) }
                }
            }
        }
    }
}

/** 倍速选择弹窗（替代原先点击循环切换）：常用档位 + 逐 0.1 调节（对齐原版速度弹窗）。 */
@Composable
fun SpeedPickerDialog(
    current: Float,
    onPick: (Float) -> Unit,
    onDismiss: () -> Unit,
    onAdjust: (Float) -> Unit = {},
    pitchOn: Boolean = true,
    onPitchChange: (Boolean) -> Unit = {},
    onSetDefault: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null
) {
    var live by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(current) }
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(L("播放速度", "Playback speed"), style = MaterialTheme.typography.titleLarge)
                Text(
                    L("当前 ${String.format(Locale.US, "%.2f", live)}x", "Current ${String.format(Locale.US, "%.2f", live)}x"),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { s ->
                                val selected = kotlin.math.abs(live - s) < 0.01f
                                Card(
                                    modifier = Modifier.weight(1f).clickable { onPick(s) },
                                    colors = androidx.compose.material3.CardDefaults.cardColors(
                                        containerColor = if (selected) Color(0xFFDDE2F7) else Color(0xFFEDEDF5)
                                    )
                                ) {
                                    Text(
                                        "${"%.2f".format(Locale.US, s)}x",
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        color = if (selected) Color(0xFF505D87) else Color(0xFF1B1B1F)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(L("原速播放 · 1.00x", "Normal speed · 1.00x"), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9A9CA6))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(L("启用音高校正", "Enable pitch correction"), style = MaterialTheme.typography.bodyMedium)
                        Text(L("在倍速播放时防止音调变尖或变低", "Prevent pitch shifting at non-1x speeds"), style = MaterialTheme.typography.bodySmall, color = Color(0xFF9A9CA6))
                    }
                    androidx.compose.material3.Switch(checked = pitchOn, onCheckedChange = onPitchChange)
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = {
                        live = (live - 0.1f).coerceAtLeast(0.25f)
                        onAdjust(live)
                    }) { Text("-0.1x") }
                    TextButton(onClick = {
                        live = (live + 0.1f).coerceAtMost(4.0f)
                        onAdjust(live)
                    }) { Text("+0.1x") }
                    TextButton(onClick = onDismiss) { Text(L("关闭", "Close")) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (onSetDefault != null) {
                        TextButton(onClick = onSetDefault) { Text(L("设为默认速度", "Set as default speed")) }
                    } else {
                        TextButton(onClick = {}) { Text("") }
                    }
                    if (onReset != null) {
                        TextButton(onClick = { live = 1.0f; onReset() }) { Text(L("重置", "Reset")) }
                    }
                }
            }
        }
    }
}
