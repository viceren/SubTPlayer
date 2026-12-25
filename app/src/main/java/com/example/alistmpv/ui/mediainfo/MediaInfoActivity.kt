package com.example.alistmpv.ui.mediainfo

import android.content.Context
import android.content.Intent
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 媒体信息页（M9）：使用 MediaExtractor / MediaMetadataRetriever 解析容器、视频、音频与元数据，
 * 支持本地文件、content URI 与网络 URL。
 */
class MediaInfoActivity : com.example.alistmpv.ui.neoplayer.NeoSubActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialPath = intent.getStringExtra(EXTRA_PATH).orEmpty()
        setContent {
            NeoContent {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var path by remember { mutableStateOf(initialPath) }
                var info by remember { mutableStateOf("正在探测…") }
                var busy by remember { mutableStateOf(false) }

                suspend fun probeNow(target: String) {
                    if (target.isBlank()) {
                        info = "请输入媒体路径或 URL"
                        return
                    }
                    busy = true
                    info = withContext(Dispatchers.IO) { probe(context, target.trim()) }
                    busy = false
                }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (initialPath.isNotBlank()) probeNow(initialPath)
                    else info = "请输入媒体路径或 URL（也可从播放器工具栏打开当前媒体）"
                }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("媒体信息", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = path,
                        onValueChange = { path = it },
                        label = { Text("媒体路径或 URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        enabled = !busy,
                        onClick = { scope.launch { probeNow(path) } }
                    ) { Text(if (busy) "探测中…" else "探测媒体") }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(info, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_PATH = "path"

        fun start(context: Context, path: String) {
            context.startActivity(Intent(context, MediaInfoActivity::class.java).putExtra(EXTRA_PATH, path))
        }

        /** 纯解析函数（MediaExtractor + MediaMetadataRetriever）。 */
        internal fun probe(context: Context, target: String): String {
            val sb = StringBuilder()
            sb.append("目标: ").append(target.take(180)).append('\n')
            val isHttp = target.startsWith("http://", true) || target.startsWith("https://", true) || target.startsWith("rtmp", true)
            val isContent = target.startsWith("content://", true)
            if (!isHttp) {
                val uri = if (isContent) Uri.parse(target) else Uri.fromFile(File(target))
                if (!isContent) {
                    val f = File(target)
                    sb.append("文件存在: ").append(f.exists()).append('\n')
                    if (f.exists()) sb.append("大小: ").append(formatSize(f.length())).append('\n')
                }
            }

            val mmr = MediaMetadataRetriever()
            try {
                runCatching {
                    when {
                        isHttp -> mmr.setDataSource(target, HashMap())
                        isContent -> mmr.setDataSource(context, Uri.parse(target))
                        else -> mmr.setDataSource(target)
                    }
                }.onFailure { sb.append("MetadataRetriever: ").append(it.message).append('\n') }

                val metaEntries = listOf(
                    "时长" to MediaMetadataRetriever.METADATA_KEY_DURATION,
                    "码率(bps)" to MediaMetadataRetriever.METADATA_KEY_BITRATE,
                    "MIME" to MediaMetadataRetriever.METADATA_KEY_MIMETYPE,
                    "宽度" to MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH,
                    "高度" to MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT,
                    "旋转角" to MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION,
                    "帧率(fps)" to MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE,
                    "标题" to MediaMetadataRetriever.METADATA_KEY_TITLE,
                    "艺术家" to MediaMetadataRetriever.METADATA_KEY_ARTIST,
                    "专辑" to MediaMetadataRetriever.METADATA_KEY_ALBUM,
                    "编码日期" to MediaMetadataRetriever.METADATA_KEY_DATE
                )
                val metaOut = StringBuilder()
                for ((label, key) in metaEntries) {
                    val v = runCatching { mmr.extractMetadata(key) }.getOrNull()
                    if (!v.isNullOrBlank()) {
                        val shown = when (label) {
                            "时长" -> "${v.toLongOrNull()?.let { "${it / 1000}s (${it} ms)" } ?: v}"
                            "码率(bps)" -> "${v.toLongOrNull()?.let { "${it / 1000} kbps" } ?: v}"
                            "宽度" -> "${v} px"
                            "高度" -> "${v} px"
                            else -> v
                        }
                        metaOut.append(label).append(": ").append(shown).append('\n')
                    }
                }
                if (metaOut.isNotEmpty()) sb.append("\n【元数据】\n").append(metaOut)

                val hasVideo = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                sb.append("含视频流: ").append(if (hasVideo) "是" else "否").append('\n')
            } catch (t: Throwable) {
                sb.append("MetadataRetriever 异常: ").append(t.message).append('\n')
            } finally {
                runCatching { mmr.release() }
            }

            // MediaExtractor 轨道级信息（本地文件与 content URI）
            val extractor = MediaExtractor()
            try {
                val srcOk = runCatching {
                    when {
                        isHttp -> extractor.setDataSource(target, HashMap())
                        isContent -> extractor.setDataSource(context, Uri.parse(target), null)
                        else -> extractor.setDataSource(target)
                    }
                }
                srcOk.onFailure { sb.append("MediaExtractor 数据源失败: ").append(it.message).append('\n') }
                if (srcOk.isSuccess) {
                    sb.append("\n【轨道（共 ").append(extractor.trackCount).append(" 条）】\n")
                    for (i in 0 until extractor.trackCount) {
                        val fmt: MediaFormat = runCatching { extractor.getTrackFormat(i) }.getOrNull() ?: continue
                        val mime = runCatching { fmt.getString(MediaFormat.KEY_MIME) }.getOrNull().orEmpty()
                        sb.append("Track ").append(i + 1).append(": ").append(mime).append('\n')
                        appendFormat(sb, fmt, mime)
                    }
                }
            } catch (t: Throwable) {
                sb.append("MediaExtractor 异常: ").append(t.message).append('\n')
            } finally {
                runCatching { extractor.release() }
            }
            return sb.toString()
        }

        private fun appendFormat(sb: StringBuilder, fmt: MediaFormat, mime: String) {
            val keys = if (mime.startsWith("video/")) listOf(
                MediaFormat.KEY_WIDTH to "宽", MediaFormat.KEY_HEIGHT to "高",
                MediaFormat.KEY_FRAME_RATE to "帧率", MediaFormat.KEY_BIT_RATE to "码率",
                MediaFormat.KEY_BITRATE_MODE to "码率模式", MediaFormat.KEY_PROFILE to "Profile",
                MediaFormat.KEY_LEVEL to "Level", MediaFormat.KEY_ROTATION to "旋转"
            ) else if (mime.startsWith("audio/")) listOf(
                MediaFormat.KEY_SAMPLE_RATE to "采样率", MediaFormat.KEY_CHANNEL_COUNT to "声道",
                MediaFormat.KEY_BIT_RATE to "码率", MediaFormat.KEY_MAX_INPUT_SIZE to "最大输入缓冲"
            ) else listOf(MediaFormat.KEY_BIT_RATE to "码率", MediaFormat.KEY_LANGUAGE to "语言")

            val parts = mutableListOf<String>()
            for ((k, label) in keys) {
                runCatching { if (fmt.containsKey(k)) parts.add("$label=${fmt.getString(k)}") }
            }
            // 部分格式字段是 Integer，getString 可能抛异常，再按 int/long 读取
            for ((k, label) in keys) {
                if (parts.any { it.startsWith("$label=") }) continue
                runCatching {
                    if (fmt.containsKey(k)) {
                        val v = fmt.getInteger(k)
                        parts.add("$label=$v")
                    }
                }
                runCatching {
                    if (fmt.containsKey(k) && parts.none { it.startsWith("$label=") }) {
                        val v = fmt.getLong(k)
                        parts.add("$label=$v")
                    }
                }
            }
            if (parts.isNotEmpty()) sb.append("  ").append(parts.joinToString("  ")).append('\n')
        }

        private fun formatSize(bytes: Long): String = when {
            bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
            else -> "$bytes B"
        }
    }
}
