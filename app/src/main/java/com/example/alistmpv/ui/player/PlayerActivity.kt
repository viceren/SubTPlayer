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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import com.example.alistmpv.ui.neoplayer.L
import com.example.alistmpv.ui.neoplayer.NeoL10n
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
            if (!bridge.isAvailable) return NeoL10n.t(this, "FRC 库不可用（libmpvex_frc.so 未加载）", "FRC library unavailable (libmpvex_frc.so not loaded)")
        return runCatching {
            val h = bridge.nativeCreate()
            if (h == 0L) return NeoL10n.t(this, "FRC nativeCreate 失败", "FRC nativeCreate failed")
            frcHandle = h
            bridge.nativeUpdateConfig(
                h,
                true, false, 0,
                0f, 60f, 0f,
                false, 10, false, 0
            )
            val rc = bridge.nativeStartRenderThread(h)
            NeoL10n.t(this, "FRC 已启用 (handle=$h, rc=$rc)", "FRC enabled (handle=$h, rc=$rc)")
        }.getOrElse { NeoL10n.t(this, "FRC 启用异常: ${it.message}", "FRC enable error: ${it.message}") }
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
        val httpHeadersExtra = intent.getStringArrayListExtra(EXTRA_HTTP_HEADERS).orEmpty()

        setContent {
            com.example.alistmpv.ui.neoplayer.NeoAdaptiveDensityHost {
                MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFBCCAFB))) {
                val speed by playerPreferences.speed.collectAsState(initial = 1.0f)
                val hwdec by decoderPreferences.hwdec.collectAsState(initial = "mediacodec")
                val cacheEnabled by playerPreferences.cacheEnabled.collectAsState(initial = false)
                val cacheSizeKb by playerPreferences.cacheSizeKb.collectAsState(initial = 300)
                val hrSeek by playerPreferences.hrSeek.collectAsState(initial = true)
                val subtitleFontSize by subtitlePreferences.fontSize.collectAsState(initial = 45)
                val subtitleDelayMs by subtitlePreferences.delayMs.collectAsState(initial = 0L)
                val subtitleSpeed by subtitlePreferences.subSpeed.collectAsState(initial = 1.0f)
                val realtimeModeKey by subtitlePreferences.realtimeMode.collectAsState(initial = "off")
                val realtimeTarget by subtitlePreferences.realtimeTarget.collectAsState(initial = "中文")
                val realtimeAsrOn by subtitlePreferences.realtimeAsrEnabled.collectAsState(initial = false)
                val aiApiKey by advancedPreferences.aiApiKey.collectAsState(initial = "")
                val aiEndpoint by advancedPreferences.aiEndpoint.collectAsState(initial = "https://api.openai.com/v1")
                val danmakuAutoLoad by subtitlePreferences.autoLoad.collectAsState(initial = true)
                val audioDelayMs by audioPreferences.delayMs.collectAsState(initial = 0L)
                val volumeMax by audioPreferences.volumeMax.collectAsState(initial = 100)
                val audioPitch by audioPreferences.pitchCorrection.collectAsState(initial = true)
                val dynaudnorm by audioPreferences.dynaudnorm.collectAsState(initial = false)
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
                                toast = NeoL10n.t(context, "已跳过片尾 ${skipOutroSec}s", "Skipped outro ${skipOutroSec}s")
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
                                toast = NeoL10n.t(context, "已跳过片头 ${skipIntroSec}s", "Skipped intro ${skipIntroSec}s")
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
                var frameNavVisible by remember { mutableStateOf(false) }
                var aspectIdx by remember { mutableIntStateOf(0) }
                var lockedControls by remember { mutableStateOf(false) }
                var showMoreOptions by remember { mutableStateOf(false) }
                var allToolsForMore by remember { mutableStateOf<List<PlayerTool>>(emptyList()) }
                var showSubtitleDialog by remember { mutableStateOf(false) }
                var showAudioDialog by remember { mutableStateOf(false) }
                var showSubtitleStyle by remember { mutableStateOf(false) }
                var showSubtitleDelay by remember { mutableStateOf(false) }
                var showAudioDelay by remember { mutableStateOf(false) }
                var audioChannelMode by remember { mutableStateOf("自动（安全）") }
                var networkPickerFor by remember { mutableStateOf<String?>(null) }
                val pickExternalSub = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val f = copyExternalToCache(context, uri)
                            if (f != null) {
                                view?.addSubtitle(f.absolutePath)
                                tracks = view?.trackList().orEmpty().filter { it.type == "sub" }
                            toast = NeoL10n.t(context, "已添加外挂字幕", "External subtitle added")
                        } else toast = NeoL10n.t(context, "添加外挂字幕失败", "Failed to add external subtitle")
                        }
                    }
                }
                val pickExternalAudio = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val f = copyExternalToCache(context, uri)
                            if (f != null) {
                                view?.addAudio(f.absolutePath)
                                tracks = view?.trackList().orEmpty().filter { it.type == "audio" }
                            toast = NeoL10n.t(context, "已添加外挂音轨", "External audio track added")
                        } else toast = NeoL10n.t(context, "添加外挂音轨失败", "Failed to add external audio track")
                        }
                    }
                }
                var chapters by remember { mutableStateOf<List<MPVView.ChapterInfo>>(emptyList()) }
                var lastSubChangeWallMs by remember { mutableLongStateOf(0L) }
                var lastSubTextSeen by remember { mutableStateOf("") }
                var liveSubText by remember { mutableStateOf("") }
                var liveTranslation by remember { mutableStateOf("") }
                var realtimeAsrText by remember { mutableStateOf("") }
                var realtimeAsrTranslation by remember { mutableStateOf("") }
                var realtimeAsrWindow by remember { mutableStateOf("") }
                var asrSessionRef by remember { mutableStateOf<com.example.alistmpv.repository.ai.RealtimeAsrSession?>(null) }
                val liveTranslationCache = remember { com.example.alistmpv.repository.ai.SubtitleTranslationCache() }
                val exportAsrLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/x-subrip")
                ) { uri ->
                    if (uri != null) {
                        val srt = runCatching { asrSessionRef?.buildSrt().orEmpty() }.getOrDefault("")
                        if (srt.isBlank()) {
                            toast = NeoL10n.t(context, "暂无可导出的实时 ASR 字幕", "No realtime ASR subtitles to export")
                        } else {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(srt) }
                                toast = NeoL10n.t(context, "已导出实时 ASR 字幕", "Realtime ASR subtitles exported")
                            }.onFailure {
                                toast = NeoL10n.t(context, "导出实时 ASR 字幕失败", "Failed to export realtime ASR subtitles")
                            }
                        }
                    }
                }
                var clipRunning by remember { mutableStateOf(false) }
                var clipStartText by remember { mutableStateOf("") }
                var clipResText by remember { mutableStateOf("") }
                var clipEndText by remember { mutableStateOf("") }

                // 控件自动隐藏
                LaunchedEffect(controlsVisible) {
                    if (controlsVisible) {
                        delay(4500)
                        controlsVisible = false
                    }
                }
                // 字幕文本变化时间戳（供字幕延迟校准助手估算偏差）
                LaunchedEffect(Unit) {
                    while (true) {
                        val t = runCatching { MPVLib.getPropertyString("sub-text") }.getOrNull().orEmpty()
                        if (t != lastSubTextSeen) {
                            lastSubTextSeen = t
                            lastSubChangeWallMs = SystemClock.uptimeMillis()
                        }
                        delay(150)
                    }
                }
                LaunchedEffect(toast) {
                    if (toast.isNotBlank()) {
                        delay(2400)
                        toast = ""
                    }
                }

                // 播放器内实时字幕：mpv sub-text → 离线翻译（失败回退云端）→ 译文/双语叠加层
                val realtimeMode = com.example.alistmpv.repository.ai.RealtimeSubtitle.modeOf(realtimeModeKey)
                LaunchedEffect(realtimeModeKey, realtimeAsrOn) {
                    runCatching {
                        MPVLib.setPropertyString(
                            "sub-visibility",
                            if (realtimeMode == com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF && !realtimeAsrOn) "yes" else "no"
                        )
                    }
                }
                LaunchedEffect(liveSubText, realtimeModeKey, realtimeTarget) {
                    val clean = com.example.alistmpv.repository.ai.RealtimeSubtitle.normalize(liveSubText)
                    if (realtimeMode == com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF || clean.isEmpty()) {
                        liveTranslation = ""
                        return@LaunchedEffect
                    }
                    liveTranslationCache.get(clean)?.let { liveTranslation = it; return@LaunchedEffect }
                    liveTranslation = ""
                    val offline = com.example.alistmpv.repository.ai.TranslationEngine.translateOffline(context, clean, realtimeTarget)
                    var translated = (offline as? com.example.alistmpv.repository.ai.TranslationOutcome.Ok)?.text.orEmpty()
                    if (translated.isBlank() && aiApiKey.isNotBlank()) {
                        val ep = com.example.alistmpv.repository.ai.AiSubtitleGenerator.endpointFor(aiEndpoint, "/chat/completions")
                        val cloud = com.example.alistmpv.repository.ai.TranslationEngine.translateCloud(
                            com.example.alistmpv.repository.ai.TranslateProvider.OPENAI_COMPAT,
                            clean, realtimeTarget, aiApiKey.trim(), ep
                        )
                        translated = (cloud as? com.example.alistmpv.repository.ai.TranslationOutcome.Ok)?.text.orEmpty()
                    }
                    if (translated.isNotBlank()) {
                        liveTranslationCache.put(clean, translated)
                        liveTranslation = translated
                    }
                }

                // 播放器内实时 ASR：滑动窗口离线识别媒体音轨（对齐原版窗口识别方式）
                LaunchedEffect(realtimeAsrOn, curPath) {
                    realtimeAsrText = ""
                    realtimeAsrTranslation = ""
                    realtimeAsrWindow = ""
                    asrSessionRef = null
                    if (!realtimeAsrOn || curPath.isBlank()) return@LaunchedEffect
                    val modelId = com.example.alistmpv.repository.ai.RealtimeAsrSupport.firstDownloadedModelId(context)
                    if (modelId == null) {
                        toast = com.example.alistmpv.repository.ai.RealtimeAsrSupport.missingModelMessage()
                        scope.launch { subtitlePreferences.setRealtimeAsrEnabled(false) }
                        return@LaunchedEffect
                    }
                    val uri = if (curPath.startsWith("content://")) android.net.Uri.parse(curPath) else android.net.Uri.fromFile(File(curPath))
                    val session = com.example.alistmpv.repository.ai.RealtimeAsrSession(context, modelId, uri)
                    asrSessionRef = session
                    val ok = withContext(kotlinx.coroutines.Dispatchers.IO) { session.prepare() }
                    if (!ok) {
                        asrSessionRef = null
                        toast = NeoL10n.t(context, "实时 ASR 准备失败（仅支持本地音视频文件）", "Realtime ASR prepare failed (local media files only)")
                        scope.launch { subtitlePreferences.setRealtimeAsrEnabled(false) }
                        return@LaunchedEffect
                    }
                    try {
                        while (true) {
                            val snap = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                session.recognizeAt((timePos * 1000).toLong())
                            }
                            if (snap != null) {
                                realtimeAsrWindow = "${formatClock(snap.windowStartMs / 1000.0)} - ${formatClock(snap.windowEndMs / 1000.0)}"
                                if (snap.text.isNotBlank()) realtimeAsrText = snap.text
                            }
                            delay(300)
                        }
                    } finally {
                        asrSessionRef = null
                        session.close()
                    }
                }
                // 实时 ASR 译文（译文/双语模式下复用同一目标语言与翻译缓存）
                LaunchedEffect(realtimeAsrText, realtimeModeKey, realtimeTarget) {
                    val clean = com.example.alistmpv.repository.ai.RealtimeSubtitle.normalize(realtimeAsrText)
                    if (realtimeMode == com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF || clean.isEmpty()) {
                        realtimeAsrTranslation = ""
                        return@LaunchedEffect
                    }
                    liveTranslationCache.get(clean)?.let { realtimeAsrTranslation = it; return@LaunchedEffect }
                    realtimeAsrTranslation = ""
                    val offline = com.example.alistmpv.repository.ai.TranslationEngine.translateOffline(context, clean, realtimeTarget)
                    var translated = (offline as? com.example.alistmpv.repository.ai.TranslationOutcome.Ok)?.text.orEmpty()
                    if (translated.isBlank() && aiApiKey.isNotBlank()) {
                        val ep = com.example.alistmpv.repository.ai.AiSubtitleGenerator.endpointFor(aiEndpoint, "/chat/completions")
                        val cloud = com.example.alistmpv.repository.ai.TranslationEngine.translateCloud(
                            com.example.alistmpv.repository.ai.TranslateProvider.OPENAI_COMPAT,
                            clean, realtimeTarget, aiApiKey.trim(), ep
                        )
                        translated = (cloud as? com.example.alistmpv.repository.ai.TranslationOutcome.Ok)?.text.orEmpty()
                    }
                    if (translated.isNotBlank()) {
                        liveTranslationCache.put(clean, translated)
                        realtimeAsrTranslation = translated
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
                                toast = NeoL10n.t(context, "本地弹幕 ${session.items.size} 条", "Local danmaku: ${session.items.size}")
                        } else {
                                toast = NeoL10n.t(context, "弹幕文件解析失败（支持 xml/ass/srt）", "Failed to parse danmaku file (xml/ass/srt supported)")
                        }
                        }.onFailure { toast = NeoL10n.t(context, "弹幕导入失败: ${it.message}", "Danmaku import failed: ${it.message}") }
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
                                toast = NeoL10n.t(context, "弹幕 ${r.session.items.size} 条", "Danmaku: ${r.session.items.size}")
                            }
                            is DanmakuSessionResult.Error -> {
                                toast = NeoL10n.t(context, "弹幕加载失败: ${r.message}", "Danmaku load failed: ${r.message}")
                            }
                        }
                        }.onFailure { toast = NeoL10n.t(context, "弹幕不可用: ${it.message}", "Danmaku unavailable: ${it.message}") }
                }

                fun switchTo(newIndex: Int) {
                    if (playlist.isEmpty()) return
                    val idx = if (shuffle) playlist.indices.random()
                    else ((newIndex % playlist.size) + playlist.size) % playlist.size
                    curIndex = idx
                    curPath = playlist[idx]
                    resumeMs = null
                    view?.playFile(curPath)
                            toast = NeoL10n.t(context, "播放 ${idx + 1}/${playlist.size} · ${displayMediaName(curPath)}", "Playing ${idx + 1}/${playlist.size} · ${displayMediaName(curPath)}")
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

                                    override fun onSubtitleText(text: String) {
                                        mainHandler.post { liveSubText = text }
                                    }

                                    override fun onLog(text: String) {
                                        android.util.Log.d("MpvPlayer", text)
                                        com.example.alistmpv.util.AppLog.append("MpvPlayer", text)
                                    }
                                }
                                if (!MPVLib.isAvailable) {
                                    toast = NeoL10n.t(context, "原生库未加载：libplayer.so / libmpv.so 缺失或 ABI 不匹配", "Native libraries not loaded: libplayer.so / libmpv.so missing or ABI mismatch")
                                } else {
                                    // 字幕样式偏好工厂内同步读取（factory 只执行一次）
                                    val subBorderSizeNow = runBlocking { subtitlePreferences.borderSize.first() }
                                    val subShadowNow = runBlocking { subtitlePreferences.shadowOffset.first() }
                                    val subColorNow = runBlocking { subtitlePreferences.color.first() }
                                    val subBorderColorNow = runBlocking { subtitlePreferences.borderColor.first() }
                                    val subBackColorNow = runBlocking { subtitlePreferences.backColor.first() }
                                    val subScaleByWindowNow = runBlocking { subtitlePreferences.scaleByWindow.first() }
                                    val subFusionNow = runBlocking { subtitlePreferences.subtitleFusion.first() }
                                    val subScaleNow = runBlocking { subtitlePreferences.scale.first() }
                                    val subPosNow = runBlocking { subtitlePreferences.pos.first() }
                                    val subForceStyleNow = runBlocking { subtitlePreferences.forceStyle.first() }
                                    val subFontNow = runBlocking { subtitlePreferences.font.first() }
                                    val subFontsDirPref = runBlocking { subtitlePreferences.fontsDir.first() }
                                    val config = MpvConfig(
                                        vo = runBlocking { decoderPreferences.vo.first() },
                                        gpuApi = runBlocking { decoderPreferences.gpuApi.first() }.ifBlank { "opengl" },
                                        gpuContext = runBlocking { decoderPreferences.gpuContext.first() }.ifBlank { "android" },
                                        profile = runBlocking { decoderPreferences.profile.first() },
                                        hwdec = runBlocking { decoderPreferences.hwdec.first() },
                                        forceYuv420p = false,
                                        tlsVerify = runBlocking { advancedPreferences.tlsVerify.first() },
                                        userAgent = runBlocking { advancedPreferences.customUserAgent.first() },
                                        cacheEnabled = cacheEnabled,
                                        cacheSizeKb = cacheSizeKb,
                                        hrSeek = hrSeek,
                                        speed = speed,
                                        verboseLogging = runBlocking { advancedPreferences.verboseLogging.first() },
                                        subtitleFontSize = subtitleFontSize,
                                        subtitleDelayMs = subtitleDelayMs,
                                        subtitleSpeed = subtitleSpeed,
                                        subtitleFont = subFontNow,
                                        subtitleForceStyle = subForceStyleNow,
                                        subtitleBorderSize = subBorderSizeNow,
                                        subtitleShadowOffset = subShadowNow,
                                        subtitleColor = subColorNow,
                                        subtitleBorderColor = subBorderColorNow,
                                        subtitleBackColor = subBackColorNow,
                                        subtitleScaleByWindow = subScaleByWindowNow,
                                        subtitleFusion = subFusionNow,
                                        subtitleScale = subScaleNow,
                                        subtitlePos = subPosNow,
                                        audioDelayMs = audioDelayMs,
                                        audioPitchCorrection = audioPitch,
                                        volumeMax = volumeMax,
                                        dynaudnorm = dynaudnorm,
                                        subtitleFontsDir = subFontsDirPref.ifBlank { ctx.filesDir.absolutePath + "/fonts/" },
                                        screenshotDirectory = ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)?.absolutePath.orEmpty()
                                    )
                                    // 若配置了自定义配置存储位置，先用所选 SAF 文件夹内容刷新私有 mpv 配置目录
                                    val configStorageUriNow = runBlocking { advancedPreferences.mpvConfigStorageUri.first() }
                                    if (configStorageUriNow.isNotBlank()) {
                                        runCatching {
                                            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                                                com.example.alistmpv.ui.player.MpvConfigStorage.importFromTree(
                                                    ctx,
                                                    android.net.Uri.parse(configStorageUriNow),
                                                    java.io.File(ctx.filesDir, "mpv")
                                                )
                                            }
                                        }
                                    }
                                    val options = MpvOptions.build(config)
                                    if (httpHeadersExtra.isNotEmpty()) {
                                        options["http-header-fields"] = httpHeadersExtra.joinToString(",") {
                                            it.replace(",", "\\,")
                                        }
                                    }
                                    // factory 只执行一次，collectAsState 首帧还是 initial 值，这里同步读取持久化偏好
                                    val anime4kNow = runBlocking { advancedPreferences.enableAnime4k.first() }
                                    val hdrNow = !anime4kNow && runBlocking { advancedPreferences.enableHdrToys.first() }
                                    val frcNow = runBlocking { advancedPreferences.enableFrc.first() }
                                    val shadersAllowed = com.example.alistmpv.domain.hdr.HdrToysManager.supportsShaders(config.vo)
                                    if ((anime4kNow || hdrNow) && !shadersAllowed) {
                                        toast = NeoL10n.t(context, "着色器需要 vo=gpu（当前 ${config.vo}），已跳过", "Shaders require vo=gpu (current ${config.vo}); skipped")
                                    } else if (anime4kNow) {
                                        val a4kMode = runBlocking { uiPreferences.anime4kMode.first() }
                                        val a4kQuality = runBlocking { uiPreferences.anime4kQuality.first() }
                                        val mode = runCatching { com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.valueOf(a4kMode) }.getOrDefault(com.example.alistmpv.domain.anime4k.Anime4KManager.Mode.B_PLUS)
                                        val quality = runCatching { com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.valueOf(a4kQuality) }.getOrDefault(com.example.alistmpv.domain.anime4k.Anime4KManager.Quality.BALANCED)
                                        val chain = com.example.alistmpv.domain.anime4k.Anime4KManager(ctx)
                                            .let { mgr -> if (mgr.initialize()) mgr.getShaderChain(mode, quality) else "" }
                                        if (chain.isNotBlank()) options["glsl-shaders"] = chain
                                    } else if (hdrNow) {
                                        val tone = com.example.alistmpv.domain.hdr.HdrToysManager.resolveTone(runBlocking { uiPreferences.hdrtTone.first() })
                                        val gamut = com.example.alistmpv.domain.hdr.HdrToysManager.resolveGamut(runBlocking { uiPreferences.hdrtGamut.first() })
                                        val chain = com.example.alistmpv.domain.hdr.HdrToysManager(ctx)
                                            .shaderChain(com.example.alistmpv.domain.hdr.HdrToysManager.Profile(tone, gamut))
                                        if (chain.isNotBlank()) options["glsl-shaders"] = chain
                                        else toast = NeoL10n.t(context, "HDR Toys shader 不可用", "HDR Toys shader unavailable")
                                    }
                                    val ok = mpvView.initialize(
                                        path = curPath.ifBlank { null },
                                        voArg = config.vo,
                                        configDir = ctx.filesDir.absolutePath + "/mpv",
                                        cacheDir = ctx.cacheDir.absolutePath + "/mpv",
                                        loadScripts = runBlocking { advancedPreferences.enableLuaScripts.first() },
                                        options = options,
                                        postOptions = mapOf(
                                            "vo" to config.vo,
                                            "gpu-api" to config.gpuApi,
                                            "gpu-context" to config.gpuContext
                                        )
                                    )
                                    if (!ok) toast = mpvView.lastError ?: NeoL10n.t(context, "mpv 初始化失败", "mpv initialization failed")
                                    else {
                                        if (options.containsKey("glsl-shaders")) {
                                            mainHandler.postDelayed({
                                                android.util.Log.i("MpvPlayer", "glsl-shaders opt=${options["glsl-shaders"]} prop=${MPVLib.getPropertyString("glsl-shaders")}")
                                            }, 2000)
                                        }
                                        volumeNow = mpvView.getVolume()
                                        if (frcNow) {
                                            val r = startFrc()
                                            frcActive = r.startsWith("FRC 已启用") || r.startsWith("FRC enabled")
                                            toast = r
                                        }
                                        stateSaver.start(curPath)
                                        resumeMs?.let { ms ->
                                            if (ms > 0) {
                                                mpvView.seekTo(ms / 1000.0)
                                                toast = NeoL10n.t(context, "已恢复进度 ${ms / 1000}s", "Resumed at ${ms / 1000}s")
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

                    // 实时字幕叠加层（译文 / 双语 / 实时 ASR；关闭时由 mpv 原生字幕显示）
                    val liveOverlayText = when {
                        realtimeMode != com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF && liveSubText.isNotBlank() ->
                            com.example.alistmpv.repository.ai.RealtimeSubtitle.format(realtimeMode, liveSubText, liveTranslation)
                        realtimeAsrOn && realtimeAsrText.isNotBlank() ->
                            if (realtimeMode == com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF) realtimeAsrText
                            else com.example.alistmpv.repository.ai.RealtimeSubtitle.format(realtimeMode, realtimeAsrText, realtimeAsrTranslation)
                        else -> ""
                    }
                    if (!pipMode && liveOverlayText.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(bottom = 96.dp, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = liveOverlayText,
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x99000000))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                                if (realtimeAsrOn && realtimeAsrWindow.isNotBlank()) {
                                    Text(
                                        text = L("实时 ASR · $realtimeAsrWindow", "Live ASR · $realtimeAsrWindow"),
                                        color = Color(0xFFD0D6E8),
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 手势层：单击显隐控件；双击左/右快退快进、双击中间播放/暂停；左右滑动寻道；左右侧上下滑动亮度/音量；长按倍速；双指缩放
                    if (!pipMode && !lockedControls) {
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

                    if (!pipMode && controlsVisible && !lockedControls) {
                        val toolMap: Map<String, PlayerTool> = mapOf(
                            PlayerToolId.EPISODES.id to PlayerTool(
                                id = PlayerToolId.EPISODES.id,
                                icon = Icons.Filled.PlaylistPlay,
                                label = PlayerToolId.EPISODES.label
                            ) {
                                if (playlist.size <= 1) toast = NeoL10n.t(context, "当前仅一个视频", "Only one video in the playlist")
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
                                toast = NeoL10n.t(context, "屏幕旋转", "Screen rotated")
                            },
                            PlayerToolId.DECODER.id to PlayerTool(
                                id = PlayerToolId.DECODER.id,
                                text = if (hwdec == "no") "SW" else "HW+",
                                label = L("解码器: ${if (hwdec == "no") "SW" else "HW+"}", "Decoder: ${if (hwdec == "no") "SW" else "HW+"}")
                            ) {
                                val next = if (hwdec == "no") "mediacodec" else "no"
                                scope.launch { decoderPreferences.setHwdec(next) }
                                view?.command("set", "hwdec", next)
                                toast = NeoL10n.t(context, "解码器: ${if (next == "no") "SW" else "HW+"}", "Decoder: ${if (next == "no") "SW" else "HW+"}")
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
                                val tone = com.example.alistmpv.domain.hdr.HdrToysManager.resolveTone(runBlocking { uiPreferences.hdrtTone.first() })
                                val gamut = com.example.alistmpv.domain.hdr.HdrToysManager.resolveGamut(runBlocking { uiPreferences.hdrtGamut.first() })
                                val voNow = runBlocking { decoderPreferences.vo.first() }
                                if (!next) {
                                    mgr.clear()
                                    toast = NeoL10n.t(context, "HDR Toys 色调映射已关闭", "HDR Toys tone mapping off")
                                } else if (!com.example.alistmpv.domain.hdr.HdrToysManager.supportsShaders(voNow)) {
                                    toast = NeoL10n.t(context, "HDR Toys 着色器需要 vo=gpu（当前 $voNow）", "HDR Toys shaders require vo=gpu (current $voNow)")
                                } else {
                                    mgr.apply(com.example.alistmpv.domain.hdr.HdrToysManager.Profile(tone, gamut))
                                    toast = NeoL10n.t(context, "HDR Toys 色调映射已开启", "HDR Toys tone mapping on")
                                }
                            },
                            PlayerToolId.AUDIO.id to PlayerTool(
                                id = PlayerToolId.AUDIO.id,
                                icon = Icons.Filled.Audiotrack,
                                label = PlayerToolId.AUDIO.label
                            ) {
                                tracks = view?.trackList().orEmpty().filter { it.type == "audio" }
                                showAudioDialog = true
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
                                showSubtitleDialog = true
                            },
                            PlayerToolId.BOOKMARK.id to PlayerTool(
                                id = PlayerToolId.BOOKMARK.id,
                                icon = Icons.Filled.BookmarkBorder,
                                label = PlayerToolId.BOOKMARK.label
                            ) {
                                scope.launch {
                                    bookmarks = uiPreferences.getBookmarks(curPath)
                                    chapters = withContext(kotlinx.coroutines.Dispatchers.IO) { view?.chapterList().orEmpty() }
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
                                toast = if (backgroundPlay) NeoL10n.t(context, "后台播放已开启：按 Home 键进入画中画继续播放", "Background playback on: press Home to continue in picture-in-picture")
                                else NeoL10n.t(context, "后台播放已关闭", "Background playback off")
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
                                    1 -> NeoL10n.t(context, "重复模式：单文件循环", "Repeat: loop single file")
                                    2 -> NeoL10n.t(context, "重复模式：列表循环", "Repeat: loop playlist")
                                    else -> NeoL10n.t(context, "重复模式：关闭", "Repeat: off")
                                }
                            },
                            PlayerToolId.SHUFFLE.id to PlayerTool(
                                id = PlayerToolId.SHUFFLE.id,
                                icon = Icons.Filled.Shuffle,
                                label = PlayerToolId.SHUFFLE.label,
                                active = shuffle
                            ) {
                                shuffle = !shuffle
                                toast = if (shuffle) NeoL10n.t(context, "随机播放：开", "Shuffle: on") else NeoL10n.t(context, "随机播放：关", "Shuffle: off")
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
                                    0 -> NeoL10n.t(context, "视频缩放：适应", "Video zoom: fit")
                                    1 -> NeoL10n.t(context, "视频缩放：填充", "Video zoom: fill")
                                    else -> NeoL10n.t(context, "视频缩放：裁剪", "Video zoom: crop")
                                }
                            },
                            PlayerToolId.CLIP.id to PlayerTool(
                                id = PlayerToolId.CLIP.id,
                                icon = Icons.Filled.ContentCut,
                                label = PlayerToolId.CLIP.label
                            ) {
                                clipStartText = formatTenths(timePos)
                                clipEndText = formatTenths(duration)
                                clipResText = runCatching {
                                    val w = MPVLib.getPropertyInt("video-params/w")
                                    val h = MPVLib.getPropertyInt("video-params/h")
                                    if (w != null && h != null && w > 0 && h > 0) "${w}×${h}" else ""
                                }.getOrNull().orEmpty()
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
                                    toast = NeoL10n.t(context, "运动补帧已关闭", "Frame interpolation off")
                                } else {
                                    val r = startFrc()
                                    frcActive = r.startsWith("FRC 已启用") || r.startsWith("FRC enabled")
                                    scope.launch { advancedPreferences.setEnableFrc(frcActive) }
                                    toast = r
                                }
                            },
                            PlayerToolId.FRAME_NAV.id to PlayerTool(
                                id = PlayerToolId.FRAME_NAV.id,
                                icon = Icons.Filled.FastForward,
                                label = PlayerToolId.FRAME_NAV.label,
                                active = frameNavVisible
                            ) {
                                frameNavVisible = !frameNavVisible
                                toast = if (frameNavVisible) NeoL10n.t(context, "帧导航已展开", "Frame navigation expanded") else NeoL10n.t(context, "帧导航已收起", "Frame navigation collapsed")
                            },
                            PlayerToolId.ASPECT.id to PlayerTool(
                                id = PlayerToolId.ASPECT.id,
                                icon = Icons.Filled.AspectRatio,
                                label = PlayerToolId.ASPECT.label
                            ) {
                                val aspects = listOf("自动", "16:9", "4:3", "1:1", "3:4", "9:16", "21:9")
                                aspectIdx = (aspectIdx + 1) % aspects.size
                                val label = aspects[aspectIdx]
                                val value = if (label == "自动") "-1" else label
                                runCatching { MPVLib.setPropertyString("video-aspect", value) }
                                toast = NeoL10n.t(context, "宽高比：$label", "Aspect ratio: ${if (label == "自动") "Auto" else label}")
                            },
                            PlayerToolId.PIP.id to PlayerTool(
                                id = PlayerToolId.PIP.id,
                                icon = Icons.Filled.PictureInPictureAlt,
                                label = PlayerToolId.PIP.label
                            ) {
                                enterPip()
                            },
                            PlayerToolId.LOCK.id to PlayerTool(
                                id = PlayerToolId.LOCK.id,
                                icon = Icons.Filled.Lock,
                                label = PlayerToolId.LOCK.label,
                                active = lockedControls
                            ) {
                                lockedControls = true
                                controlsVisible = false
                                toast = NeoL10n.t(context, "控制已锁定", "Controls locked")
                            },
                            PlayerToolId.MORE.id to PlayerTool(
                                id = PlayerToolId.MORE.id,
                                icon = Icons.Filled.MoreHoriz,
                                label = PlayerToolId.MORE.label
                            ) {
                                showMoreOptions = true
                            }
                        )
                        val order = if (toolOrderPref.isEmpty()) PlayerToolId.defaultOrder else toolOrderPref
                        val orderedIds = order + toolMap.keys.filter { it !in order }
                        val tools = orderedIds.mapNotNull { id ->
                            if (id in toolDisabled) null else toolMap[id]
                        }
                        // 帧导航展开时在运动补帧后插入 上一帧/截取屏幕/下一帧（对齐原版）
                        val toolsWithFrame = if (frameNavVisible) {
                            val frameTools = listOf(
                                PlayerTool(id = "frame_prev", icon = Icons.Filled.SkipPrevious, label = L("上一帧", "Previous frame")) {
                                    view?.command("frame-back-step")
                                },
                                PlayerTool(id = "frame_shot", icon = Icons.Filled.PhotoCamera, label = L("截取屏幕", "Screenshot")) {
                                    view?.command("screenshot")
                                    toast = NeoL10n.t(context, "已截取屏幕到相册目录", "Screenshot saved to gallery folder")
                                },
                                PlayerTool(id = "frame_next", icon = Icons.Filled.SkipNext, label = L("下一帧", "Next frame")) {
                                    view?.command("frame-step")
                                }
                            )
                            val frcIdx = tools.indexOfFirst { it.id == PlayerToolId.FRC.id }
                            val insertAt = if (frcIdx >= 0) frcIdx + 1 else tools.size
                            tools.toMutableList().apply { addAll(insertAt, frameTools) }
                        } else tools
                        SideEffect {
                            allToolsForMore = PlayerToolId.defaultOrder.mapNotNull { toolMap[it] }
                        }
                        // 从 mpv 读取媒体信息，生成原版标题下方的画质标签行
                        val codecBadges = listOf(
                            runCatching {
                                PlayerQualityTags.resolution(
                                    MPVLib.getPropertyInt("video-params/w"),
                                    MPVLib.getPropertyInt("video-params/h")
                                )
                            }.getOrNull(),
                            // 原版 HDR 标签：兼容 mpv 新旧字段名（transfer / gamma）判断 HDR10 / HDR
                            runCatching {
                                PlayerQualityTags.hdr(
                                    transfer = MPVLib.getPropertyString("video-params/transfer"),
                                    gamma = MPVLib.getPropertyString("video-params/gamma"),
                                    primaries = MPVLib.getPropertyString("video-params/primaries"),
                                    trc = MPVLib.getPropertyString("video-params/trc")
                                )
                            }.getOrNull(),
                            runCatching {
                                PlayerQualityTags.videoCodec(MPVLib.getPropertyString("video-codec"))
                            }.getOrNull(),
                            runCatching {
                                PlayerQualityTags.audioCodec(MPVLib.getPropertyString("audio-codec-name"))
                            }.getOrNull(),
                            runCatching {
                                PlayerQualityTags.bitDepth(MPVLib.getPropertyString("video-params/pixelformat"))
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
                            title = if (curPath.isBlank()) L("未指定媒体", "No media specified") else displayMediaName(curPath),
                            timePos = timePos,
                            duration = duration,
                            paused = paused || eof,
                            tools = toolsWithFrame,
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
                    if (!pipMode && !controlsVisible && !lockedControls && statusInfoBarModePref != "无") {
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

                    // 锁定控制时仅显示解锁按钮（对齐原版锁定控制）
                    if (!pipMode && lockedControls) {
                        IconButton(
                            onClick = {
                                lockedControls = false
                                controlsVisible = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 96.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color(0xCC1B1B1F))
                                .size(56.dp)
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = L("解锁控制", "Unlock controls"), tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                    }

                    gestureHint?.let { hint ->
                        val (icon, text) = when (hint) {
                            is GestureHint.Seek -> (if (hint.deltaSeconds >= 0) Icons.Filled.FastForward else Icons.Filled.FastRewind) to
                                "${if (hint.deltaSeconds >= 0) "+" else "-"}${"%.1f".format(Locale.US, abs(hint.deltaSeconds))}s  ${formatClock(hint.targetSeconds)}"
                            is GestureHint.Brightness -> Icons.Filled.BrightnessHigh to L("亮度 ${hint.percent}%", "Brightness ${hint.percent}%")
                            is GestureHint.Volume -> Icons.Filled.VolumeUp to L("音量 ${hint.percent}%", "Volume ${hint.percent}%")
                            is GestureHint.Speed -> Icons.Filled.Speed to L("倍速 ${"%.1f".format(Locale.US, hint.speed)}x", "Speed ${"%.1f".format(Locale.US, hint.speed)}x")
                            is GestureHint.Zoom -> Icons.Filled.ZoomIn to L("缩放 ${hint.percent}%", "Zoom ${hint.percent}%")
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
                                toast = NeoL10n.t(context, "再按一次返回键退出播放", "Press Back again to exit playback")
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
                                toast = NeoL10n.t(context, "播放速度 ${"%.2f".format(Locale.US, s)}x", "Playback speed ${"%.2f".format(Locale.US, s)}x")
                            },
                            onAdjust = { s ->
                                speedNow = s
                                view?.setSpeed(s)
                                scope.launch { playerPreferences.setSpeed(s) }
                            },
                            pitchOn = audioPitch,
                            onPitchChange = { on ->
                                scope.launch { audioPreferences.setPitchCorrection(on) }
                                runCatching { MPVLib.setPropertyBoolean("audio-pitch-correction", on) }
                            },
                            onSetDefault = {
                                scope.launch { playerPreferences.setSpeed(speedNow) }
                                toast = NeoL10n.t(context, "已设为默认速度 ${"%.2f".format(Locale.US, speedNow)}x", "Set as default speed ${"%.2f".format(Locale.US, speedNow)}x")
                            },
                            onReset = {
                                speedNow = 1.0f
                                view?.setSpeed(1.0f)
                                runCatching { MPVLib.setPropertyBoolean("audio-pitch-correction", true) }
                                scope.launch {
                                    playerPreferences.setSpeed(1.0f)
                                    audioPreferences.setPitchCorrection(true)
                                }
                                toast = NeoL10n.t(context, "速度已重置", "Speed reset")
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

                    if (!pipMode && showSubtitleDialog) {
                        PlayerSubtitleDialog(
                            tracks = tracks,
                            realtimeMode = realtimeModeKey,
                            realtimeTarget = realtimeTarget,
                            realtimeAsr = realtimeAsrOn,
                            onExportRealtimeAsr = { exportAsrLauncher.launch("subplayer-realtime-asr.srt") },
                            onSelect = { t ->
                                view?.setSubtitleTrack(t.id)
                                tracks = view?.trackList().orEmpty().filter { it.type == "sub" }
                                showSubtitleDialog = false
                            },
                            onDisable = {
                                runCatching { MPVLib.setPropertyString("sid", "no") }
                                view?.setSubtitleTrack(-1)
                                tracks = view?.trackList().orEmpty().filter { it.type == "sub" }
                                showSubtitleDialog = false
                                toast = NeoL10n.t(context, "字幕已关闭", "Subtitles off")
                            },
                            onAddExternal = {
                                runCatching {
                                    pickExternalSub.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                                }
                            },
                            onNetwork = { networkPickerFor = "sub" },
                            onOnline = {
                                showSubtitleDialog = false
                                runCatching {
                                    val intent = Intent(context, com.example.alistmpv.ui.subtitle.SubtitleSearchActivity::class.java)
                                        .putExtra("media", curPath)
                                    context.startActivity(intent)
                                }
                            },
                            onTranslate = {
                                showSubtitleDialog = false
                                val subFile = File(curPath)
                                val ext = subFile.extension.lowercase()
                                if (ext in listOf("srt", "vtt", "ass", "ssa") && subFile.isFile) {
                                    com.example.alistmpv.ui.ai.AiSubtitleActivity.startForSubtitle(context, subFile.absolutePath)
                                } else {
                                    com.example.alistmpv.ui.ai.AiSubtitleActivity.start(context)
                                }
                            },
                            onOpenStyle = { showSubtitleStyle = true },
                            onOpenDelay = { showSubtitleDelay = true },
                            onCycleRealtime = {
                                val next = com.example.alistmpv.repository.ai.RealtimeSubtitle.nextMode(realtimeModeKey)
                                scope.launch { subtitlePreferences.setRealtimeMode(next.key) }
                                toast = when (next) {
                                    com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.OFF -> NeoL10n.t(context, "实时字幕已关闭", "Live subtitles off")
                                    com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.TRANSLATION -> NeoL10n.t(context, "实时字幕：仅译文", "Live subtitles: translation only")
                                    com.example.alistmpv.repository.ai.RealtimeSubtitle.Mode.BILINGUAL -> NeoL10n.t(context, "实时字幕：原文 + 译文", "Live subtitles: original + translation")
                                }
                            },
                            onCycleTarget = {
                                val next = com.example.alistmpv.repository.ai.RealtimeSubtitle.nextTarget(realtimeTarget)
                                scope.launch { subtitlePreferences.setRealtimeTarget(next) }
                                liveTranslationCache.clear()
                                toast = NeoL10n.t(context, "实时字幕目标语言：$next", "Live subtitle target language: $next")
                            },
                            onToggleRealtimeAsr = {
                                val next = !realtimeAsrOn
                                scope.launch { subtitlePreferences.setRealtimeAsrEnabled(next) }
                                toast = if (next) {
                                    NeoL10n.t(context, "实时 ASR：开（需已下载离线模型）", "Live ASR: on (offline model required)")
                                } else {
                                    NeoL10n.t(context, "实时 ASR：关", "Live ASR: off")
                                }
                            },
                            onDismiss = { showSubtitleDialog = false }
                        )
                    }

                    if (!pipMode && showAudioDialog) {
                        PlayerAudioDialog(
                            tracks = tracks,
                            channelMode = audioChannelMode,
                            onSelect = { t ->
                                view?.setAudioTrack(t.id)
                                tracks = view?.trackList().orEmpty().filter { it.type == "audio" }
                                showAudioDialog = false
                            },
                            onAddExternal = {
                                runCatching {
                                    pickExternalAudio.launch(arrayOf("audio/*", "application/octet-stream", "*/*"))
                                }
                            },
                            onNetwork = { networkPickerFor = "audio" },
                            onOpenEqualizer = {
                                showAudioDialog = false
                                showEqualizer = true
                            },
                            onOpenDelay = { showAudioDelay = true },
                            onChannelMode = { mode ->
                                audioChannelMode = mode
                                val value = mapOf(
                                    "自动" to "auto",
                                    "自动（安全）" to "auto-safe",
                                    "单声道" to "mono",
                                    "立体声" to "stereo",
                                    "反向立体声" to "reverse-stereo"
                                )[mode] ?: "auto"
                                runCatching { MPVLib.setPropertyString("audio-channels", value) }
                                toast = NeoL10n.t(context, "声道模式：$mode", "Channel mode: $mode")
                            },
                            onDismiss = { showAudioDialog = false }
                        )
                    }

                    if (!pipMode && showSubtitleStyle) {
                        PlayerSubtitleStyleDialog(onDismiss = { showSubtitleStyle = false })
                    }

                    if (!pipMode && showSubtitleDelay) {
                        PlayerSubtitleDelayDialog(
                            lastSubChangeWallMs = lastSubChangeWallMs,
                            onDismiss = { showSubtitleDelay = false },
                            onToast = { toast = it }
                        )
                    }

                    if (!pipMode && showAudioDelay) {
                        PlayerAudioDelayDialog(
                            onDismiss = { showAudioDelay = false },
                            onToast = { toast = it }
                        )
                    }

                    if (!pipMode && networkPickerFor != null) {
                        val isSub = networkPickerFor == "sub"
                        NetworkFilePickerDialog(
                            title = if (isSub) L("选择网络字幕", "Choose network subtitle") else L("选择网络音频", "Choose network audio"),
                            extensions = if (isSub) setOf("srt", "ass", "ssa", "vtt", "ttml") else setOf("mp3", "aac", "flac", "wav", "ogg", "m4a", "opus"),
                            onPick = { url ->
                                networkPickerFor = null
                                if (isSub) {
                                    view?.addSubtitle(url)
                                    tracks = view?.trackList().orEmpty().filter { it.type == "sub" }
                                    toast = NeoL10n.t(context, "已添加网络字幕", "Network subtitle added")
                                } else {
                                    view?.addAudio(url)
                                    tracks = view?.trackList().orEmpty().filter { it.type == "audio" }
                                    toast = NeoL10n.t(context, "已添加网络音频", "Network audio added")
                                }
                            },
                            onDismiss = { networkPickerFor = null }
                        )
                    }

                    if (!pipMode && showMoreOptions) {
                        MoreOptionsDialog(
                            tools = PlayerToolId.defaultOrder.mapNotNull { id -> allToolsForMore.firstOrNull { it.id == id } }.filter { it.id != PlayerToolId.MORE.id },
                            onPick = { tool ->
                                showMoreOptions = false
                                tool.onClick()
                            },
                            onDismiss = { showMoreOptions = false }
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
                            chapters = chapters,
                            positionMs = (timePos * 1000).toLong(),
                            onAdd = { note ->
                                scope.launch {
                                    uiPreferences.addBookmark(curPath, (timePos * 1000).toLong(), note)
                                    bookmarks = uiPreferences.getBookmarks(curPath)
                                    toast = NeoL10n.t(context, "已添加书签 ${formatClock(timePos)}", "Bookmark added ${formatClock(timePos)}")
                                }
                            },
                            onSeek = { b ->
                                view?.seekTo(b.positionMs / 1000.0)
                                showBookmarks = false
                                toast = NeoL10n.t(context, "跳转到 ${formatClock(b.positionMs / 1000.0)}", "Jumped to ${formatClock(b.positionMs / 1000.0)}")
                            },
                            onSeekChapter = { sec ->
                                view?.seekTo(sec)
                                showBookmarks = false
                                toast = NeoL10n.t(context, "跳转到章节 ${formatClock(sec)}", "Jumped to chapter ${formatClock(sec)}")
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
                            initialStartText = clipStartText,
                            initialEndText = clipEndText,
                            running = clipRunning,
                            curPosSec = timePos,
                            durationSec = duration,
                            fileSizeBytes = runCatching { File(curPath).length() }.getOrDefault(0L),
                            resText = clipResText,
                            onExport = { startMs, endMs, opts ->
                                if (!clipRunning) scope.launch {
                                    clipRunning = true
                                    val r = VideoClipper.clip(
                                        context, curPath, startMs, endMs,
                                        audioOnly = opts.audioOnly,
                                        muteAudio = opts.muteAudio,
                                        frameAccurate = opts.frameAccurate,
                                        outputName = opts.outputName
                                    )
                                    clipRunning = false
                                    if (r.ok) showClip = false
                                    toast = r.message
                                }
                            },
                            onLoopPreview = { s, e, on ->
                                if (on) {
                                    runCatching { MPVLib.setPropertyDouble("ab-loop-a", s / 1000.0) }
                                    runCatching { MPVLib.setPropertyDouble("ab-loop-b", e / 1000.0) }
                                    toast = NeoL10n.t(context, "A-B 循环试看已开启", "A-B loop preview on")
                                } else {
                                    view?.command("set", "ab-loop-a", "no")
                                    view?.command("set", "ab-loop-b", "no")
                                    toast = NeoL10n.t(context, "A-B 循环已关闭", "A-B loop off")
                                }
                            },
                            onToast = { toast = it },
                            onDismiss = { if (!clipRunning) showClip = false }
                        )
                    }

                    if (!pipMode && showEqualizer) {
                        val eqName by uiPreferences.eqCustomName.collectAsState(initial = "")
                        val eqGains by uiPreferences.eqCustomGains.collectAsState(initial = emptyList())
                        EqualizerDialog(
                            customPreset = if (eqName.isNotBlank() && eqGains.size == 10) eqName to eqGains else null,
                            onApply = { gains ->
                                val freqs = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
                                val chain = if (gains.all { kotlin.math.abs(it) < 0.05f }) "" else {
                                    "lavfi=[" + gains.mapIndexed { i, g -> "equalizer=f=${freqs[i]}:width_type=o:width=1:g=${"%.1f".format(Locale.US, g)}" }.joinToString(",") + "]"
                                }
                                runCatching { MPVLib.setPropertyString("af", chain) }
                            },
                            onSavePreset = { name, gains ->
                                scope.launch { uiPreferences.setEqCustom(name, gains) }
                                toast = NeoL10n.t(context, "已保存均衡器预设：$name", "Equalizer preset saved: $name")
                            },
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
    }

    companion object {
        const val EXTRA_PATH = "path"
        const val EXTRA_DANMAKU_URI = "danmaku_uri"
        const val EXTRA_PLAYLIST = "playlist"
        const val EXTRA_INDEX = "playlist_index"
        const val EXTRA_HTTP_HEADERS = "http_headers"
        @Volatile
        private var lastSavedBrightness: Float = -1f

        fun start(context: Context, path: String) {
            context.startActivity(
                Intent(context, PlayerActivity::class.java).putExtra(EXTRA_PATH, path)
            )
        }

        /** 带播放列表（文件夹内多个视频 + 起始序号）打开播放器。 */
        fun startPlaylist(
            context: Context,
            paths: ArrayList<String>,
            index: Int,
            headers: ArrayList<String> = arrayListOf()
        ) {
            val intent = Intent(context, PlayerActivity::class.java)
                .putStringArrayListExtra(EXTRA_PLAYLIST, paths)
                .putExtra(EXTRA_INDEX, index)
                .putExtra(EXTRA_PATH, paths.getOrNull(index).orEmpty())
            if (headers.isNotEmpty()) intent.putStringArrayListExtra(EXTRA_HTTP_HEADERS, headers)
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
        title = { Text(L("选择分集", "Choose episode"), color = Color.White) },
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
            TextButton(onClick = onDismiss) { Text(L("关闭", "Close"), color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}

@Composable
private fun BookmarkDialog(
    bookmarks: List<UiPreferences.Bookmark>,
    chapters: List<MPVView.ChapterInfo> = emptyList(),
    positionMs: Long,
    onAdd: (String) -> Unit,
    onSeek: (UiPreferences.Bookmark) -> Unit,
    onSeekChapter: (Double) -> Unit = {},
    onDelete: (UiPreferences.Bookmark) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    val sdf = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L("章节 / 书签", "Chapters / Bookmarks"), color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("${chapters.size + bookmarks.size}", color = Color(0xFF9A9CA6), fontSize = 14.sp)
            }
        },
        text = {
            Column {
                if (chapters.isNotEmpty()) {
                    Text(L("章节", "Chapters"), color = Color(0xFF9A9CA6), fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                        itemsIndexed(chapters, key = { i, c -> "ch$i" }) { i, c ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .clickable { onSeekChapter(c.timeSec) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    c.title.ifBlank { L("章节 ${i + 1}", "Chapter ${i + 1}") },
                                    color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(formatClock(c.timeSec), color = Color(0xFF9A9CA6), fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(L("书签", "Bookmarks"), color = Color(0xFF9A9CA6), fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(L("备注（可选）", "Note (optional)"), color = Color(0xFF9A9CA6), fontSize = 14.sp) },
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onAdd(note.trim())
                        note = ""
                    }) { Text(L("添加 ${formatClock(positionMs / 1000.0)}", "Add ${formatClock(positionMs / 1000.0)}")) }
                }
                Spacer(Modifier.height(12.dp))
                if (bookmarks.isEmpty()) {
                    Text(L("暂无书签。点击上方按钮在当前进度添加。", "No bookmarks. Tap the button above to add one at the current position."), color = Color(0xFF9A9CA6), fontSize = 14.sp)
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
                                    Icon(Icons.Filled.Delete, contentDescription = L("删除书签", "Delete bookmark"), tint = Color(0xFF9A9CA6))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(L("关闭", "Close"), color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}

private data class ClipUiOptions(
    val audioOnly: Boolean = false,
    val muteAudio: Boolean = false,
    val frameAccurate: Boolean = false,
    val outputName: String? = null
)

private fun formatTenths(sec: Double): String {
    val total = (sec.coerceAtLeast(0.0) * 10).toLong()
    val m = total / 600
    val s = (total % 600) / 10
    val t = total % 10
    return "%02d:%02d.%d".format(m, s, t)
}

@Composable
private fun ClipDialog(
    initialStartText: String,
    initialEndText: String,
    running: Boolean,
    curPosSec: Double,
    durationSec: Double,
    fileSizeBytes: Long,
    resText: String,
    onExport: (Long, Long, ClipUiOptions) -> Unit,
    onLoopPreview: (Long, Long, Boolean) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var startText by remember(initialStartText) { mutableStateOf(initialStartText) }
    var endText by remember(initialEndText) { mutableStateOf(initialEndText) }
    var fileName by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(0) } // 0 无损MP4 / 2 纯音频（1 画面裁切需重编码，暂不支持）
    var frameAccurate by remember { mutableStateOf(false) }
    var burnSub by remember { mutableStateOf(false) }
    var muteExport by remember { mutableStateOf(false) }
    var loopOn by remember { mutableStateOf(false) }

    fun msOf(t: String): Long? = VideoClipper.parseClockToMs(t)
    fun setStartMs(ms: Long) { startText = formatTenths(ms / 1000.0) }
    fun setEndMs(ms: Long) { endText = formatTenths(ms / 1000.0) }
    val startMs = msOf(startText)
    val endMs = msOf(endText)
    val segMs = if (startMs != null && endMs != null && endMs > startMs) endMs - startMs else null
    val estBytes = if (segMs != null && durationSec > 0 && fileSizeBytes > 0) {
        (fileSizeBytes * segMs / (durationSec * 1000).toLong()).coerceAtLeast(0L)
    } else 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(L("视频剪辑", "Video clip"), color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, enabled = !running) {
                    Icon(Icons.Filled.Close, contentDescription = L("关闭", "Close"), tint = Color.White)
                }
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 560.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(L("自定义文件名", "Custom file name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (fileName.isNotEmpty()) {
                            TextButton(onClick = { fileName = "" }) { Text(L("清除", "Clear")) }
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(L("无损 MP4", "Lossless MP4") to 0, L("画面裁切", "Crop video") to 1, L("纯音频", "Audio only") to 2).forEach { (label, m) ->
                        val selected = mode == m
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(11.dp))
                                .background(if (selected) Color(0xFF2A3A66) else if (m == 1) Color(0xFF23232B) else Color(0xFF2A2A33))
                                .clickable {
                                    if (m == 1) onToast(NeoL10n.t(context, "画面裁切需要重新编码，暂未支持", "Video cropping requires re-encoding and is not supported yet"))
                                    else mode = m
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(label, color = if (m == 1) Color(0xFF9A9CA6) else Color.White, fontSize = 14.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L("帧级精准：从起点后关键帧导出（不含起点前画面）", "Frame accurate: export from the keyframe after the start (excludes earlier frames)"), color = Color(0xFF9A9CA6), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(checked = frameAccurate, onCheckedChange = { frameAccurate = it }, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF2A3A66)))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(L("烧录字幕（需重编码，暂不支持）", "Burn subtitles (requires re-encoding, not supported yet)"), color = Color(0xFF9A9CA6), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Switch(checked = burnSub, onCheckedChange = { onToast(NeoL10n.t(context, "烧录字幕需要重新编码，暂未支持", "Burning subtitles requires re-encoding and is not supported yet")) }, enabled = false)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(L("起", "Start"), color = Color(0xFF9A9CA6), fontSize = 12.sp)
                        OutlinedTextField(value = startText, onValueChange = { startText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { setStartMs((curPosSec * 1000).toLong()) }) { Text(L("开始", "Set start")) }
                    }
                    Text(
                        L("时长：${segMs?.let { formatTenths(it / 1000.0) } ?: "--:--.-"}", "Duration: ${segMs?.let { formatTenths(it / 1000.0) } ?: "--:--.-"}"),
                        color = Color(0xFFD0D6E8), fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(L("止", "End"), color = Color(0xFF9A9CA6), fontSize = 12.sp)
                        OutlinedTextField(value = endText, onValueChange = { endText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { setEndMs((curPosSec * 1000).toLong()) }) { Text(L("结束", "Set end")) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { setStartMs((curPosSec * 1000).toLong()) }) { Text(L("范围起点", "Range start")) }
                    OutlinedButton(onClick = { setEndMs((curPosSec * 1000).toLong()) }) { Text(L("范围终点", "Range end")) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { setStartMs(((startMs ?: 0) - 33).coerceAtLeast(0)) }) { Text(L("-1 帧", "-1 frame")) }
                    TextButton(onClick = { setStartMs((startMs ?: 0) + 33) }) { Text(L("+1 帧", "+1 frame")) }
                    TextButton(onClick = {
                        val s = startMs; val e = endMs
                        if (s == null || e == null || e <= s) {
                            onToast(NeoL10n.t(context, "时间无效，无法试看", "Invalid time range; cannot preview"))
                        } else {
                            loopOn = !loopOn
                            onLoopPreview(s, e, loopOn)
                        }
                    }) { Text(if (loopOn) L("停止 A-B 循环", "Stop A-B loop") else L("A-B 循环试看", "Preview A-B loop")) }
                    TextButton(onClick = { setEndMs(((endMs ?: 0) - 33).coerceAtLeast(0)) }) { Text(L("-1 帧", "-1 frame")) }
                    TextButton(onClick = { setEndMs((endMs ?: 0) + 33) }) { Text(L("+1 帧", "+1 frame")) }
                }
                if (resText.isNotBlank() || estBytes > 0) {
                    Text(
                        buildString {
                            if (resText.isNotBlank()) append(NeoL10n.t(context, "尺寸：$resText", "Size: $resText"))
                            if (estBytes > 0) append(if (isNotEmpty()) "   ·   " else "").append(
                                NeoL10n.t(context, "预估大小：约 ${com.example.alistmpv.ui.neoplayer.formatBytes(estBytes)}", "Estimated size: ~${com.example.alistmpv.ui.neoplayer.formatBytes(estBytes)}")
                            )
                        },
                        color = Color(0xFF9A9CA6), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text(L("静音导出", "Mute export"), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(checked = muteExport || mode == 2, onCheckedChange = { muteExport = it }, enabled = mode != 2, colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF2A3A66)))
                }
                if (running) {
                    Spacer(Modifier.height(8.dp))
                    Text(L("正在导出片段…", "Exporting clip…"), color = Color(0xFFBCCAFB), fontSize = 14.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = msOf(startText); val e = msOf(endText)
                when {
                    s == null || e == null -> onToast(NeoL10n.t(context, "时间格式无效（示例：00:05.0）", "Invalid time format (e.g. 00:05.0)"))
                    e <= s -> onToast(NeoL10n.t(context, "结束时间需大于开始时间", "End time must be greater than start time"))
                    else -> onExport(s, e, ClipUiOptions(audioOnly = mode == 2, muteAudio = muteExport, frameAccurate = frameAccurate, outputName = fileName.trim().ifBlank { null }))
                }
            }, enabled = !running) {
                Text(if (running) L("导出中…", "Exporting…") else L("保存片段", "Save clip"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !running) { Text(L("取消", "Cancel"), color = Color(0xFFBCCAFB)) }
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
                Icon(Icons.Filled.ArrowBack, contentDescription = L("返回箭头", "Back"), tint = Color.White, modifier = Modifier.size(28.dp))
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
                    contentDescription = L("媒体信息", "Media info"),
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
                    Icon(Icons.Filled.SkipPrevious, contentDescription = L("上一首", "Previous"), tint = Color.White, modifier = Modifier.size((38 * controlScale).dp))
                }
                Spacer(Modifier.width((22 * controlScale).dp))
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size((76 * controlScale).dp)) {
                Icon(
                    if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (paused) L("播放", "Play") else L("暂停", "Pause"),
                    tint = Color.White,
                    modifier = Modifier.size((52 * controlScale).dp)
                )
            }
            if (showPrevNext) {
                Spacer(Modifier.width((22 * controlScale).dp))
                IconButton(onClick = onNext, modifier = Modifier.size((64 * controlScale).dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = L("下一首", "Next"), tint = Color.White, modifier = Modifier.size((38 * controlScale).dp))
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
/** 将 SAF 选择的外部字幕/音轨复制到缓存目录，供 mpv sub-add/audio-add 使用。 */
private fun copyExternalToCache(context: Context, uri: android.net.Uri): File? = runCatching {
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull() ?: ("ext_" + System.currentTimeMillis())
    val dir = File(context.cacheDir, "ext_imports").apply { mkdirs() }
    val out = File(dir, name.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
    context.contentResolver.openInputStream(uri)?.use { input ->
        out.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    out
}.getOrNull()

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
    customPreset: Pair<String, List<Float>>? = null,
    onApply: (List<Float>) -> Unit,
    onSavePreset: (String, List<Float>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val bandLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    val gains = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateListOf<Float>().apply { repeat(10) { add(0f) } }
    }
    var showSavePrompt by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    val presets = buildList {
        add("平直" to List(10) { 0f })
        add("对白" to listOf(-3f, -2f, 0f, 2f, 3f, 4f, 3f, 1f, 0f, -2f))
        add("影院" to listOf(3f, 2f, 1f, 0f, 0f, 0f, 1f, 2f, 3f, 3f))
        add("夜间" to listOf(4f, 3f, 2f, 1f, 0f, -1f, -2f, -3f, -3f, -3f))
        add("低音增强" to listOf(6f, 5f, 4f, 2f, 1f, 0f, 0f, 0f, 0f, 0f))
        add("清晰人声" to listOf(-2f, -1f, 1f, 3f, 5f, 5f, 4f, 2f, 0f, -1f))
        add("耳机" to listOf(2f, 1f, 0f, 1f, 2f, 2f, 1f, 1f, 2f, 2f))
        add("体育" to listOf(3f, 2f, 2f, 2f, 1f, 0f, 0f, 1f, 2f, 3f))
        if (customPreset != null) add(customPreset)
    }
    fun applyGains() = onApply(gains.toList())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(L("音频均衡器", "Audio equalizer"), color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    gains.indices.forEach { gains[it] = 0f }
                    onReset()
                }) { Icon(Icons.Filled.RestartAlt, contentDescription = L("重置", "Reset"), tint = Color.White) }
                IconButton(onClick = { showSavePrompt = true }) {
                    Icon(Icons.Filled.Save, contentDescription = L("保存预设", "Save preset"), tint = Color.White)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = L("关闭", "Close"), tint = Color.White) }
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 540.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (name, presetGains) ->
                        val selected = gains.toList() == presetGains
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF2A3A66) else Color(0xFF2A2A33))
                                .clickable {
                                    presetGains.forEachIndexed { i, g -> if (i < gains.size) gains[i] = g }
                                    applyGains()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            val displayName = when (name) {
                                "平直" -> L("平直", "Flat")
                                "对白" -> L("对白", "Dialogue")
                                "影院" -> L("影院", "Cinema")
                                "夜间" -> L("夜间", "Night")
                                "低音增强" -> L("低音增强", "Bass boost")
                                "清晰人声" -> L("清晰人声", "Vocal clarity")
                                "耳机" -> L("耳机", "Headphones")
                                "体育" -> L("体育", "Sports")
                                else -> name
                            }
                            Text(displayName, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                bandLabels.forEachIndexed { i, label ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color(0xFFD0D6E8), fontSize = 13.sp, modifier = Modifier.width(44.dp))
                        Slider(
                            value = gains[i],
                            onValueChange = { gains[i] = it; applyGains() },
                            valueRange = -12f..12f,
                            steps = 23,
                            modifier = Modifier.weight(1f)
                        )
                        Text("%+.0f".format(Locale.US, gains[i]), color = Color.White, fontSize = 13.sp, modifier = Modifier.width(40.dp))
                    }
                }
                if (showSavePrompt) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        label = { Text(L("预设名称", "Preset name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        if (presetName.isNotBlank()) {
                            onSavePreset(presetName.trim(), gains.toList())
                            showSavePrompt = false
                        }
                    }) { Text(L("保存预设", "Save preset")) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(L("关闭", "Close"), color = Color(0xFFBCCAFB)) }
        },
        containerColor = Color(0xFF1E1E24)
    )
}


