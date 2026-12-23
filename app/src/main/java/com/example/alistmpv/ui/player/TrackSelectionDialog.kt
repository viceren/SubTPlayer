package com.example.alistmpv.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.alistmpv.player.MPVView

/** 轨道选择对话框（对应原版音轨/字幕选择 UI）。 */
@Composable
fun TrackSelectionDialog(
    tracks: List<MPVView.TrackInfo>,
    onSelect: (MPVView.TrackInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            LazyColumn(modifier = Modifier.padding(12.dp)) {
                item {
                    Text("轨道选择", style = MaterialTheme.typography.titleMedium)
                }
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
                            text = "[${track.type}] ${track.title.ifBlank { track.codec }} ${track.lang}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (track.selected) Color(0xFF80CBC4) else Color.Unspecified
                        )
                    }
                }
            }
        }
    }
}
