package com.example.alistmpv.player

import android.content.Context
import com.example.alistmpv.database.PlaybackStateDao
import com.example.alistmpv.database.PlaybackStateEntity
import com.example.alistmpv.database.RecentPlayedDao
import com.example.alistmpv.database.RecentPlayedEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 播放状态持久化（M1 增强）：对应原版 PlaybackStateRepository / RecentlyPlayedRepository。
 * 定时采样当前进度到 Room，并在播放开始时记录「最近播放」。
 */
class PlaybackStateSaver(
    private val context: Context,
    private val playbackDao: PlaybackStateDao,
    private val recentDao: RecentPlayedDao,
    private val scope: CoroutineScope
) {
    private var mediaKey: String = ""
    private var title: String = ""
    private var job: Job? = null
    @Volatile private var lastPosMs: Long = 0L
    @Volatile private var lastDurationMs: Long = 0L

    /** 开始一段播放：记录最近播放，启动定时保存。 */
    fun start(path: String) {
        stop()
        mediaKey = path
        title = runCatching { File(path).name }.getOrDefault(path)
        lastPosMs = 0L
        lastDurationMs = 0L

        scope.launch(Dispatchers.IO) {
            runCatching {
                recentDao.insert(RecentPlayedEntity(title = title, uri = path, playedAt = System.currentTimeMillis()))
            }
        }

        job = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(5_000L)
                flushInternal()
            }
        }
    }

    fun update(posSeconds: Double?, durationSeconds: Double?) {
        posSeconds?.let { lastPosMs = (it * 1000).toLong().coerceAtLeast(0) }
        durationSeconds?.let { lastDurationMs = (it * 1000).toLong().coerceAtLeast(0) }
    }

    /** 立即保存（用于 onPause / onStop）。 */
    fun flush() { scope.launch(Dispatchers.IO) { flushInternal() } }

    private suspend fun flushInternal() {
        if (mediaKey.isBlank()) return
        runCatching {
            playbackDao.upsert(
                PlaybackStateEntity(
                    mediaKey = mediaKey,
                    positionMs = lastPosMs,
                    durationMs = lastDurationMs,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    /** 读取上次播放位置（毫秒），具有 valid duration 时才返回。 */
    suspend fun restorePositionMs(path: String): Long = withContext(Dispatchers.IO) {
        val state = runCatching { playbackDao.find(path) }.getOrNull()
        if (state != null && state.durationMs > 0 && state.positionMs < state.durationMs - 2_000L) {
            state.positionMs
        } else {
            0L
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
