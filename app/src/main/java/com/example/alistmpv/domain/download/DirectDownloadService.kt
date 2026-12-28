package com.example.alistmpv.domain.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.alistmpv.MainActivity
import com.example.alistmpv.R
import com.example.alistmpv.database.DownloadTaskDao
import com.example.alistmpv.database.DownloadTaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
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
            NotificationChannel(CHANNEL_ID, "下载管理", NotificationManager.IMPORTANCE_LOW).apply {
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
                    val paused = pauseFlags[taskId]
                    if (paused != null && paused.get()) {
                        paused.set(false)
                    } else {
                        serviceScope.launch { startTask(taskId) }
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
        startForeground(NOTIFICATION_ID, buildNotification("下载任务运行中（$activeCount）", 0))
        return START_STICKY
    }

    private fun buildNotification(title: String, progress: Int): Notification {
        val pending = PendingIntent.getActivity(
            this, 0, Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("AlistMpv 下载")
            .setContentText(title)
            .setProgress(100, progress, progress <= 0)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .build()
    }

    private suspend fun startTask(taskId: Long) {
        if (jobs[taskId]?.isActive == true) return
        val task = dao.byId(taskId) ?: return
        val flag = AtomicBoolean(false)
        pauseFlags[taskId] = flag
        val job = serviceScope.launch {
            update(task.copy(status = "RUNNING", message = "开始下载"), notifyProgress = true)
            val ok = try {
                if (task.mode == "hls") runHls(task, flag)
                else runDirect(task, flag)
            } catch (t: Throwable) {
                update(dao.byId(taskId)?.copy(status = "ERROR", message = t.message ?: "异常") ?: return@launch)
                false
            }
            jobs.remove(taskId)
            if (!ok && !flag.get()) {
                val cur = dao.byId(taskId)
                if (cur != null && cur.status != "ERROR") update(cur.copy(status = "ERROR", message = "下载未完成"))
            }
            if (jobs.none { it.value.isActive }) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        jobs[taskId] = job
        job.join()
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
        val target = File(task.filePath).apply { parentFile?.mkdirs() }
        val existing = if (target.exists()) target.length() else 0L
        val auth = resolveDownloadAuth(task.url)
        val req = okhttp3.Request.Builder().url(auth.url).authHeader(auth.authorization).apply {
            if (existing > 0) header("Range", "bytes=$existing-")
        }.build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 416) {
                update(dao.byId(task.id)!!.copy(status = "DONE", progressPercent = 100, message = "已完成"))
                return true
            }
            if (resp.code !in 200..299) {
                update(dao.byId(task.id)!!.copy(status = "ERROR", message = "HTTP ${resp.code}"))
                return false
            }
            val partial = resp.code == 206
            val append = partial && existing > 0
            val body = resp.body ?: return false
            val contentLength = body.contentLength()
            val total = if (contentLength > 0) contentLength + (if (append) existing else 0) else task.totalBytes
            val fos = FileOutputStream(target, append)
            fos.use { out ->
                val buf = ByteArray(64 * 1024)
                var written = if (append) existing else 0L
                if (!append) out.channel.truncate(0)
                val input = body.byteStream()
                while (coroutineContext.isActive) {
                    if (pause.get()) {
                        val cur = dao.byId(task.id) ?: return false
                        update(cur.copy(status = "PAUSED", downloadedBytes = written, message = "已暂停（已下载 ${formatSize(written)}）"), notifyProgress = true)
                        return false
                    }
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    written += n
                    if (total > 0) {
                        val pct = ((written * 100) / total).toInt().coerceIn(0, 100)
                        update(
                            (dao.byId(task.id) ?: return false).copy(
                                status = "RUNNING", downloadedBytes = written, totalBytes = total,
                                progressPercent = pct, message = "${formatSize(written)} / ${formatSize(total)}"
                            ), notifyProgress = pct % 5 == 0
                        )
                    }
                }
                fos.fd.sync()
                if (!coroutineContext.isActive) {
                    val cur = dao.byId(task.id)
                    if (cur != null && cur.status == "RUNNING") update(cur.copy(status = "PAUSED", message = "已暂停"), notifyProgress = true)
                    return false
                }
                update(dao.byId(task.id)!!.copy(status = "DONE", progressPercent = 100, downloadedBytes = target.length(), totalBytes = target.length(), message = "完成: ${target.absolutePath}"), notifyProgress = true)
                return true
            }
        }
    }

    private suspend fun runHls(task: DownloadTaskEntity, pause: AtomicBoolean): Boolean {
        val target = File(task.filePath).apply { parentFile?.mkdirs() }
        if (pause.get()) {
            update(task.copy(status = "PAUSED", message = "已暂停"))
            return false
        }
        val ok = HlsM3u8Engine(client).download(task.url, target) { done, total ->
            if (total > 0 && done % 3 == 0) {
                val pct = ((done * 100) / total).coerceIn(0, 100)
                serviceScope.launch {
                    dao.byId(task.id)?.let {
                        update(it.copy(downloadedBytes = done.toLong(), totalBytes = total.toLong(), progressPercent = pct, message = "切片 $done/$total"), notifyProgress = pct % 10 == 0)
                    }
                }
            }
        }
        if (ok) {
            val cur = dao.byId(task.id)
            if (cur != null) update(cur.copy(status = "DONE", progressPercent = 100, message = "完成: ${target.absolutePath}"), notifyProgress = true)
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
    private fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
