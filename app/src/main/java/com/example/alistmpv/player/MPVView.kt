package com.example.alistmpv.player

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import `is`.xyz.mpv.MPVLib
import `is`.xyz.mpv.MPVNode

/**
 * mpv 视图（对应原版 is.xyz.mpv.BaseMPVView + live.alist.mpv.ui.player.MPVView 的合并）。
 * 生命周期严格对齐逆向结果：
 *   initialize → setOptionString(config/config-dir/gpu-shader-cache-dir/icc-cache-dir/flatten-editions)
 *     → initOptions() → init() → postInitOptions() → force-window=no, idle=once → observeProperties
 *   playFile   → 只暂存路径，真正的 loadfile 发生在 surfaceCreated（配合 force-window=yes）
 *   surfaceCreated   → attachSurface + force-window=yes + loadfile / vo
 *   surfaceChanged   → android-surface-size
 *   surfaceDestroyed → vo=null + force-window=no + detachSurface
 */
class MPVView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    interface PlayerListener {
        fun onTimePos(posSeconds: Double?) {}
        fun onDuration(durationSeconds: Double?) {}
        fun onPauseChanged(paused: Boolean) {}
        fun onEofReached(eof: Boolean) {}
        fun onSubtitleText(text: String) {}
        fun onLog(text: String) {}
    }

    @Volatile
    var playerListener: PlayerListener? = null

    var lastError: String? = null
        private set

    /** 待播放文件（surface 就绪后才 loadfile）。 */
    private var pendingFile: String? = null

    var sid: Int = 0
    var secondarySid: Int = 0
    var aid: Int = 0
    var vo: String = ""
        private set
    var forceOpenGlFallback: Boolean = false

    private val mpvListener = object : MPVLib.Listener {
        override fun onProperty(name: String, value: Any?) {
            when (name) {
                "time-pos" -> playerListener?.onTimePos((value as? Number)?.toDouble())
                "duration" -> playerListener?.onDuration((value as? Number)?.toDouble())
                "pause" -> playerListener?.onPauseChanged((value as? Boolean) ?: false)
                "eof-reached" -> playerListener?.onEofReached((value as? Boolean) ?: false)
                "sub-text" -> playerListener?.onSubtitleText((value as? String).orEmpty())
            }
        }

        override fun onEvent(eventId: Int, node: MPVNode?) {}
        override fun onEndFile(reason: Int, error: Int, name: String?) {}
        override fun onLog(prefix: String, level: Int, text: String) {
            playerListener?.onLog("[$level] $prefix: $text")
        }
    }

    init {
        MPVLib.listener = mpvListener
    }

    val isInitialized: Boolean get() = MPVLib.isAvailable && mpvCreated

    private var mpvCreated = false

    /**
     * 对应原版 BaseMPVView.initialize(configDir, cacheDir)。
     * [options] 由调用方提供（等价于子类 initOptions() 的内容）。
     */
    fun initialize(
        path: String? = null,
        voArg: String = "gpu",
        configDir: String = context.filesDir.absolutePath + "/mpv",
        cacheDir: String = context.cacheDir.absolutePath + "/mpv",
        loadScripts: Boolean = true,
        options: Map<String, String>? = null,
        postOptions: Map<String, String>? = null
    ): Boolean {
        if (!MPVLib.ensureLoaded()) {
            lastError = com.example.alistmpv.prefs.AppText.t("libplayer / libmpv 未加载", "libplayer / libmpv not loaded")
            return false
        }
        return runCatching {
            java.io.File(configDir).mkdirs()
            java.io.File(cacheDir).mkdirs()
            vo = voArg
            if (!mpvCreated) {
                MPVLib.create(context.applicationContext)
                MPVLib.setOptionString("config", "yes")
                MPVLib.setOptionString("config-dir", configDir)
                MPVLib.setOptionString("load-scripts", if (loadScripts) "yes" else "no")
                for (name in arrayOf("gpu-shader-cache-dir", "icc-cache-dir")) {
                    MPVLib.setOptionString(name, cacheDir)
                }
                MPVLib.setOptionString("flatten-editions", "yes")
                // initOptions()：调用方提供的选项表
                options?.forEach { (n, v) ->
                    val rc = MPVLib.setOptionString(n, v)
                    if (rc != 0) Log.w("mpv", "setOptionString($n) failed: rc=$rc")
                }
                MPVLib.init()
                // postInitOptions()
                postOptions?.forEach { (n, v) -> MPVLib.setOptionString(n, v) }
                MPVLib.setOptionString("force-window", "no")
                MPVLib.setOptionString("idle", "once")
                holder.addCallback(this)
                observeProperties()
                mpvCreated = true
            }
            if (path != null) pendingFile = path
            // 若 surface 已就绪（holder 已创建），立即补一次 loadfile 路径
            if (path != null && holder.surface?.isValid == true) {
                playNow(path)
            }
            true
        }.getOrElse { t ->
            lastError = t.message ?: t.javaClass.simpleName
            false
        }
    }

    /** 对应子类 initOptions 的默认选项（BaseMPVView 为抽象方法）。 */
    open fun initOptions() {
        if (!MPVLib.ensureLoaded()) return
        MpvOptions.baseOptions().forEach { (name, value) -> MPVLib.setOptionString(name, value) }
    }

    private fun observeProperties() {
        if (!MPVLib.ensureLoaded()) return
        // mpv 的 MPV_FORMAT_*: STRING=1, FLAG=3, INT64=4, DOUBLE=5, NODE=6
        MPVLib.observeProperty("time-pos", 5)
        MPVLib.observeProperty("duration", 5)
        MPVLib.observeProperty("pause", 3)
        MPVLib.observeProperty("eof-reached", 3)
        MPVLib.observeProperty("sub-text", 1)
    }

    private fun playNow(path: String) {
        MPVLib.setOptionString("force-window", "yes")
        if (vo.isNotBlank()) MPVLib.setPropertyString("vo", vo)
        MPVLib.command(arrayOf("loadfile", path))
    }

    fun applyOptions(options: Map<String, String>) {
        if (!MPVLib.ensureLoaded()) return
        options.forEach { (name, value) -> MPVLib.setOptionString(name, value) }
    }

    fun playFile(path: String) {
        pendingFile = path
        if (mpvCreated && holder.surface?.isValid == true) playNow(path)
    }

    fun command(vararg args: String) {
        if (mpvCreated && MPVLib.ensureLoaded()) MPVLib.command(arrayOf(*args))
    }

    fun setPause(paused: Boolean) {
        if (mpvCreated) MPVLib.setPropertyBoolean("pause", paused)
    }

    fun seekBy(seconds: Double) {
        if (mpvCreated) MPVLib.command(arrayOf("seek", seconds.toString(), "relative"))
    }

    fun seekTo(seconds: Double) {
        if (mpvCreated) MPVLib.command(arrayOf("seek", seconds.toString(), "absolute"))
    }

    fun setSpeed(speed: Float) {
        if (mpvCreated) MPVLib.setPropertyDouble("speed", speed.toDouble())
    }

    /** 当前音量（mpv `volume` 属性，默认 100）。 */
    fun getVolume(): Int {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return 100
        return runCatching { MPVLib.getPropertyInt("volume") }.getOrNull() ?: 100
    }

    fun setVolume(volume: Float) {
        if (mpvCreated) MPVLib.setPropertyDouble("volume", volume.toDouble())
    }

    fun setVo(voName: String) {
        vo = voName
        if (mpvCreated) MPVLib.setPropertyString("vo", voName)
    }

    fun addSubtitle(path: String, select: Boolean = true) {
        if (mpvCreated) MPVLib.command(arrayOf("sub-add", path, if (select) "select" else "auto"))
    }

    fun removeSubtitle(id: Int) {
        if (mpvCreated) MPVLib.command(arrayOf("sub-remove", id.toString()))
    }

    fun addAudio(path: String, select: Boolean = true) {
        if (mpvCreated) MPVLib.command(arrayOf("audio-add", path, if (select) "select" else "auto"))
    }

    fun removeAudio(id: Int) {
        if (mpvCreated) MPVLib.command(arrayOf("audio-remove", id.toString()))
    }

    data class ChapterInfo(val title: String, val timeSec: Double)

    /** 读取 mpv `chapter-list`（逐项属性，兼容上游 JNI）。 */
    fun chapterList(): List<ChapterInfo> {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return emptyList()
        val count = runCatching { MPVLib.getPropertyInt("chapter-list/count") }.getOrNull() ?: 0
        return (0 until count).map { i ->
            ChapterInfo(
                title = runCatching { MPVLib.getPropertyString("chapter-list/$i/title") }.getOrNull().orEmpty(),
                timeSec = runCatching { MPVLib.getPropertyDouble("chapter-list/$i/time") }.getOrNull() ?: 0.0
            )
        }
    }

    fun setAudioTrack(id: Int) {
        aid = id
        if (mpvCreated) MPVLib.setPropertyInt("aid", id)
    }

    fun setSubtitleTrack(id: Int) {
        sid = id
        if (mpvCreated) MPVLib.setPropertyInt("sid", id)
    }

    data class TrackInfo(
        val id: Int,
        val type: String,
        val codec: String,
        val lang: String,
        val title: String,
        val selected: Boolean,
        val external: Boolean
    )

    /** 读取 mpv `track-list` 属性，解析为轨道列表（对应原版音轨/字幕选择 UI）。 */
    fun trackList(): List<TrackInfo> {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return emptyList()
        // 用 track-list/N/... 逐项读取，不依赖 MPVNode 原生回调（兼容上游 mpv-android JNI）
        val count = runCatching { MPVLib.getPropertyInt("track-list/count") }.getOrNull() ?: 0
        return (0 until count).mapNotNull { i ->
            val type = runCatching { MPVLib.getPropertyString("track-list/$i/type") }.getOrNull() ?: return@mapNotNull null
            TrackInfo(
                id = runCatching { MPVLib.getPropertyInt("track-list/$i/id") }.getOrNull() ?: 0,
                type = type,
                codec = runCatching { MPVLib.getPropertyString("track-list/$i/codec") }.getOrNull().orEmpty(),
                lang = runCatching { MPVLib.getPropertyString("track-list/$i/lang") }.getOrNull().orEmpty(),
                title = runCatching { MPVLib.getPropertyString("track-list/$i/title") }.getOrNull().orEmpty(),
                selected = runCatching { MPVLib.getPropertyBoolean("track-list/$i/selected") }.getOrNull() ?: false,
                external = runCatching { MPVLib.getPropertyBoolean("track-list/$i/external") }.getOrNull() ?: false
            )
        }
    }

    fun destroy() {
        if (!MPVLib.ensureLoaded()) return
        if (mpvCreated) {
            runCatching { holder.removeCallback(this) }
            runCatching { MPVLib.destroy() }
            mpvCreated = false
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return
        Log.w("mpv", "attaching surface")
        MPVLib.attachSurface(holder.surface)
        MPVLib.setOptionString("force-window", "yes")
        val file = pendingFile
        if (file == null) {
            MPVLib.setPropertyString("vo", vo)
        } else {
            playNow(file)
            pendingFile = null
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return
        MPVLib.setPropertyString("android-surface-size", "${width}x$height")
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (!mpvCreated || !MPVLib.ensureLoaded()) return
        Log.w("mpv", "detaching surface")
        MPVLib.setPropertyString("vo", "null")
        MPVLib.setOptionString("force-window", "no")
        MPVLib.detachSurface()
    }
}
