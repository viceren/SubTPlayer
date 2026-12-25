package com.example.alistmpv.ui.player

import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Rational
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.alistmpv.domain.danmu.AnimeEpisodeParser
import com.example.alistmpv.domain.danmu.DanmakuItem
import com.example.alistmpv.domain.danmu.DanmakuRepository
import com.example.alistmpv.domain.danmu.DanmakuServerRepository
import com.example.alistmpv.domain.danmu.DanmakuSessionResult
import com.example.alistmpv.player.MPVView
import com.example.alistmpv.player.MpvConfig
import com.example.alistmpv.player.MpvOptions
import com.example.alistmpv.player.PlaybackStateSaver
import com.example.alistmpv.prefs.AdvancedPreferences
import com.example.alistmpv.prefs.AudioPreferences
import com.example.alistmpv.prefs.DanmakuPreferences
import com.example.alistmpv.prefs.DecoderPreferences
import com.example.alistmpv.prefs.AppLocale
import com.example.alistmpv.prefs.PlayerPreferences
import com.example.alistmpv.prefs.SubtitlePreferences
import com.example.alistmpv.prefs.UiPreferences
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.koin.core.context.GlobalContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * 播放界面：libmpv 播放 + 弹幕叠加 + 本地字幕自动加载 + 对齐原版 NeoPlayer 的播放器控件层
 * （沉浸全屏、点击显隐、顶部「序号 • 文件名」、波浪进度条、三主控、底部图标工具栏）。
 */
class PlayerActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase, AppLocale.savedTag(newBase)))
    }

    private val playerPreferences: PlayerPreferences by inject()
    private val decoderPreferences: DecoderPreferences by inject()
    private val subtitlePreferences: SubtitlePreferences by inject()
    private val audioPreferences: AudioPreferences by inject()
    private val advancedPreferences: AdvancedPreferences by inject()
    private val danmakuPreferences: DanmakuPreferences by inject()
    private val uiPreferences: UiPreferences by inject()

    @Volatile
    private var mpvViewRef: MPVView? = null

    /** 解锁后自动播放：记录锁屏瞬间是否在播放（配合 autoPlayAfterUnlock 偏好）。 */
    @Volatile
    private var pausedForLock: Boolean = false

    @Volatile
    private var autoUnlockEnabled: Boolean = false

    @Volatile
    private var wasPlayingAtLock: Boolean = false

    private val lockReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            when (i?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    wasPlayingAtLock = autoUnlockEnabled && !pausedForLock
                }
                Intent.ACTION_USER_PRESENT -> {
                    if (wasPlayingAtLock) {
                        mpvViewRef?.setPause(false)
                        wasPlayingAtLock = false
                    }
                }
            }
        }
    }

    @Volatile
    private var frcHandle: Long = 0L

    /** 后台播放开关（开启后按 Home 键自动进入画中画继续播放）。 */
    @Volatile
    private var allowAutoPip: Boolean = false

    /** 自定义快进时长（秒）。 */
    @Volatile
    private var customSeekStepSec: Int = 90

    @Volatile
    private var rememberLastBrightness: Boolean = true

    /** 是否处于画中画（PiP）模式。 */
    private var pipMode by mutableStateOf(false)

    private fun enterPip() {
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            setPictureInPictureParams(params)
            enterPictureInPictureMode(params)
        }
    }

    override fun onUserLeaveHint() {
        if (allowAutoPip && !isFinishing && Build.VERSION.SDK_INT >= 26) {
            enterPip()
        }
        super.onUserLeaveHint()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pipMode = isInPictureInPictureMode
    }

    /** 创建 FRC 原生上下文、配置并启动渲染线程；返回状态描述。 */
    private fun startFrc(): String {
        val bridge = live.alist.mpv.ui.player.frc.FrcNativeBridge
        if (!bridge.isAvailable) return "FRC 库不可用（libmpvex_frc.so 未加载）"
        return runCatching {
            val h = bridge.nativeCreate()
            if (h == 0L) return "FRC nativeCreate 失败"
            frcHandle = h
            bridge.nativeUpdateConfig(
                h,
                true, false, 0,
                0f, 60f, 0f,
                false, 10, false, 0
            )
            val rc = bridge.nativeStartRenderThread(h)
            "FRC 已启用 (handle=$h, rc=$rc)"
        }.getOrElse { "FRC 启用异常: ${it.message}" }
    }

    private fun stopFrc() {
        val h = frcHandle
        frcHandle = 0L
        if (h == 0L) return
        val bridge = live.alist.mpv.ui.player.frc.FrcNativeBridge
        runCatching {
            bridge.nativeStopRenderThread(h)
            bridge.nativeDestroy(h)
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(lockReceiver) }
        stopFrc()
        stateSaver.stop()
        super.onDestroy()
    }

    private val stateSaver: PlaybackStateSaver by lazy {
        val koin = org.koin.core.context.GlobalContext.get()
        PlaybackStateSaver(
            context = this,
            playbackDao = koin.get(),
            recentDao = koin.get(),
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
        )
    }

    override fun onStop() {
        if (rememberLastBrightness) lastSavedBrightness = window.attributes.screenBrightness
        if (runBlocking { uiPreferences.saveProgressOnExit.first() }) stateSaver.flush()
        super.onStop()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val v = mpvViewRef
        if (v != null && MPVLib.isAvailable) {
            when (keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> {
                    v.command("cycle", "pause")
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> { v.seekBy(-customSeekStepSec.toDouble()); return true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { v.seekBy(customSeekStepSec.toDouble()); return true }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lockFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(lockReceiver, lockFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(lockReceiver, lockFilter)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val mediaPath = intent.getStringExtra(EXTRA_PATH).orEmpty()
        val playlistExtra = intent.getStringArrayListExtra(EXTRA_PLAYLIST).orEmpty().filter { it.isNotBlank() }
        val playlist = when {
            playlistExtra.isNotEmpty() -> playlistExtra
            mediaPath.isNotBlank() -> arrayListOf(mediaPath)
            else -> arrayListOf()
        }
        val initialIndex = intent.getIntExtra(EXTRA_INDEX, 0).coerceIn(0, maxOf(0, playlist.size - 1))
        val localDanmakuUri = intent.getStringExtra(EXTRA_DANMAKU_URI)
        val danmakuOnly = intent.getBooleanExtra("danmaku_only", false)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFBCCAFB))) {
                val speed by playerPreferences.speed.collectAsState(initial = 1.0f)
                val voPref by decoderPreferences.vo.collectAsState(initial = "gpu")
                val profile by decoderPreferences.profile.collectAsState(initial = "fast")
                val hwdec by decoderPreferences.hwdec.collectAsState(initial = "mediacodec")
                val gpuApiPref by decoderPreferences.gpuApi.collectAsState(initial = "")
                val gpuContextPref by decoderPreferences.gpuContext.collectAsState(initial = "")
                val cacheEnabled by playerPreferences.cacheEnabled.collectAsState(initial = false)
                val cacheSizeKb by playerPreferences.cacheSizeKb.collectAsState(initial = 300)
                val hrSeek by playerPreferences.hrSeek.collectAsState(initial = true)
                val subtitleFontSize by subtitlePreferences.fontSize.collectAsState(initial = 45)
                val subtitleDelayMs by subtitlePreferences.delayMs.collectAsState(initial = 0L)
                val subtitleSpeed by subtitlePreferences.subSpeed.collectAsState(initial = 1.0f)
                val danmakuAutoLoad by subtitlePreferences.autoLoad.collectAsState(initial = true)
                val audioDelayMs by audioPreferences.delayMs.collectAsState(initial = 0L)
                val volumeMax by audioPreferences.volumeMax.collectAsState(initial = 100)
                val audioPitch by audioPreferences.pitchCorrection.collectAsState(initial = true)
                val dynaudnorm by audioPreferences.dynaudnorm.collectAsState(initial = false)
                val tlsVerify by advancedPreferences.tlsVerify.collectAsState(initial = true)
                val verbose by advancedPreferences.verboseLogging.collectAsState(initial = false)
                val userAgent by advancedPreferences.customUserAgent.collectAsState(initial = MpvOptions.DEFAULT_USER_AGENT)
                val hdrOn by advancedPreferences.enableHdrToys.collectAsState(initial = false)
                val dmTextSize by danmakuPreferences.textSizeSp.collectAsState(initial = 18f)
                val dmOpacity by danmakuPreferences.opacity.collectAsState(initial = 1f)
                val dmDuration by danmakuPreferences.durationMs.collectAsState(initial = 6000L)
                val dmArea by danmakuPreferences.area.collectAsState(initial = 0.6f)
                val dmMax by danmakuPreferences.maxCount.collectAsState(initial = 120)
                val toolOrderPref by uiPreferences.playerToolOrder.collectAsState(initial = emptyList())
                val toolDisabled by uiPreferences.playerToolDisabled.collectAsState(initial = emptySet())
                val gestureSeekOn by uiPreferences.gestureSeek.collectAsState(initial = true)
                val gestureVerticalOn by uiPreferences.gestureVertical.collectAsState(initial = true)
                val gestureLongPressOn by uiPreferences.gestureLongPress.collectAsState(initial = true)
                val gestureDoubleTapOn by uiPreferences.gestureDoubleTap.collectAsState(initial = true)
                val doubleTapSeekOn by uiPreferences.doubleTapSeek.collectAsState(initial = true)
                val doubleTapRippleOn by uiPreferences.doubleTapRipple.collectAsState(initial = true)
                val centerSingleTapOn by uiPreferences.centerSingleTapPlayPause.collectAsState(initial = false)
                val longPressSpeedPct by uiPreferences.longPressSpeedPct.collectAsState(initial = 200)
                val pinchZoomOn by uiPreferences.pinchZoomEnabled.collectAsState(initial = true)
                val keepScreenPausedPref by uiPreferences.keepScreenOnWhilePaused.collectAsState(initial = false)
                val autoUnlockPref by uiPreferences.autoPlayAfterUnlock.collectAsState(initial = false)
                val statusInfoBarModePref by uiPreferences.statusInfoBarMode.collectAsState(initial = "无")
                val mediaBadgesPref by uiPreferences.mediaInfoBadges.collectAsState(initial = true)
                val panelOpacityPref by uiPreferences.panelOpacityPercent.collectAsState(initial = 100)
                val showStatusBarPref by uiPreferences.showSystemStatusBar.collectAsState(initial = false)
                val navBarWithControlsPref by uiPreferences.showNavBarWithControls.collectAsState(initial = false)
                val safeAreaPref by uiPreferences.safeAreaWindow.collectAsState(initial = false)

                val context = LocalContext.current
                val mainHandler = remember { Handler(Looper.getMainLooper()) }
                val scope = rememberCoroutineScope()
                var view by remember { mutableStateOf<MPVView?>(null) }
                var curIndex by remember { mutableIntStateOf(initialIndex) }
                var curPath by remember { mutableStateOf(playlist.getOrElse(initialIndex) { mediaPath }) }
                var timePos by remember { mutableStateOf(0.0) }
                var duration by remember { mutableStateOf(0.0) }
                var paused by remember { mutableStateOf(false) }
                var eof by remember { mutableStateOf(false) }
                var controlsVisible by remember { mutableStateOf(false) }
                var toast by remember { mutableStateOf("") }
                var danmakuItems by remember { mutableStateOf<List<DanmakuItem>>(emptyList()) }
                var danmakuEnabled by remember { mutableStateOf(danmakuAutoLoad) }
                var resumeMs by remember { mutableStateOf<Long?>(null) }
                var showTracks by remember { mutableStateOf(false) }
                var showSpeedDialog by remember { mutableStateOf(false) }
                var lastBackPress by remember { mutableLongStateOf(0L) }
                var tracks by remember { mutableStateOf<List<MPVView.TrackInfo>>(emptyList()) }
                var frcActive by remember { mutableStateOf(false) }
                var repeatMode by remember { mutableIntStateOf(0) }
                var shuffle by remember { mutableStateOf(false) }
                var zoomIdx by remember { mutableIntStateOf(0) }
                var videoZoomScale by remember { mutableFloatStateOf(1f) }
                var zoomHintJob by remember { mutableStateOf<Job?>(null) }
                var speedNow by remember { mutableStateOf(speed) }
                val ui = uiPreferences
                val controlScale by ui.playerControlSize.collectAsState(initial = 100)
                val autoPlayNextPref by ui.autoPlayNext.collectAsState(initial = true)
                val closeOnEndPref by ui.closeOnPlaybackEnd.collectAsState(initial = false)
                val enablePrevNextNavPref by ui.enablePrevNextNav.collectAsState(initial = true)
                val autoPipPref by ui.autoPip.collectAsState(initial = false)
                val seekStepPref by ui.seekStepSeconds.collectAsState(initial = 90)
                val skipIntroSec by ui.skipIntroSeconds.collectAsState(initial = 0)
                val skipOutroSec by ui.skipOutroSeconds.collectAsState(initial = 0)
                val swapSliders by ui.swapVolumeBrightness.collectAsState(initial = false)
                val seekSensitivityPref by ui.seekSensitivity.collectAsState(initial = 16)
                val playerOrientationPref by ui.playerOrientation.collectAsState(initial = "跟随视频")
                val showSeekTimePref by ui.showSeekTime.collectAsState(initial = true)
                val showTimeSwipePref by ui.showTimeOnHorizontalSwipe.collectAsState(initial = true)
                val showSeekBarOnSwipePref by ui.showSeekBarOnSwipe.collectAsState(initial = true)
                val sliderWidthPref by ui.sliderWidthDp.collectAsState(initial = 15)
                val rememberBrightnessPref by ui.rememberBrightness.collectAsState(initial = true)
                val hrSeekPref by ui.useHrSeek.collectAsState(initial = true)

                // 暂停保持常亮 / 解锁自动播放状态同步 / 系统栏显隐（显示组偏好）
                LaunchedEffect(paused, keepScreenPausedPref) {
                    if (!paused || keepScreenPausedPref) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                LaunchedEffect(autoUnlockPref) { autoUnlockEnabled = autoUnlockPref }
                LaunchedEffect(paused) { pausedForLock = paused }
                LaunchedEffect(showStatusBarPref, navBarWithControlsPref, controlsVisible) {
                    val ctrl = WindowInsetsControllerCompat(window, window.decorView)
                    ctrl.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (showStatusBarPref) ctrl.show(WindowInsetsCompat.Type.statusBars())
                    else ctrl.hide(WindowInsetsCompat.Type.statusBars())
                    if (navBarWithControlsPref && controlsVisible) ctrl.show(WindowInsetsCompat.Type.navigationBars())
                    else ctrl.hide(WindowInsetsCompat.Type.navigationBars())
                }
                val cacheConfigPref by ui.enableCacheConfig.collectAsState(initial = false)
                val exitPromptPref by ui.exitPlaybackPrompt.collectAsState(initial = false)

                // 方向偏好（原版：跟随视频 / 横屏 / 竖屏 / 自动）
                LaunchedEffect(playerOrientationPref) {
                    requestedOrientation = when (playerOrientationPref) {
                        "横屏" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        "竖屏" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        "自动" -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                        else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }
                // 精确 seek / 缓存配置应用到 mpv
                LaunchedEffect(hrSeekPref) {
                    runCatching { MPVLib.setPropertyString("hr-seek", if (hrSeekPref) "yes" else "no") }
                }
                LaunchedEffect(cacheConfigPref) {
                    runCatching { MPVLib.setPropertyString("cache", if (cacheConfigPref) "yes" else "auto") }
                }

                LaunchedEffect(curPath, duration, skipOutroSec) {
                    if (skipOutroSec > 0 && duration > skipOutroSec + 1 && timePos >= duration - skipOutroSec) {
                        view?.seekTo(0.0)
                        toast = "已跳过片尾 ${skipOutroSec}s"
                    }
                }
                LaunchedEffect(seekStepPref) { customSeekStepSec = seekStepPref }
                LaunchedEffect(rememberBrightnessPref) {
                    rememberLastBrightness = rememberBrightnessPref
                    if (rememberBrightnessPref && lastSavedBrightness > 0) {
                        window.attributes = window.attributes.apply { screenBrightness = lastSavedBrightness }
                    }
                }
                LaunchedEffect(curPath) {
                    if (skipIntroSec > 0 && duration > skipIntroSec) {
                        view?.seekTo(skipIntroSec.toDouble())
                        toast = "已跳过片头 ${skipIntroSec}s"
                    }
                }
                val initialBrightness = remember {
                    val v = this@PlayerActivity.window.attributes.screenBrightness
                    if (v in 0f..1f) v else 0.5f
                }
                var brightnessValue by remember { mutableFloatStateOf(initialBrightness) }
                var volumeNow by remember { mutableIntStateOf(100) }
                var gestureHint by remember { mutableStateOf<GestureHint?>(null) }
                var lastTapUp by remember { mutableLongStateOf(0L) }
                var pendingTapJob by remember { mutableStateOf<Job?>(null) }
                var backgroundPlay by remember { mutableStateOf(false) }
                var showEpisodes by remember { mutableStateOf(false) }
                var showBookmarks by remember { mutableStateOf(false) }
                var bookmarks by remember { mutableStateOf<List<UiPreferences.Bookmark>>(emptyList()) }
                var showClip by remember { mutableStateOf(false) }
                var showEqualizer by remember { mutableStateOf(false) }
                var clipRunning by remember { mutableStateOf(false) }
                var clipStartText by remember { mutableStateOf("") }
                var clipEndText by remember { mutableStateOf("") }

                // 控件自动隐藏
                LaunchedEffect(controlsVisible) {
                    if (controlsVisible) {
                        delay(4500)
                        controlsVisible = false
                    }
                }
                LaunchedEffect(toast) {
                    if (toast.isNotBlank()) {
                        delay(2400)
                        toast = ""
                    }
                }

                // 恢复播放进度
                LaunchedEffect(curPath) {
                    if (curPath.isBlank()) return@LaunchedEffect
                    val pos = stateSaver.restorePositionMs(curPath)
                    if (pos > 0) resumeMs = pos
                }

                // 本地弹幕文件导入
                LaunchedEffect(localDanmakuUri) {
                    if (localDanmakuUri.isNullOrBlank()) return@LaunchedEffect
                    runCatching {
                        val repo: DanmakuRepository = GlobalContext.get().get()
                        val session = repo.loadLocalDanmakuFile(android.net.Uri.parse(localDanmakuUri), this@PlayerActivity)
                        if (session != null) {
                            danmakuItems = session.items
                            toast = "本地弹幕 ${session.items.size} 条"
                        } else {
                            toast = "弹幕文件解析失败（支持 xml/ass/srt）"
                        }
                    }.onFailure { toast = "弹幕导入失败: ${it.message}" }
                }

                // 在线弹幕加载
                LaunchedEffect(curPath, danmakuOnly, localDanmakuUri) {
                    if (curPath.isBlank() || danmakuOnly || !localDanmakuUri.isNullOrBlank()) return@LaunchedEffect
                    runCatching {
                        val koin = GlobalContext.get()
                        val repo: DanmakuRepository = koin.get()
                        val serverRepo: DanmakuServerRepository = koin.get()
                        serverRepo.initializeDefaultServers()
                        val server = serverRepo.getEnabledServers().first().firstOrNull()?.baseUrl
                            ?: return@runCatching
                        val title = AnimeEpisodeParser.resolveMediaTitle(curPath)
                        val episode = AnimeEpisodeParser.extractEpisodeNumber(curPath)?.toString().orEmpty()
                        if (title.isBlank()) return@runCatching
                        when (val r = repo.fetchDanmakuSession(title, episode, server)) {
                            is DanmakuSessionResult.Success -> {
                                danmakuItems = r.session.items
                                toast = "弹幕 ${r.session.items.size} 条"
                            }
                            is DanmakuSessionResult.Error -> {
                                toast = "弹幕加载失败: ${r.message}"
                            }
                        }
                    }.onFailure { toast = "弹幕不可用: ${it.message}" }
                }

                fun switchTo(newIndex: Int) {
                    if (playlist.isEmpty()) return
                    val idx = if (shuffle) playlist.indices.random()
                    else ((newIndex % playlist.size) + playlist.size) % playlist.size
                    curIndex = idx
                    curPath = playlist[idx]
                    resumeMs = null
                    view?.playFile(curPath)
                    toast = "播放 ${idx + 1}/${playlist.size} · ${displayMediaName(curPath)}"
                }

                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            MPVView(ctx).also { mpvView ->
                                view = mpvView
                                mpvViewRef = mpvView
                                mpvView.playerListener = object : MPVView.PlayerListener {
                                    override fun onTimePos(posSeconds: Double?) {
                                        stateSaver.update(posSeconds, null)
                                        mainHandler.post { timePos = posSeconds ?: 0.0 }
                                    }

                                    override fun onDuration(durationSeconds: Double?) {
                                        stateSaver.update(null, durationSeconds)
                                        mainHandler.post { duration = durationSeconds ?: 0.0 }
                                    }

                                    override fun onPauseChanged(pausedNow: Boolean) {
                                        mainHandler.post { paused = pausedNow }
                                    }

                                    override fun onEofReached(eofNow: Boolean) {
                                        mainHandler.post {
                                            eof = eofNow
                                            if (eofNow && repeatMode == 2) {
                                                mpvView.playFile(curPath)
                                            } else if (eofNow && autoPlayNextPref && playlist.size > 1) {
                                                switchTo(curIndex + 1)
                                            } else if (eofNow && closeOnEndPref) {
                                                finish()
                                            }
                                        }
                                    }

                                    override fun onLog(text: String) {
                                        if (verbose) mainHandler.post { toast = text.take(120) }
                                    }
                                }
                                if (!MPVLib.isAvailable) {
                                    toast = "原生库未加载：libplayer.so / libmpv.so 缺失或 ABI 不匹配"
                                } else {
                                    val config = MpvConfig(
                                        vo = voPref,
                                        gpuApi = gpuApiPref.ifBlank { "opengl" },
                                        gpuContext = gpuContextPref.ifBlank { "android" },
                                        profile = profile,
                                        hwdec = hwdec,
                                        forceYuv420p = false,
                                        tlsVerify = tlsVerify,
                                        userAgent = userAgent,
                                        cacheEnabled = cacheEnabled,
                                        cacheSizeKb = cacheSizeKb,
                                        hrSeek = hrSeek,
                                        speed = speed,
                                        verboseLogging = verbose,
                                        subtitleFontSize = subtitleFontSize,
                                        subtitleDelayMs = subtitleDelayMs,
                                        subtitleSpeed = subtitleSpeed,
                                        audioDelayMs = audioDelayMs,
                                        audioPitchCorrection = audioPitch,
                                        volumeMax = volumeMax,
                                        dynaudnorm = dynaudnorm,
                                        subtitleFontsDir = ctx.filesDir.absolutePath + "/fonts/",
                                        screenshotDirectory = ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)?.absolutePath.orEmpty()
                                    )
                                    val options = MpvOptions.build(config)
                                    // factory 只执行一次，collectAsState 首帧还是 initial 值，这里同步读取持久化偏好
                                    val anime4kNow = runBlocking { advancedPreferences.enableAnime4k.first() }
                                    val hdrNow = !anime4kNow && runBlocking { advancedPreferences.enableHdrToys.first() }
                                    val frcNow = runBlocking { advancedPreferences.enableFrc.first() }
                                    if (anime4kNow) {
                                        val a4kMode = runBlocking { uiPreferences.anime4kMode.first() }
                                        val a4kQuality = runBlocking { uiPreferences.anime4kQuality.first() }
                                        val mode = runCatching { com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.valueOf(a4kMode) }.getOrDefault(com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.B_PLUS)
                                        val quality = runCatching { com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.valueOf(a4kQuality) }.getOrDefault(com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.BALANCED)
                                        val chain = com.example.alistmpv.domain.anime4k.Anime4KManager(ctx)
                                            .let { mgr -> if (mgr.initialize()) mgr.getShaderChain(mode, quality) else "" }
                                        if (chain.isNotBlank()) options["glsl-shaders"] = chain
                                    } else if (hdrNow) {
                                        val tone = runCatching { com.example.alistmpv.domain.hdr.HdrToysManager.ToneMapping.valueOf(runBlocking { uiPreferences.hdrtTone.first() }) }.getOrDefault(com.example.alistmpv.domain.hdr.HdrToysManager.ToneMapping.BT2390)
                                        val gamut = runCatching { com.example.alistmpv.domain.hdr.HdrToysManager.GamutMapping.valueOf(runBlocking { uiPreferences.hdrtGamut.first() }) }.getOrDefault(com.example.alistmpv.domain.hdr.HdrToysManager.GamutMapping.BOTTOSSON)
                                        val applied = com.example.alistmpv.domain.hdr.HdrToysManager(ctx)
                                            .apply(com.example.alistmpv.domain.hdr.HdrToysManager.Profile(tone, gamut))
                                        if (!applied) toast = "HDR Toys shader 不可用"
                                    }
                                    val ok = mpvView.initialize(
                                        path = curPath.ifBlank { null },
                                        voArg = config.vo,
                                        configDir = ctx.filesDir.absolutePath + "/mpv",
                                        cacheDir = ctx.cacheDir.absolutePath + "/mpv",
                                        options = options,
                                        postOptions = mapOf(
                                            "vo" to config.vo,
                                            "gpu-api" to config.gpuApi,
                                            "gpu-context" to config.gpuContext
                                        )
                                    )
                                    if (!ok) toast = mpvView.lastError ?: "mpv 初始化失败"
                                    else {
                                        volumeNow = mpvView.getVolume()
                                        if (frcNow) {
                                            val r = startFrc()
                                            frcActive = r.startsWith("FRC 已启用")
                                            toast = r
                                        }
                                        stateSaver.start(curPath)
                                        resumeMs?.let { ms ->
                                            if (ms > 0) {
                                                mpvView.seekTo(ms / 1000.0)
                                                toast = "已恢复进度 ${ms / 1000}s"
                                            }
                                        }
                                        if (curPath.isNotBlank()) {
                                            // 自动加载同目录同名外挂字幕
                                            runCatching {
                                                val f = File(curPath)
                                                val dir = f.parentFile
                                                if (dir != null) {
                                                    val base = f.nameWithoutExtension
                                                    for (ext in listOf("srt", "ass", "ssa", "vtt")) {
                                                        val sub = File(dir, "$base.$ext")
                                                        if (sub.exists()) {
                                                            mpvView.addSubtitle(sub.absolutePath)
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onRelease = { stopFrc(); it.destroy(); mpvViewRef = null }
                    )

                    // 弹幕层（画中画下不叠加）
                    if (!pipMode) {
                        DanmakuOverlay(
                            items = danmakuItems,
                            positionMs = (timePos * 1000).toLong(),
                            enabled = danmakuEnabled,
                            textSizeSp = dmTextSize,
                            opacity = dmOpacity,
                            durationOnScreenMs = dmDuration,
                            area = dmArea,
                            maxCount = dmMax
                        )
                    }

                    // 手势层：单击显隐控件；双击左/右快退快进、双击中间播放/暂停；左右滑动寻道；左右侧上下滑动亮度/音量；长按倍速；双指缩放
                    if (!pipMode) {
                        Box(
                            modifier = Modifier.fillMaxSize()
                                .pointerInput(pinchZoomOn) {
                                    if (pinchZoomOn) {
                                        detectTransformGestures { _, _, zoomChange, _ ->
                                            if (zoomChange != 1f && MPVLib.isAvailable) {
                                                videoZoomScale = (videoZoomScale * zoomChange).coerceIn(1f, 8f)
                                                val log2 = kotlin.math.ln(videoZoomScale.toDouble()) / kotlin.math.ln(2.0)
                                                MPVLib.setPropertyDouble("video-zoom", log2)
                                                gestureHint = GestureHint.Zoom((videoZoomScale * 100).toInt())
                                                zoomHintJob?.cancel()
                                                zoomHintJob = scope.launch {
                                                    delay(700)
                                                    if (gestureHint is GestureHint.Zoom) gestureHint = null
                                                }
                                            }
                                        }
                                    }
                                }
                                .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startPos = down.position
                                    val screenW = size.width.toFloat().coerceAtLeast(1f)
                                    val screenH = size.height.toFloat().coerceAtLeast(1f)
                                    val slop = viewConfiguration.touchSlop
                                    var dragging = false
                                    var longPressed = false
                                    var longPressJob: Job? = null
                                    var seekDelta = 0.0
                                    var seekTarget = timePos
                                    var verticalMode = 0 // 1 亮度, 2 音量
                                    val startVolume = volumeNow.toFloat()
                                    val startBrightness = brightnessValue
                                    val startSeekPos = timePos
                                    val spanSec = maxOf(30.0, minOf(duration, 600.0)) * (seekSensitivityPref / 16f)

                                    if (gestureLongPressOn) {
                                        longPressJob = scope.launch {
                                            delay(viewConfiguration.longPressTimeoutMillis)
                                            if (view != null) {
                                                longPressed = true
                                                val lpSpeed = (longPressSpeedPct / 100f).coerceIn(1.25f, 4f)
                                                view?.setSpeed(lpSpeed)
                                                gestureHint = GestureHint.Speed(lpSpeed)
                                            }
                                        }
                                    }

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        // 双指捏合期间不触发单指手势（缩放由 detectTransformGestures 处理）
                                        if (event.changes.count { it.pressed } > 1) {
                                            longPressJob?.cancel()
                                            dragging = false
                                            verticalMode = -1
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            longPressJob?.cancel()
                                            val wasConsumed = change.isConsumed
                                            if (longPressed) {
                                                view?.setSpeed(speedNow)
                                                gestureHint = null
                                            } else if (dragging) {
                                                if (verticalMode == 0 && seekDelta != 0.0) {
                                                    view?.seekTo(seekTarget)
                                                }
                                                gestureHint = null
                                            } else if (!wasConsumed) {
                                                // 单击/双击判定（对齐原版：双击左快退 / 双击右快进 / 双击中间播放暂停）
                                                val now = SystemClock.uptimeMillis()
                                                if (now - lastTapUp <= viewConfiguration.doubleTapTimeoutMillis) {
                                                    lastTapUp = 0L
                                                    pendingTapJob?.cancel()
                                                    pendingTapJob = null
                                                    val tapX = startPos.x
                                                    when {
                                                        doubleTapSeekOn && tapX < screenW / 3f -> {
                                                            val step = seekStepPref.toDouble()
                                                            val target = (timePos - step).coerceAtLeast(0.0)
                                                            view?.seekTo(target)
                                                            if (doubleTapRippleOn) {
                                                                gestureHint = GestureHint.Seek(-step, target)
                                                                scope.launch {
                                                                    delay(650)
                                                                    if (gestureHint is GestureHint.Seek) gestureHint = null
                                                                }
                                                            }
                                                        }
                                                        doubleTapSeekOn && tapX > screenW * 2f / 3f -> {
                                                            val step = seekStepPref.toDouble()
                                                            val target = if (duration > 0) (timePos + step).coerceAtMost(duration) else timePos + step
                                                            view?.seekTo(target)
                                                            if (doubleTapRippleOn) {
                                                                gestureHint = GestureHint.Seek(step, target)
                                                                scope.launch {
                                                                    delay(650)
                                                                    if (gestureHint is GestureHint.Seek) gestureHint = null
                                                                }
                                                            }
                                                        }
                                                        gestureDoubleTapOn -> {
                                                            view?.command("cycle", "pause")
                                                        }
                                                    }
                                                } else {
                                                    lastTapUp = now
                                                    pendingTapJob?.cancel()
                                                    val tapX = startPos.x
                                                    val centerTap = tapX >= screenW / 3f && tapX < screenW * 2f / 3f
                                                    pendingTapJob = scope.launch {
                                                        delay(viewConfiguration.doubleTapTimeoutMillis)
                                                        if (centerSingleTapOn && centerTap) {
                                                            view?.command("cycle", "pause")
                                                        } else {
                                                            controlsVisible = !controlsVisible
                                                        }
                                                    }
                                                }
                                            }
                                            break
                                        }
                                        val delta = change.position - startPos
                                        if (!dragging && !longPressed &&
                                            (abs(delta.x) > slop || abs(delta.y) > slop)
                                        ) {
                                            longPressJob?.cancel()
                                            dragging = true
                                            if (abs(delta.x) > abs(delta.y)) {
                                                if (gestureSeekOn) verticalMode = 0
                                                else verticalMode = -1
                                            } else {
                                                if (gestureVerticalOn) {
                                                    verticalMode = if ((startPos.x > screenW / 2f) != swapSliders) 2 else 1
                                                } else {
                                                    verticalMode = -1
                                                }
                                            }
                                        }
                                        if (dragging) {
                                            change.consume()
                                            if (verticalMode == 0) {
                                                seekDelta = (delta.x / screenW) * spanSec
                                                seekTarget = (startSeekPos + seekDelta).coerceIn(0.0, maxOf(0.0, duration))
                                                if (showSeekTimePref || showTimeSwipePref || showSeekBarOnSwipePref) {
                                                    gestureHint = GestureHint.Seek(seekDelta, seekTarget)
                                                } else {
                                                    gestureHint = null
                                                }
                                            } else if (verticalMode == 1) {
                                                val frac = -delta.y / screenH
                                                val nb = (startBrightness + frac).coerceIn(0.01f, 1f)
                                                brightnessValue = nb
                                                window.attributes = window.attributes.apply { screenBrightness = nb }
                                                gestureHint = GestureHint.Brightness((nb * 100).toInt())
                                            } else if (verticalMode == 2) {
                                                val frac = -delta.y / screenH
                                                val nv = (startVolume + frac * 100f).coerceIn(0f, 100f)
                                                volumeNow = nv.toInt()
                                                view?.setVolume(nv)
                                                gestureHint = GestureHint.Volume(volumeNow)
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }

                    if (!pipMode && controlsVisible) {
                        val toolMap: Map<String, PlayerTool> = mapOf(
                            PlayerToolId.EPISODES.id to PlayerTool(
                                id = PlayerToolId.EPISODES.id,
                                icon = Icons.Filled.PlaylistPlay,
                                label = PlayerToolId.EPISODES.label
                            ) {
                                if (playlist.size <= 1) toast = "当前仅一个视频"
                                else showEpisodes = true
                            },
                            PlayerToolId.ROTATE.id to PlayerTool(
                                id = PlayerToolId.ROTATE.id,
                                icon = Icons.Filled.ScreenRotation,
                                label = PlayerToolId.ROTATE.label
                            ) {
                                requestedOrientation = if (requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE)
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                toast = "屏幕旋转"
                            },
                            PlayerToolId.DECODER.id to PlayerTool(
                                id = PlayerToolId.DECODER.id,
                                text = if (hwdec == "no") "SW" else "HW+",
                                label = "解码器: ${if (hwdec == "no") "SW" else "HW+"}"
                            ) {
                                val next = if (hwdec == "no") "mediacodec" else "no"
                                scope.launch { decoderPreferences.setHwdec(next) }
                                view?.command("set", "hwdec", next)
                                toast = "解码器: ${if (next == "no") "SW" else "HW+"}"
                            },
                            PlayerToolId.CAST.id to PlayerTool(
                                id = PlayerToolId.CAST.id,
                                icon = Icons.Filled.Cast,
                                label = PlayerToolId.CAST.label
                            ) {
                                controlsVisible = false
                                com.example.alistmpv.dlna.DlnaCastActivity.start(context)
                            },
                            PlayerToolId.HDR.id to PlayerTool(
                                id = PlayerToolId.HDR.id,
                                icon = Icons.Filled.HdrOn,
                                label = PlayerToolId.HDR.label,
                                active = hdrOn
                            ) {
                                val next = !hdrOn
                                scope.launch { advancedPreferences.setEnableHdrToys(next) }
                                val mgr = com.example.alistmpv.domain.hdr.HdrToysManager(context)
                                val tone = runCatching { com.example.alistmpv.domain.hdr.HdrToysManager.ToneMapping.valueOf(runBlocking { uiPreferences.hdrtTone.first() }) }.getOrDefault(com.example.alistmpv.domain.hdr.HdrToysManager.ToneMapping.BT2390)
                                val gamut = runCatching { com.example.alistmpv.domain.hdr.HdrToysManager.GamutMapping.valueOf(runBlocking { uiPreferences.hdrtGamut.first() }) }.getOrDefault(com.example.alistmpv.domain.hdr.HdrToysManager.GamutMapping.BOTTOSSON)
                                if (next) mgr.apply(com.example.alistmpv.domain.hdr.HdrToysManager.Profile(tone, gamut)) else mgr.clear()
                                toast = if (next) "HDR 屏幕输出已开启" else "HDR 屏幕输出已关闭"
                            },
                            PlayerToolId.AUDIO.id to PlayerTool(
                                id = PlayerToolId.AUDIO.id,
                                icon = Icons.Filled.Audiotrack,
                                label = PlayerToolId.AUDIO.label
                            ) {
                                tracks = view?.trackList().orEmpty().filter { it.type == "audio" }
                                showTracks = true
                            },
                            PlayerToolId.EQUALIZER.id to PlayerTool(
                                id = PlayerToolId.EQUALIZER.id,
                                icon = Icons.Filled.Equalizer,
                                label = PlayerToolId.EQUALIZER.label
                            ) {
                                showEqualizer = true
                            },
                            PlayerToolId.SUBTITLE.id to PlayerTool(
                                id = PlayerToolId.SUBTITLE.id,
                                icon = Icons.Filled.Subtitles,
                                label = PlayerToolId.SUBTITLE.label
                            ) {
                                tracks = view?.trackList().orEmpty().filter { it.type == "sub" }
                                showTracks = true
                            },
                            PlayerToolId.BOOKMARK.id to PlayerTool(
                                id = PlayerToolId.BOOKMARK.id,
                                icon = Icons.Filled.BookmarkBorder,
                                label = PlayerToolId.BOOKMARK.label
                            ) {
                                scope.launch {
                                    bookmarks = uiPreferences.getBookmarks(curPath)
                                    showBookmarks = true
                                }
                            },
                            PlayerToolId.SPEED.id to PlayerTool(
                                id = PlayerToolId.SPEED.id,
                                icon = Icons.Filled.Speed,
                                label = PlayerToolId.SPEED.label
                            ) {
                                showSpeedDialog = true
                            },
                            PlayerToolId.BACKGROUND.id to PlayerTool(
                                id = PlayerToolId.BACKGROUND.id,
                                icon = Icons.Filled.PictureInPictureAlt,
                                label = PlayerToolId.BACKGROUND.label,
                                active = backgroundPlay
                            ) {
                                backgroundPlay = !backgroundPlay
                                allowAutoPip = backgroundPlay
                                toast = if (backgroundPlay) "后台播放已开启：按 Home 键进入画中画继续播放"
                                else "后台播放已关闭"
                            },
                            PlayerToolId.REPEAT.id to PlayerTool(
                                id = PlayerToolId.REPEAT.id,
                                icon = Icons.Filled.Repeat,
                                label = PlayerToolId.REPEAT.label,
                                active = repeatMode != 0
                            ) {
                                repeatMode = (repeatMode + 1) % 3
                                view?.command(
                                    "set", "loop-file",
                                    if (repeatMode == 1) "inf" else "no"
                                )
                                toast = when (repeatMode) {
                                    1 -> "重复模式：单文件循环"
                                    2 -> "重复模式：列表循环"
                                    else -> "重复模式：关闭"
                                }
                            },
                            PlayerToolId.SHUFFLE.id to PlayerTool(
                                id = PlayerToolId.SHUFFLE.id,
                                icon = Icons.Filled.Shuffle,
                                label = PlayerToolId.SHUFFLE.label,
                                active = shuffle
                            ) {
                                shuffle = !shuffle
                                toast = if (shuffle) "随机播放：开" else "随机播放：关"
                            },
                            PlayerToolId.ZOOM.id to PlayerTool(
                                id = PlayerToolId.ZOOM.id,
                                icon = Icons.Filled.ZoomOutMap,
                                label = PlayerToolId.ZOOM.label
                            ) {
                                zoomIdx = (zoomIdx + 1) % 3
                                val panscan = when (zoomIdx) {
                                    0 -> "0"
                                    1 -> "0.5"
                                    else -> "1"
                                }
                                view?.command("set", "panscan", panscan)
                                toast = when (zoomIdx) {
                                    0 -> "视频缩放：适应"
                                    1 -> "视频缩放：填充"
                                    else -> "视频缩放：裁剪"
                                }
                            },
                            PlayerToolId.CLIP.id to PlayerTool(
                                id = PlayerToolId.CLIP.id,
                                icon = Icons.Filled.ContentCut,
                                label = PlayerToolId.CLIP.label
                            ) {
                                clipStartText = formatClock(timePos)
                                clipEndText = formatClock(duration)
                                showClip = true
                            },
                            PlayerToolId.FRC.id to PlayerTool(
                                id = PlayerToolId.FRC.id,
                                icon = Icons.Filled.SlowMotionVideo,
                                label = PlayerToolId.FRC.label,
                                active = frcActive
                            ) {
                                if (frcActive) {
                                    stopFrc()
                                    frcActive = false
                                    scope.launch { advancedPreferences.setEnableFrc(false) }
                                    toast = "运动补帧已关闭"
                                } else {
                                    val r = startFrc()
                                    frcActive = r.startsWith("FRC 已启用")
                                    scope.launch { advancedPreferences.setEnableFrc(frcActive) }
                                    toast = r
                                }
                            }
                        )
                        val order = if (toolOrderPref.isEmpty()) PlayerToolId.defaultOrder else toolOrderPref
                        val orderedIds = order + toolMap.keys.filter { it !in order }
                        val tools = orderedIds.mapNotNull { id ->
                            if (id in toolDisabled) null else toolMap[id]
                        }
                        // 从 mpv 读取媒体信息，生成原版标题下方的画质标签行
                        val codecBadges = listOf(
                            runCatching {
                                val w = MPVLib.getPropertyInt("video-params/w")
                                val h = MPVLib.getPropertyInt("video-params/h")
                                if (w != null && h != null && w > 0 && h > 0)
                                    if (h >= 2160) "4K" else if (h >= 1440) "1440p" else if (h >= 1080) "1080p" else if (h >= 720) "720p" else "${h}p"
                                else null
                            }.getOrNull(),
                            // 原版 HDR 标签：从 mpv 的 video-params/primaries、transfer、trc 判断 HDR10 / Dolby Vision
                            runCatching {
                                val transfer = MPVLib.getPropertyString("video-params/transfer").orEmpty()
                                val trc = MPVLib.getPropertyString("video-params/trc").orEmpty()
                                val primaries = MPVLib.getPropertyString("video-params/primaries").orEmpty()
                                val hdr = "$transfer $trc $primaries"
                                when {
                                    hdr.contains("smpte2084", true) || hdr.contains("pq", true) -> "HDR10"
                                    hdr.contains("dolby", true) || hdr.contains("hlg", true) -> "HDR"
                                    transfer.isNotBlank() || primaries.isNotBlank() || trc.isNotBlank() -> "SDR"
                                    else -> null
                                }
                            }.getOrNull(),
                            runCatching {
                                val c = MPVLib.getPropertyString("video-codec").orEmpty()
                                when {
                                    c.contains("hevc", true) || c.contains("h265", true) -> "H.265"
                                    c.contains("av1", true) -> "AV1"
                                    c.contains("h264", true) -> "H.264"
                                    else -> null
                                }
                            }.getOrNull(),
                            runCatching {
                                val c = MPVLib.getPropertyString("audio-codec-name").orEmpty()
                                when {
                                    c.contains("aac", true) -> "AAC"
                                    c.contains("ac3", true) || c.contains("eac3", true) -> "Dolby"
                                    c.contains("flac", true) -> "FLAC"
                                    else -> null
                                }
                            }.getOrNull(),
                            runCatching {
                                val fmt = MPVLib.getPropertyString("video-params/pixelformat").orEmpty()
                                when {
                                    fmt.contains("p010", true) || fmt.contains("yuv420p10", true) ||
                                        fmt.contains("yuv422p10", true) || fmt.contains("yuv444p10", true) ||
                                        fmt.contains("p016", true) || fmt.contains("yuv420p12", true) -> "10-bit"
                                    fmt.isNotBlank() -> "8-bit"
                                    else -> null
                                }
                            }.getOrNull(),
                            runCatching { MPVLib.getPropertyInt("audio-params/channel-count") }.getOrNull()?.let { "$it.0" }
                        ).filterNotNull()
                        Box(
                            modifier = Modifier.then(
                                if (safeAreaPref) Modifier.displayCutoutPadding() else Modifier
                            )
                        ) {
                        PlayerControlsOverlay(
                            index = curIndex,
                            total = playlist.size,
                            title = if (curPath.isBlank()) "未指定媒体" else displayMediaName(curPath),
                            timePos = timePos,
                            duration = duration,
                            paused = paused || eof,
                            tools = tools,
                            controlScale = controlScale / 100f,
                            showPrevNext = enablePrevNextNavPref,
                            codecBadges = if (mediaBadgesPref) codecBadges else emptyList(),
                            panelOpacity = panelOpacityPref / 100f,
                            onMediaInfo = { com.example.alistmpv.ui.mediainfo.MediaInfoActivity.start(context, curPath) },
                            onBack = { finish() },
                            onSeek = { seconds -> view?.seekTo(seconds) },
                            onPrev = { switchTo(curIndex - 1) },
                            onNext = { switchTo(curIndex + 1) },
                            onPlayPause = { view?.setPause(!paused) }
                        )
                        }
                    }

                    // 常驻状态信息条（原版显示组）：控件隐藏时左上角小字信息
                    if (!pipMode && !controlsVisible && statusInfoBarModePref != "无") {
                        val infoText = buildString {
                            append(formatClock(timePos))
                            if (duration > 0) append(" / ").append(formatClock(duration))
                            append(" · ").append(displayMediaName(curPath))
                            if (statusInfoBarModePref == "详细") {
                                append(" · ")
                                append("%.2fx".format(Locale.US, speedNow))
                                append(" · ")
                                append(if (hwdec == "no") "SW" else "HW+")
                            }
                        }
                        Text(
                            text = infoText,
                            color = Color(0xFFD0D6E8),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 18.dp, top = 40.dp, end = 120.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x99000000))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    gestureHint?.let { hint ->
                        val (icon, text) = when (hint) {
                            is GestureHint.Seek -> (if (hint.deltaSeconds >= 0) Icons.Filled.FastForward else Icons.Filled.FastRewind) to
                                "${if (hint.deltaSeconds >= 0) "+" else "-"}${"%.1f".format(Locale.US, abs(hint.deltaSeconds))}s  ${formatClock(hint.targetSeconds)}"
                            is GestureHint.Brightness -> Icons.Filled.BrightnessHigh to "亮度 ${hint.percent}%"
                            is GestureHint.Volume -> Icons.Filled.VolumeUp to "音量 ${hint.percent}%"
                            is GestureHint.Speed -> Icons.Filled.Speed to "倍速 ${"%.1f".format(Locale.US, hint.speed)}x"
                            is GestureHint.Zoom -> Icons.Filled.ZoomIn to "缩放 ${hint.percent}%"
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xCC1B1B1F))
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            }
                            // 原版「滑动快进/快退时显示进度条」：弹层底部加一条进度预览
                            if (hint is GestureHint.Seek && showSeekBarOnSwipePref && duration > 0) {
                                Spacer(Modifier.height(10.dp))
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { (hint.targetSeconds / duration).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.width(200.dp),
                                    color = Color(0xFFBCCAFB),
                                    trackColor = Color(0x33FFFFFF)
                                )
                            }
                        }
                    }

                    // 退出播放提示：开启后首次按返回提示「再按一次退出」
                    androidx.activity.compose.BackHandler {
                        if (exitPromptPref) {
                            val now = SystemClock.uptimeMillis()
                            if (now - lastBackPress < 2000) {
                                finish()
                            } else {
                                lastBackPress = now
                                toast = "再按一次返回键退出播放"
                            }
                        } else {
                            finish()
                        }
                    }

                    if (!pipMode && showSpeedDialog) {
                        SpeedPickerDialog(
                            current = speedNow,
                            onPick = { s ->
                                speedNow = s
                                view?.setSpeed(s)
                                scope.launch { playerPreferences.setSpeed(s) }
                                showSpeedDialog = false
                                toast = "播放速度 ${"%.2f".format(Locale.US, s)}x"
                            },
                            onAdjust = { s ->
                                speedNow = s
                                view?.setSpeed(s)
                                scope.launch { playerPreferences.setSpeed(s) }
                            },
                            onDismiss = { showSpeedDialog = false }
                        )
                    }

                    if (!pipMode && toast.isNotBlank()) {
                        Text(
                            text = toast,
                            color = Color.White,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 72.dp, start = 24.dp, end = 24.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xCC1B1B1F))
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }

                    if (!pipMode && showTracks) {
                        TrackSelectionDialog(
                            tracks = tracks,
                            title = if (tracks.firstOrNull()?.type == "audio") "音轨" else "字幕",
                            onSearchSubtitle = if (tracks.firstOrNull()?.type != "audio") {
                                {
                                    showTracks = false
                                    runCatching {
                                        val intent = Intent(context, com.example.alistmpv.ui.subtitle.SubtitleSearchActivity::class.java)
                                            .putExtra("media", curPath)
                                        context.startActivity(intent)
                                    }
                                }
                            } else null,
                            onTranslateSubtitle = if (tracks.firstOrNull()?.type != "audio") {
                                {
                                    showTracks = false
                                    val subFile = File(curPath)
                                    val ext = subFile.extension.lowercase()
                                    if (ext in listOf("srt", "vtt", "ass", "ssa") && subFile.isFile) {
                                        com.example.alistmpv.ui.ai.AiSubtitleActivity.startForSubtitle(
                                            context, subFile.absolutePath
                                        )
                                    } else {
                                        com.example.alistmpv.ui.ai.AiSubtitleActivity.start(context)
                                    }
                                }
                            } else null,
                            onSelect = { t ->
                                if (t.type == "audio") view?.setAudioTrack(t.id)
                                else if (t.type == "sub") view?.setSubtitleTrack(t.id)
                                showTracks = false
                            },
                            onDismiss = { showTracks = false }
                        )
                    }

                    if (!pipMode && showEpisodes) {
                        EpisodePickerDialog(
                            playlist = playlist,
                            curIndex = curIndex,
                            onPick = { idx ->
                                showEpisodes = false
                                switchTo(idx)
                            },
                            onDismiss = { showEpisodes = false }
                        )
                    }

                    if (!pipMode && showBookmarks) {
                        BookmarkDialog(
                            bookmarks = bookmarks,
                            positionMs = (timePos * 1000).toLong(),
                            onAdd = { note ->
                                scope.launch {
                                    uiPreferences.addBookmark(curPath, (timePos * 1000).toLong(), note)
                                    bookmarks = uiPreferences.getBookmarks(curPath)
                                    toast = "已添加书签 ${formatClock(timePos)}"
                                }
                            },
                            onSeek = { b ->
                                view?.seekTo(b.positionMs / 1000.0)
                                showBookmarks = false
                                toast = "跳转到 ${formatClock(b.positionMs / 1000.0)}"
                            },
                            onDelete = { b ->
                                scope.launch {
                                    uiPreferences.removeBookmark(curPath, b.createdAt)
                                    bookmarks = uiPreferences.getBookmarks(curPath)
                                }
                            },
                            onDismiss = { showBookmarks = false }
                        )
                    }

                    if (!pipMode && showClip) {
                        ClipDialog(
                            startText = clipStartText,
                            endText = clipEndText,
                            running = clipRunning,
                            curPosText = formatClock(timePos),
                            durationText = formatClock(duration),
                            onStartChange = { clipStartText = it },
                            onEndChange = { clipEndText = it },
                            onSetStart = { clipStartText = formatClock(timePos) },
                            onSetEnd = { clipEndText = formatClock(timePos) },
                            onExport = {
                                val startMs = VideoClipper.parseClockToMs(clipStartText)
                                val endMs = VideoClipper.parseClockToMs(clipEndText)
                                when {
                                    startMs == null || endMs == null -> toast = "时间格式无效（示例：00:05 或 12.5）"
                                    endMs <= startMs -> toast = "结束时间需大于开始时间"
                                    clipRunning -> Unit
                                    else -> scope.launch {
                                        clipRunning = true
                                        val r = VideoClipper.clip(context, curPath, startMs, endMs)
                                        clipRunning = false
                                        if (r.ok) showClip = false
                                        toast = r.message
                                    }
                                }
                            },
                            onDismiss = { if (!clipRunning) showClip = false }
                        )
                    }

                    if (!pipMode && showEqualizer) {
                        EqualizerDialog(
                            onBass = { v -> runCatching { MPVLib.setPropertyString("af", "lavfi=[equalizer=f=100:width_type=o:w=1:g=$v]") } },
                            onTreble = { v -> runCatching { MPVLib.setPropertyString("af", "lavfi=[equalizer=f=4000:width_type=o:w=1:g=$v]") } },
                            onReset = { runCatching { MPVLib.setPropertyString("af", "") } },
                            onDismiss = { showEqualizer = false }
                        )
                    }
                }

                // 避免未使用告警
                if (eof && duration < 0) Unit
            }
        }
    }

    companion object {
        const val EXTRA_PATH = "path"
        const val EXTRA_DANMAKU_URI = "danmaku_uri"
        const val EXTRA_PLAYLIST = "playlist"
        const val EXTRA_INDEX = "playlist_index"
        @Volatile
        private var lastSavedBrightness: Float = -1f

        fun start(context: Context, path: String) {
            context.startActivity(
                Intent(context, PlayerActivity::class.java).putExtra(EXTRA_PATH, path)
            )
        }

        /** 带播放列表（文件夹内多个视频 + 起始序号）打开播放器。 */
        fun startPlaylist(context: Context, paths: ArrayList<String>, index: Int) {
            val intent = Intent(context, PlayerActivity::class.java)
                .putStringArrayListExtra(EXTRA_PLAYLIST, paths)
                .putExtra(EXTRA_INDEX, index)
                .putExtra(EXTRA_PATH, paths.getOrNull(index).orEmpty())
            context.startActivity(intent)
        }

        /** 打开本地弹幕文件（danmakuOnly=true 时只展示导入的弹幕，不发起在线匹配）。 */
        fun start(context: Context, danmakuUri: android.net.Uri, danmakuOnly: Boolean) {
            context.startActivity(
                Intent(context, PlayerActivity::class.java)
                    .putExtra(EXTRA_DANMAKU_URI, danmakuUri.toString())
                    .putExtra("danmaku_only", danmakuOnly)
            )
        }
    }
}

@Composable
private fun EpisodePickerDialog(
    playlist: List<String>,
    curIndex: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择分集", color = Color.White) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                itemsIndexed(playlist) { idx, path ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (idx == curIndex) Color(0xFF2A3A66) else Color.Transparent)
                            .clickable { onPick(idx) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${idx + 1}.",
                            color = Color(0xFF9FB0F0),
                            fontSize = 15.sp,
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            File(path).name,
                            color = Color.White,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}

@Composable
private fun BookmarkDialog(
    bookmarks: List<UiPreferences.Bookmark>,
    positionMs: Long,
    onAdd: (String) -> Unit,
    onSeek: (UiPreferences.Bookmark) -> Unit,
    onDelete: (UiPreferences.Bookmark) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    val sdf = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("书签", color = Color.White) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("备注（可选）", color = Color(0xFF9A9CA6), fontSize = 14.sp) },
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onAdd(note.trim())
                        note = ""
                    }) { Text("添加 ${formatClock(positionMs / 1000.0)}") }
                }
                Spacer(Modifier.height(12.dp))
                if (bookmarks.isEmpty()) {
                    Text("暂无书签。点击上方按钮在当前进度添加。", color = Color(0xFF9A9CA6), fontSize = 14.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                        itemsIndexed(bookmarks, key = { _, b -> b.createdAt }) { _, b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSeek(b) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = Color(0xFFBCCAFB),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatClock(b.positionMs / 1000.0),
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(sdf.format(Date(b.createdAt)), color = Color(0xFF9A9CA6), fontSize = 12.sp)
                                    }
                                    if (b.note.isNotBlank()) {
                                        Text(
                                            b.note,
                                            color = Color(0xFFC7D0F0),
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onDelete(b) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "删除书签", tint = Color(0xFF9A9CA6))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}

@Composable
private fun ClipDialog(
    startText: String,
    endText: String,
    running: Boolean,
    curPosText: String,
    durationText: String,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onSetStart: () -> Unit,
    onSetEnd: () -> Unit,
    onExport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("视频剪辑（导出片段）", color = Color.White) },
        text = {
            Column {
                Text(
                    "当前进度 $curPosText / 总时长 $durationText。不重新编码，直接复制所选区间（起点对齐关键帧），仅支持本地文件。",
                    color = Color(0xFFC7D0F0),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = startText,
                    onValueChange = onStartChange,
                    label = { Text("开始时间") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onSetStart) { Text("开始=当前位置") }
                    TextButton(onClick = onSetEnd) { Text("结束=当前位置") }
                }
                OutlinedTextField(
                    value = endText,
                    onValueChange = onEndChange,
                    label = { Text("结束时间") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (running) {
                    Spacer(Modifier.height(10.dp))
                    Text("正在导出片段…", color = Color(0xFFBCCAFB), fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = onExport, enabled = !running) {
                Text(if (running) "导出中…" else "导出片段")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !running) { Text("取消", color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}

@Composable
private fun PlayerControlsOverlay(
    index: Int,
    total: Int,
    title: String,
    timePos: Double,
    duration: Double,
    paused: Boolean,
    tools: List<PlayerTool>,
    controlScale: Float = 1f,
    showPrevNext: Boolean = true,
    codecBadges: List<String> = emptyList(),
    panelOpacity: Float = 1f,
    onMediaInfo: () -> Unit = {},
    onBack: () -> Unit,
    onSeek: (Double) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to Color(0x99000000).copy(alpha = 0.6f * panelOpacity),
                    0.22f to Color(0x00000000),
                    0.62f to Color(0x00000000),
                    1f to Color(0xCC000000).copy(alpha = 0.8f * panelOpacity)
                )
            )
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 16.dp, top = 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回箭头", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${index + 1}/$total • $title",
                color = com.example.alistmpv.ui.neoplayer.NeoColors.playerTitle,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                onMediaInfo()
            }) {
                Icon(
                    androidx.compose.material.icons.Icons.Filled.Info,
                    contentDescription = "媒体信息",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        // 原版标题下方的画质标签行：分辨率 / HDR / 编码 / 音频 / 位深 / 声道
        if (codecBadges.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(start = 48.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                codecBadges.forEach { badge ->
                    Text(badge, color = Color(0xFFD0D6E8), fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatClock(timePos), color = Color.White, fontSize = 15.sp)
            Spacer(Modifier.width(12.dp))
            WavySeekBar(
                progress = if (duration > 0) (timePos / duration).toFloat() else 0f,
                modifier = Modifier.weight(1f).height(46.dp),
                onSeek = { frac -> if (duration > 0) onSeek(frac * duration) }
            )
            Spacer(Modifier.width(12.dp))
            Text(formatClock(duration), color = Color.White, fontSize = 15.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showPrevNext) {
                IconButton(onClick = onPrev, modifier = Modifier.size((64 * controlScale).dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size((38 * controlScale).dp))
                }
                Spacer(Modifier.width((22 * controlScale).dp))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size((76 * controlScale).dp)) {
                Icon(
                    if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (paused) "播放" else "暂停",
                    tint = Color.White,
                    modifier = Modifier.size((52 * controlScale).dp)
                )
            }
            if (showPrevNext) {
                Spacer(Modifier.width((22 * controlScale).dp))
                IconButton(onClick = onNext, modifier = Modifier.size((64 * controlScale).dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size((38 * controlScale).dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tools.forEach { tool ->
                val toolSize = (48 * controlScale).dp
                Box(
                    modifier = Modifier
                        .size(toolSize)
                        .clip(CircleShape)
                        .clickable(onClick = tool.onClick),
                    contentAlignment = Alignment.Center
                ) {
                    val tint = if (tool.active) com.example.alistmpv.ui.neoplayer.NeoColors.playerAccent else Color(0xFFE6E8F0)
                    if (tool.icon != null) {
                        Icon(tool.icon, contentDescription = tool.label, tint = tint, modifier = Modifier.size((25 * controlScale).dp))
                    } else {
                        Text(
                            tool.text ?: "",
                            color = tint,
                            fontSize = (15 * controlScale).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** 原版风格波浪进度条：底轨 + 已播放正弦波纹 + 进度点，支持点击/拖动定位。 */
@Composable
private fun WavySeekBar(progress: Float, modifier: Modifier = Modifier, onSeek: (Float) -> Unit) {
    var widthPx by remember { mutableIntStateOf(1) }
    val frac = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .onSizeChanged { widthPx = maxOf(1, it.width) }
            .pointerInput(Unit) {
                detectTapGestures { off -> onSeek((off.x / widthPx).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            }
    ) {
        val w = size.width
        val mid = size.height / 2f
        val amp = size.height * 0.16f
        val stroke = 3.dp.toPx()
        val px = w * frac
        val accent = com.example.alistmpv.ui.neoplayer.NeoColors.playerAccent
        // 底轨（未播放部分）
        drawLine(Color(0xFF7C8196), Offset(0f, mid), Offset(w, mid), strokeWidth = stroke)
        // 已播放部分：平直高亮线 + 正弦波纹（原版风格）
        if (px > 0f) {
            drawLine(accent, Offset(0f, mid), Offset(px, mid), strokeWidth = stroke)
            val path = Path()
            var x = 0f
            val step = 3f
            while (x <= px) {
                val t = x / w
                val localAmp = amp * (0.65f + 0.35f * t)
                val y = mid + sin(x / w * 22f * PI.toFloat()).toFloat() * localAmp
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            path.lineTo(px, mid + sin(px / w * 22f * PI.toFloat()).toFloat() * amp * (0.65f + 0.35f * frac))
            drawPath(path, color = accent, style = Stroke(width = stroke))
        }
        // 进度点（竖向小胶囊）
        val thumbW = 3.5.dp.toPx()
        val thumbH = 16.dp.toPx()
        drawRoundRect(
            color = Color(0xFF9FB0F0),
            topLeft = Offset((px - thumbW / 2f).coerceIn(0f, w - thumbW), mid - thumbH / 2f),
            size = androidx.compose.ui.geometry.Size(thumbW, thumbH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbW / 2f)
        )
    }
}

/** 播放器标题用媒体名：本地路径取文件名；流 URL 去掉 query（如 Jellyfin stream?api_key=... 显示为 stream）。 */
private fun displayMediaName(path: String): String {
    val noQuery = path.substringBefore('?')
    val name = noQuery.substringAfterLast('/').substringAfterLast('\\')
    return name.ifBlank { noQuery }.ifBlank { path }
}

private fun formatClock(seconds: Double): String {
    if (!seconds.isFinite() || seconds < 0) return "00:00"
    val total = seconds.toLong()
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** 简易均衡器弹窗：高音/低音增益（通过 mpv lavfi equalizer 滤镜实时生效）。 */
@Composable
private fun EqualizerDialog(
    onBass: (Float) -> Unit,
    onTreble: (Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var bass by remember { mutableFloatStateOf(0f) }
    var treble by remember { mutableFloatStateOf(0f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("均衡器", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("低音 ${String.format(Locale.US, "%+.1f", bass)} dB", color = Color(0xFFD0D6E8), fontSize = 14.sp)
                androidx.compose.material3.Slider(
                    value = bass, onValueChange = { bass = it; onBass(it) },
                    valueRange = -12f..12f, steps = 24
                )
                Spacer(Modifier.height(12.dp))
                Text("高音 ${String.format(Locale.US, "%+.1f", treble)} dB", color = Color(0xFFD0D6E8), fontSize = 14.sp)
                androidx.compose.material3.Slider(
                    value = treble, onValueChange = { treble = it; onTreble(it) },
                    valueRange = -12f..12f, steps = 24
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { bass = 0f; treble = 0f; onReset(); onDismiss() }) {
                Text("重置", color = Color(0xFFBCCAFB))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}
