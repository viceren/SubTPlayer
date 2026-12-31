package com.example.alistmpv.domain.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.alistmpv.MainActivity
import com.example.alistmpv.R
import com.example.alistmpv.prefs.AppText
import com.example.alistmpv.database.DownloadTaskDao
import com.example.alistmpv.database.DownloadTaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.coroutineContext

/**
 * 下载前台服务（对应原版 DirectDownloadService / AppDownloadManager）：
 * 任务持久化到 Room，直链支持 HTTP Range 断点续传与暂停/继续，HLS 使用 HlsM3u8Engine。
 */
class DirectDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Long, Job>()
    private val pauseFlags = ConcurrentHashMap<Long, AtomicBoolean>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val dao: DownloadTaskDao by lazy {
        org.koin.core.context.GlobalContext.get().get()
    }

    override fun onCreate() {
        super.onCreate()
        (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, AppText.t("下载管理", "Downloads"), NotificationManager.IMPORTANCE_LOW).apply {
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getLongExtra(EXTRA_TASK_ID, -1L) ?: -1L
        when (intent?.action) {
            ACTION_PAUSE -> {
                if (taskId > 0) pauseFlags[taskId]?.set(true)
            }
            ACTION_RESUME, ACTION_START_TASK -> {
                if (taskId > 0) {
                    pauseFlags[taskId]?.set(false)
                    if (jobs[taskId]?.isActive != true) {
                        startTask(taskId)
                    }
                }
            }
            ACTION_RESUME_ALL -> {
                serviceScope.launch {
                    for (t in dao.unfinished()) startTask(t.id)
                }
            }
        }
        val activeCount = jobs.count { it.value.isActive }
        startForeground(NOTIFICATION_ID, buildNotification(AppText.t("下载任务运行中（$activeCount）", "Downloads running ($activeCount)"), 0))
        return START_STICKY
    }

    private fun buildNotification(title: String, progress: Int): Notification {
        val pending = PendingIntent.getActivity(
            this, 0, Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(AppText.t("AlistMpv 下载", "AlistMpv downloads"))
            .setContentText(title)
            .setProgress(100, progress, progress <= 0)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun startTask(taskId: Long) {
        synchronized(jobs) {
            if (jobs[taskId]?.isActive == true) return
            val flag = AtomicBoolean(false)
            pauseFlags[taskId] = flag
            // 先同步占位 jobs 再 start，避免并发 RESUME 重复启动或旧任务结束时误删新 job
            val job = serviceScope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext[Job]
                try {
                    val task = dao.byId(taskId) ?: return@launch
        update(task.copy(status = "RUNNING", message = AppText.t("开始下载", "Download started")), notifyProgress = true)
                    val ok = if (task.mode == "hls") runHls(task, flag) else runDirect(task, flag)
                    if (!ok && !flag.get() && coroutineContext.isActive) {
                        val cur = dao.byId(taskId)
                        if (cur != null && cur.status != "ERROR" && cur.status != "PAUSED") {
        update(cur.copy(status = "ERROR", message = AppText.t("下载未完成", "Download incomplete")))
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (t: Throwable) {
        update(dao.byId(taskId)?.copy(status = "ERROR", message = t.message ?: AppText.t("异常", "Error")) ?: return@launch)
                } finally {
                    jobs.remove(taskId, self)
                    if (jobs.none { it.value.isActive }) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
            jobs[taskId] = job
            job.start()
        }
    }

    private suspend fun update(entity: DownloadTaskEntity, notifyProgress: Boolean = false) {
        dao.upsert(entity.copy(updatedAt = System.currentTimeMillis()))
        if (notifyProgress) {
            (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.notify(
                NOTIFICATION_ID,
                buildNotification("${entity.message} (${entity.progressPercent}%)", entity.progressPercent)
            )
        }
    }

    /** 直链下载：支持已有文件续传（HTTP Range）与暂停（写盘时检查暂停标志）。 */
    private suspend fun runDirect(task: DownloadTaskEntity, pause: AtomicBoolean): Boolean {
        val ctx = coroutineContext
        val target = File(task.filePath)
        val result = downloadDirectWithResume(
            client = client,
            url = task.url,
            target = target,
            shouldPause = { pause.get() },
            isActive = { ctx.isActive },
            onProgress = { done, total, pct ->
                val cur = dao.byId(task.id)
                if (cur != null) {
        val msg = if (pct >= 100) AppText.t("完成: ${target.absolutePath}", "Done: ${target.absolutePath}") else "${formatBytes(done)} / ${if (total > 0) formatBytes(total) else AppText.t("未知", "Unknown")}"
                    update(cur.copy(
                        downloadedBytes = done,
                        totalBytes = if (total > 0) total else cur.totalBytes,
                        progressPercent = pct,
                        message = msg
                    ), notifyProgress = pct % 5 == 0)
                }
            }
        )
        val cur = dao.byId(task.id) ?: return result.status == "DONE"
        return when (result.status) {
            "DONE" -> {
        update(cur.copy(status = "DONE", progressPercent = 100, downloadedBytes = result.downloadedBytes, totalBytes = result.totalBytes, message = AppText.t("完成: ${target.absolutePath}", "Done: ${target.absolutePath}")), notifyProgress = true)
                true
            }
            "PAUSED" -> {
                update(cur.copy(status = "PAUSED", downloadedBytes = result.downloadedBytes, totalBytes = if (result.totalBytes > 0) result.totalBytes else cur.totalBytes, message = result.message), notifyProgress = true)
                false
            }
            else -> {
                update(cur.copy(status = "ERROR", message = result.message))
                false
            }
        }
    }

    private suspend fun runHls(task: DownloadTaskEntity, pause: AtomicBoolean): Boolean {
        val target = File(task.filePath).apply { parentFile?.mkdirs() }
        if (pause.get()) {
        update(task.copy(status = "PAUSED", message = AppText.t("已暂停", "Paused")))
            return false
        }
        val ok = HlsM3u8Engine(client).download(task.url, target) { done, total ->
            if (total > 0 && done % 3 == 0) {
                val pct = ((done * 100) / total).coerceIn(0, 100)
                serviceScope.launch {
                    dao.byId(task.id)?.let {
        update(it.copy(downloadedBytes = done.toLong(), totalBytes = total.toLong(), progressPercent = pct, message = AppText.t("切片 $done/$total", "Segment $done/$total")), notifyProgress = pct % 10 == 0)
                    }
                }
            }
        }
        if (ok) {
            val cur = dao.byId(task.id)
        if (cur != null) update(cur.copy(status = "DONE", progressPercent = 100, message = AppText.t("完成: ${target.absolutePath}", "Done: ${target.absolutePath}")), notifyProgress = true)
        }
        return ok
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppDownloadManager"
        private const val CHANNEL_ID = "com.example.alistmpv.download"
        private const val NOTIFICATION_ID = 3
        const val EXTRA_TASK_ID = "task_id"
        const val ACTION_START_TASK = "com.example.alistmpv.download.START_TASK"
        const val ACTION_PAUSE = "com.example.alistmpv.download.PAUSE"
        const val ACTION_RESUME = "com.example.alistmpv.download.RESUME"
        const val ACTION_RESUME_ALL = "com.example.alistmpv.download.RESUME_ALL"

        fun startTask(context: Context, taskId: Long) {
            val intent = Intent(context, DirectDownloadService::class.java)
                .setAction(ACTION_START_TASK).putExtra(EXTRA_TASK_ID, taskId)
            context.startForegroundService(intent)
        }

        fun pauseTask(context: Context, taskId: Long) {
            val intent = Intent(context, DirectDownloadService::class.java)
                .setAction(ACTION_PAUSE).putExtra(EXTRA_TASK_ID, taskId)
            context.startService(intent)
        }

        fun resumeTask(context: Context, taskId: Long) {
            val intent = Intent(context, DirectDownloadService::class.java)
                .setAction(ACTION_RESUME).putExtra(EXTRA_TASK_ID, taskId)
            context.startForegroundService(intent)
        }
    }
}
