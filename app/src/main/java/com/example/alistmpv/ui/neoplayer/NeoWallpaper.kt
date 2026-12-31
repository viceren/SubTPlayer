package com.example.alistmpv.ui.neoplayer

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.alistmpv.prefs.AppText

/** 壁纸主题预设（均保持浅色系，保证首页深色文字可读）。 */
data class NeoWallpaperPreset(val key: String, val label: String, val labelEn: String, val colors: List<Color>) {
    val localizedLabel: String get() = AppText.t(label, labelEn)
}

val NeoWallpaperPresets = listOf(
    NeoWallpaperPreset("default", "默认（淡紫纯色）", "Default (solid lavender)", listOf(NeoColors.bg, NeoColors.bg)),
    NeoWallpaperPreset("lavender", "薰衣草", "Lavender", listOf(Color(0xFFE6E0FF), Color(0xFFF3EFFF), Color(0xFFE4EDFF))),
    NeoWallpaperPreset("peach", "蜜桃", "Peach", listOf(Color(0xFFFFE7DC), Color(0xFFFFF3EA), Color(0xFFFDE7F0))),
    NeoWallpaperPreset("mint", "薄荷", "Mint", listOf(Color(0xFFDFF5EA), Color(0xFFF1FBF5), Color(0xFFE3F1FF))),
    NeoWallpaperPreset("ocean", "海盐", "Sea salt", listOf(Color(0xFFDDEBFF), Color(0xFFF0F5FF), Color(0xFFE7E4FF)))
)

/** 首页壁纸层：预设渐变 / 相册图片（叠 78% 白纱保证可读性）/ 默认纯色。 */
@Composable
fun NeoWallpaperBackground(wallpaper: String) {
    if (wallpaper.startsWith("uri:")) {
        val context = LocalContext.current
        val uri = remember(wallpaper) { Uri.parse(wallpaper.removePrefix("uri:")) }
        val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, uri) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
        Box(Modifier.fillMaxSize().background(NeoColors.bg)) {
            val b = bmp
            if (b != null) {
                Image(
                    bitmap = b.asImageBitmap(),
                    contentDescription = L("壁纸", "Wallpaper"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.78f)))
        }
        return
    }
    val preset = NeoWallpaperPresets.firstOrNull { it.key == wallpaper } ?: NeoWallpaperPresets.first()
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(preset.colors)))
}

@Composable
fun WallpaperPickerDialog(
    current: String,
    onPick: (String) -> Unit,
    onPickImage: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(L("壁纸主题", "Wallpaper & Theme"), color = NeoColors.title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                NeoWallpaperPresets.forEach { p ->
                    val selected = current == p.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) NeoColors.navSelected else Color.Transparent)
                            .clickable { onPick(p.key) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(p.colors))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(p.localizedLabel, fontSize = 16.sp, color = NeoColors.textDark, modifier = Modifier.weight(1f))
                        if (selected) Text(L("当前", "Current"), fontSize = 13.sp, color = NeoColors.title)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPickImage,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(L("从相册选择图片", "Choose image from gallery"), color = NeoColors.textDark)
                }
                if (current.startsWith("uri:")) {
                    TextButton(onClick = { onPick("default") }, modifier = Modifier.fillMaxWidth()) {
                        Text(L("已使用自定义图片 · 恢复默认", "Using custom image · restore default"), color = NeoColors.title, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(L("完成", "Done"), color = NeoColors.title) } },
        containerColor = NeoColors.bg
    )
}
