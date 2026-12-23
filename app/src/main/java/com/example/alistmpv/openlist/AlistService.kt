package com.example.alistmpv.openlist

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.alistmpv.MainActivity
import com.example.alistmpv.R
import openlistlib.Event
import openlistlib.LogCallback
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 内嵌 OpenList 服务前台服务（对应原版 live.alist.mpv.openlist.service.AlistService）。
 * 启动流程对齐原版（defpackage.wq case 0 / defpackage.uq）：
 *   setConfigData(<externalFilesDir>/data) → setConfigLogStd(true) → init(Event, LogCallback)
 *   → start() → 首次运行 setAdminPassword("123456")
 */
class AlistService : Service() {

    private lateinit var wakeLock: PowerManager.WakeLock
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val starting = AtomicBoolean(false)

    private val event = object : Event {
        override fun onProcessExit(j: Long) {
            Log.w(TAG, "OpenList 进程退出 code=$j")
        }

        override fun onShutdown(str: String?) {
            Log.i(TAG, "OpenList 已停止: $str")
        }

        override fun onStartError(str: String?, str2: String?) {
            Log.e(TAG, "OpenList 启动错误: $str $str2")
        }
    }

    private val logCallback = object : LogCallback {
        override fun onLog(s: Short, j: Long, str: String?) {
            if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "[$s] $str")
        }
    }

    override fun onCreate() {
        super.onCreate()
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alistmpv:AlistService").apply {
            setReferenceCounted(false)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        val channel = NotificationChannel(
            CHANNEL_ID, "AlistService", NotificationManager.IMPORTANCE_LOW
        ).apply {
            lightColor = 0xFF0000FF.toInt()
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        (getSystemService(NOTIFICATION_SERVICE) as? NotificationManager)?.createNotificationChannel(channel)

        val openMain = Intent(applicationContext, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, openMain,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(getString(R.string.openlist_service_running_notification_title))
            .setContentText(getString(R.string.openlist_service_initializing))
            .setContentIntent(pending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        if (!wakeLock.isHeld) wakeLock.acquire(10 * 60 * 1000L)

        when (action) {
            ACTION_SHUTDOWN -> {
                shutdownServer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(startId)
            }
            ACTION_STARTUP -> {
                if (starting.compareAndSet(false, true)) {
                    executor.execute {
                        try {
                            startServer()
                        } catch (t: Throwable) {
                            Log.e(TAG, "OpenList 启动失败", t)
                        }
                    }
                }
            }
            else -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelfResult(startId)
            }
        }
        return START_NOT_STICKY
    }

    private fun startServer() {
        if (!Openlistlib.isAvailable) {
            Log.w(TAG, "libgojni.so 未加载，OpenList 服务无法启动")
            return
        }
        val dataDir = (getExternalFilesDir("data") ?: File(filesDir, "data"))
            .apply { mkdirs() }
            .absolutePath
        Log.i(TAG, "OpenList dataDir=$dataDir")

        runCatching { go.Seq.setContext(applicationContext) }

        Openlistlib.setConfigData(dataDir)
        Openlistlib.setConfigLogStd(true)
        Openlistlib.init(event, logCallback)
        if (!Openlistlib.isRunningAny()) {
            Openlistlib.start()
        }
        Log.i(TAG, "OpenList started, running=${Openlistlib.isRunningAny()}, ip=${runCatching { Openlistlib.getOutboundIPString() }.getOrNull()}")

        // 对应原版 wq：首次运行设置默认管理员密码 123456
        val prefs = getSharedPreferences("openlist", MODE_PRIVATE)
        if (!prefs.getBoolean("alist_initialized", false)) {
            runCatching { Openlistlib.setAdminPassword("123456") }
            prefs.edit().putBoolean("alist_initialized", true).apply()
            Log.i(TAG, "OpenList 首次初始化完成: admin / 123456")
        }
    }

    private fun shutdownServer() {
        runCatching { if (Openlistlib.isAvailable) Openlistlib.shutdown(5000L) }
        runCatching { if (wakeLock.isHeld) wakeLock.release() }
    }

    override fun onDestroy() {
        shutdownServer()
        executor.shutdownNow()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AListService"
        private const val CHANNEL_ID = "com.example.alistmpv.openlist"
        private const val NOTIFICATION_ID = 1

        const val ACTION_STARTUP = "com.example.alistmpv.openlist.ACTION_STARTUP"
        const val ACTION_SHUTDOWN = "com.example.alistmpv.openlist.ACTION_SHUTDOWN"
    }
}
