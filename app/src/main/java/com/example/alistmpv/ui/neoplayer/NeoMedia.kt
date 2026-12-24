package com.example.alistmpv.ui.neoplayer

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import java.util.Locale

data class NeoVideo(
    val id: Long,
    val path: String,
    val name: String,
    val size: Long,
    val durationMs: Long,
    val bucketId: Long,
    val bucketName: String,
    val relPath: String,
    val uri: Uri,
    val dateModified: Long = 0L
)

/** 视频 Tab 文件夹排序方式（对应原版右上「排序」图标）。 */
enum class NeoVideoSort(val label: String) {
    NAME_ASC("标题 A → Z"),
    NAME_DESC("标题 Z → A"),
    DATE_DESC("日期（最新）"),
    SIZE_DESC("大小（最大）"),
    COUNT_DESC("视频数量最多"),
    RECENT("最近添加")
}

data class NeoFolder(
    val bucketId: Long,
    val name: String,
    val path: String,
    val videos: List<NeoVideo>
) {
    val totalSize: Long get() = videos.sumOf { it.size }
}

data class NeoSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val folder: String,
    val durationMs: Long,
    val uri: Uri
)

fun queryNeoVideos(context: Context): List<NeoVideo> {
    val out = ArrayList<NeoVideo>()
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DATA,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.SIZE,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.BUCKET_ID,
        MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Video.Media.RELATIVE_PATH,
        MediaStore.Video.Media.DATE_MODIFIED
    )
    runCatching {
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val dataCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val bucketIdCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val relCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
            val dateCol = c.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val path = c.getString(dataCol) ?: continue
                out.add(
                    NeoVideo(
                        id = id,
                        path = path,
                        name = c.getString(nameCol) ?: path.substringAfterLast('/'),
                        size = c.getLong(sizeCol),
                        durationMs = c.getLong(durCol),
                        bucketId = c.getLong(bucketIdCol),
                        bucketName = c.getString(bucketNameCol) ?: "Video",
                        relPath = c.getString(relCol).orEmpty(),
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        dateModified = if (dateCol >= 0) c.getLong(dateCol) else 0L
                    )
                )
            }
        }
    }
    return out
}

fun groupNeoVideos(videos: List<NeoVideo>, sort: NeoVideoSort = NeoVideoSort.RECENT): List<NeoFolder> {
    val folders = videos.groupBy { it.bucketId }.map { (bucketId, list) ->
        val first = list.first()
        val parent = first.relPath.trimEnd('/').substringBeforeLast('/', "")
        val path = if (parent.isBlank()) "/storage/emulated/0/${first.relPath.trimEnd('/')}"
        else "/storage/emulated/0/$parent"
        NeoFolder(bucketId, first.bucketName, path, list)
    }
    return when (sort) {
        NeoVideoSort.DATE_DESC, NeoVideoSort.RECENT -> folders.sortedByDescending { f -> f.videos.maxOfOrNull { it.dateModified } ?: 0L }
        NeoVideoSort.NAME_ASC -> folders.sortedBy { it.name.lowercase() }
        NeoVideoSort.NAME_DESC -> folders.sortedByDescending { it.name.lowercase() }
        NeoVideoSort.COUNT_DESC -> folders.sortedByDescending { it.videos.size }
        NeoVideoSort.SIZE_DESC -> folders.sortedByDescending { it.totalSize }
    }
}

fun queryNeoSongs(context: Context): List<NeoSong> {
    val out = ArrayList<NeoSong>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.RELATIVE_PATH
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    runCatching {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, projection, selection, null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val relCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val title = c.getString(titleCol)?.takeIf { it.isNotBlank() }
                    ?: c.getString(nameCol).orEmpty()
                out.add(
                    NeoSong(
                        id = id,
                        title = title,
                        artist = c.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty(),
                        album = c.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }.orEmpty(),
                        folder = c.getString(relCol).orEmpty().trimEnd('/').substringAfterLast('/').ifBlank { "根目录" },
                        durationMs = c.getLong(durCol),
                        uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    )
                )
            }
        }
    }
    return out
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    if (totalSec >= 3600) return "%d:%02d:%02d".format(totalSec / 3600, (totalSec % 3600) / 60, totalSec % 60)
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

fun loadVideoThumb(context: Context, uri: Uri, sizePx: Int = 256): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 29) context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
    else null
}.getOrNull()
