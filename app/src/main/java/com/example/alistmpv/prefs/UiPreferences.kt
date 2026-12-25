package com.example.alistmpv.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** 播放器手势/书签、隐私文件夹、壁纸主题、播放器工具栏布局等 UI 偏好。 */
class UiPreferences(context: Context) {
    private val ds = context.settingsDataStore

    // ---- 播放器工具栏布局 ----
    /** 工具栏顺序（id 列表，CSV）；为空表示使用默认顺序。 */
    val playerToolOrder: Flow<List<String>> = ds.data.map { p ->
        p[TOOL_ORDER]?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
    }
    /** 被隐藏的工具 id（CSV）。 */
    val playerToolDisabled: Flow<Set<String>> = ds.data.map { p ->
        p[TOOL_DISABLED]?.split(',')?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun setPlayerToolOrder(ids: List<String>) = ds.edit { it[TOOL_ORDER] = ids.joinToString(",") }
    suspend fun setPlayerToolDisabled(ids: Set<String>) = ds.edit { it[TOOL_DISABLED] = ids.joinToString(",") }
    suspend fun resetPlayerLayout() = ds.edit {
        it.remove(TOOL_ORDER)
        it.remove(TOOL_DISABLED)
    }

    // ---- 手势 ----
    val gestureSeek: Flow<Boolean> = ds.data.map { it[GESTURE_SEEK] ?: true }
    val gestureVertical: Flow<Boolean> = ds.data.map { it[GESTURE_VERTICAL] ?: true }
    val gestureLongPress: Flow<Boolean> = ds.data.map { it[GESTURE_LONG_PRESS] ?: true }
    val gestureDoubleTap: Flow<Boolean> = ds.data.map { it[GESTURE_DOUBLE_TAP] ?: true }

    suspend fun setGestureSeek(v: Boolean) = ds.edit { it[GESTURE_SEEK] = v }
    suspend fun setGestureVertical(v: Boolean) = ds.edit { it[GESTURE_VERTICAL] = v }
    suspend fun setGestureLongPress(v: Boolean) = ds.edit { it[GESTURE_LONG_PRESS] = v }
    suspend fun setGestureDoubleTap(v: Boolean) = ds.edit { it[GESTURE_DOUBLE_TAP] = v }

    // ---- 播放器设置页（对齐原版 NeoPlayer 设置 → 播放器） ----
    /** 方向：跟随视频 / 横屏 / 竖屏 / 自动 */
    val playerOrientation: Flow<String> = ds.data.map { it[PLAYER_ORIENTATION] ?: "跟随视频" }
    val saveProgressOnExit: Flow<Boolean> = ds.data.map { it[SAVE_PROGRESS] ?: true }
    val showResumeFromStartHint: Flow<Boolean> = ds.data.map { it[RESUME_HINT] ?: true }
    val closeOnPlaybackEnd: Flow<Boolean> = ds.data.map { it[CLOSE_ON_END] ?: false }
    val exitPlaybackPrompt: Flow<Boolean> = ds.data.map { it[EXIT_PROMPT] ?: false }
    val autoPlayNext: Flow<Boolean> = ds.data.map { it[AUTO_PLAY_NEXT] ?: true }
    val enablePrevNextNav: Flow<Boolean> = ds.data.map { it[PREV_NEXT_NAV] ?: true }
    val rememberBrightness: Flow<Boolean> = ds.data.map { it[REMEMBER_BRIGHTNESS] ?: true }
    val autoPip: Flow<Boolean> = ds.data.map { it[AUTO_PIP] ?: false }
    val showSeekTime: Flow<Boolean> = ds.data.map { it[SHOW_SEEK_TIME] ?: true }
    val showTimeOnHorizontalSwipe: Flow<Boolean> = ds.data.map { it[SHOW_TIME_SWIPE] ?: true }
    val useHrSeek: Flow<Boolean> = ds.data.map { it[USE_HR_SEEK] ?: true }
    /** 自定义快进时长（秒，原版默认 90s） */
    val seekStepSeconds: Flow<Int> = ds.data.map { it[SEEK_STEP] ?: 90 }
    val enableCacheConfig: Flow<Boolean> = ds.data.map { it[ENABLE_CACHE] ?: false }
    val useDefaultCachePolicy: Flow<Boolean> = ds.data.map { it[DEFAULT_CACHE] ?: true }
    /** 跳过片头/片尾（秒，0=关闭） */
    val skipIntroSeconds: Flow<Int> = ds.data.map { it[SKIP_INTRO] ?: 0 }
    val skipOutroSeconds: Flow<Int> = ds.data.map { it[SKIP_OUTRO] ?: 0 }
    /** 播放器控件大小百分比 75-150 */
    val playerControlSize: Flow<Int> = ds.data.map { it[CONTROL_SIZE] ?: 100 }

    // ---- 手势设置页（对齐原版 设置 → 手势） ----
    /** 左右滑动灵敏度 1-100（原版默认 16/100 低） */
    val seekSensitivity: Flow<Int> = ds.data.map { it[SEEK_SENSITIVITY] ?: 16 }
    val showSeekBarOnSwipe: Flow<Boolean> = ds.data.map { it[SHOW_SEEKBAR_SWIPE] ?: true }
    val allowNegativeBrightness: Flow<Boolean> = ds.data.map { it[NEGATIVE_BRIGHTNESS] ?: false }
    val swapVolumeBrightness: Flow<Boolean> = ds.data.map { it[SWAP_VOL_BRI] ?: false }
    /** 音量/亮度滑块宽度 dp（原版默认 15dp） */
    val sliderWidthDp: Flow<Int> = ds.data.map { it[SLIDER_WIDTH] ?: 15 }

    suspend fun setPlayerOrientation(v: String) = ds.edit { it[PLAYER_ORIENTATION] = v }
    suspend fun setSaveProgressOnExit(v: Boolean) = ds.edit { it[SAVE_PROGRESS] = v }
    suspend fun setShowResumeFromStartHint(v: Boolean) = ds.edit { it[RESUME_HINT] = v }
    suspend fun setCloseOnPlaybackEnd(v: Boolean) = ds.edit { it[CLOSE_ON_END] = v }
    suspend fun setExitPlaybackPrompt(v: Boolean) = ds.edit { it[EXIT_PROMPT] = v }
    suspend fun setAutoPlayNext(v: Boolean) = ds.edit { it[AUTO_PLAY_NEXT] = v }
    suspend fun setEnablePrevNextNav(v: Boolean) = ds.edit { it[PREV_NEXT_NAV] = v }
    suspend fun setRememberBrightness(v: Boolean) = ds.edit { it[REMEMBER_BRIGHTNESS] = v }
    suspend fun setAutoPip(v: Boolean) = ds.edit { it[AUTO_PIP] = v }
    suspend fun setShowSeekTime(v: Boolean) = ds.edit { it[SHOW_SEEK_TIME] = v }
    suspend fun setShowTimeOnHorizontalSwipe(v: Boolean) = ds.edit { it[SHOW_TIME_SWIPE] = v }
    suspend fun setUseHrSeek(v: Boolean) = ds.edit { it[USE_HR_SEEK] = v }
    suspend fun setSeekStepSeconds(v: Int) = ds.edit { it[SEEK_STEP] = v.coerceIn(3, 300) }
    suspend fun setEnableCacheConfig(v: Boolean) = ds.edit { it[ENABLE_CACHE] = v }
    suspend fun setUseDefaultCachePolicy(v: Boolean) = ds.edit { it[DEFAULT_CACHE] = v }
    suspend fun setSkipIntroSeconds(v: Int) = ds.edit { it[SKIP_INTRO] = v.coerceAtLeast(0) }
    suspend fun setSkipOutroSeconds(v: Int) = ds.edit { it[SKIP_OUTRO] = v.coerceAtLeast(0) }
    suspend fun setPlayerControlSize(v: Int) = ds.edit { it[CONTROL_SIZE] = v.coerceIn(75, 150) }
    suspend fun setSeekSensitivity(v: Int) = ds.edit { it[SEEK_SENSITIVITY] = v.coerceIn(1, 100) }
    suspend fun setShowSeekBarOnSwipe(v: Boolean) = ds.edit { it[SHOW_SEEKBAR_SWIPE] = v }
    suspend fun setAllowNegativeBrightness(v: Boolean) = ds.edit { it[NEGATIVE_BRIGHTNESS] = v }
    suspend fun setSwapVolumeBrightness(v: Boolean) = ds.edit { it[SWAP_VOL_BRI] = v }
    suspend fun setSliderWidthDp(v: Int) = ds.edit { it[SLIDER_WIDTH] = v.coerceIn(8, 40) }

    // ---- 外观设置页 ----
    val amoledBlack: Flow<Boolean> = ds.data.map { it[AMOLED_BLACK] ?: false }
    /** 应用界面缩放百分比 80-125（原版默认 100）。 */
    val uiScalePercent: Flow<Int> = ds.data.map { it[UI_SCALE] ?: 100 }
    suspend fun setAmoledBlack(v: Boolean) = ds.edit { it[AMOLED_BLACK] = v }
    suspend fun setUiScalePercent(v: Int) = ds.edit { it[UI_SCALE] = v.coerceIn(80, 125) }

    // ---- 画质增强模式（Anime4K / HDR Toys） ----
    val anime4kMode: Flow<String> = ds.data.map { it[ANIME4K_MODE] ?: "B_PLUS" }
    val anime4kQuality: Flow<String> = ds.data.map { it[ANIME4K_QUALITY] ?: "BALANCED" }
    val hdrtTone: Flow<String> = ds.data.map { it[HDR_TONE] ?: "BT2390" }
    val hdrtGamut: Flow<String> = ds.data.map { it[HDR_GAMUT] ?: "BOTTOSSON" }
    suspend fun setAnime4kMode(v: String) = ds.edit { it[ANIME4K_MODE] = v }
    suspend fun setAnime4kQuality(v: String) = ds.edit { it[ANIME4K_QUALITY] = v }
    suspend fun setHdrtTone(v: String) = ds.edit { it[HDR_TONE] = v }
    suspend fun setHdrtGamut(v: String) = ds.edit { it[HDR_GAMUT] = v }

    // ---- 音频均衡器自定义预设 ----
    val eqCustomName: Flow<String> = ds.data.map { it[EQ_CUSTOM_NAME] ?: "" }
    val eqCustomGains: Flow<List<Float>> = ds.data.map { p ->
        p[EQ_CUSTOM_GAINS]?.split(',')?.mapNotNull { it.trim().toFloatOrNull() } ?: emptyList()
    }
    suspend fun setEqCustom(name: String, gains: List<Float>) = ds.edit {
        it[EQ_CUSTOM_NAME] = name
        it[EQ_CUSTOM_GAINS] = gains.joinToString(",") { "%.1f".format(it) }
    }

    // ---- 书签（按媒体 key 存 JSON） ----
    data class Bookmark(val positionMs: Long, val note: String, val createdAt: Long)

    private fun readBookmarks(p: androidx.datastore.preferences.core.Preferences, mediaKey: String): List<Bookmark> {
        val raw = p[BOOKMARKS] ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray(mediaKey) ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Bookmark(
                    positionMs = o.optLong("pos"),
                    note = o.optString("note"),
                    createdAt = o.optLong("at")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun writeBookmarks(
        p: androidx.datastore.preferences.core.Preferences,
        mediaKey: String,
        list: List<Bookmark>
    ): String {
        val root = runCatching { JSONObject(p[BOOKMARKS] ?: "{}") }.getOrElse { JSONObject() }
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().put("pos", b.positionMs).put("note", b.note).put("at", b.createdAt))
        }
        root.put(mediaKey, arr)
        return root.toString()
    }

    suspend fun getBookmarks(mediaKey: String): List<Bookmark> =
        readBookmarks(ds.data.first(), mediaKey).sortedBy { it.positionMs }

    suspend fun addBookmark(mediaKey: String, positionMs: Long, note: String) {
        ds.edit { p ->
            val list = readBookmarks(p, mediaKey) + Bookmark(positionMs, note, System.currentTimeMillis())
            p[BOOKMARKS] = writeBookmarks(p, mediaKey, list)
        }
    }

    suspend fun removeBookmark(mediaKey: String, createdAt: Long) {
        ds.edit { p ->
            val list = readBookmarks(p, mediaKey).filterNot { it.createdAt == createdAt }
            p[BOOKMARKS] = writeBookmarks(p, mediaKey, list)
        }
    }

    // ---- 隐私文件夹 ----
    val privacyPinHash: Flow<String> = ds.data.map { it[PRIVACY_PIN_HASH] ?: "" }
    val privacyHiddenBuckets: Flow<Set<Long>> = ds.data.map { p ->
        p[PRIVACY_HIDDEN]?.split(',')?.mapNotNull { it.trim().toLongOrNull() }?.toSet() ?: emptySet()
    }

    suspend fun setPrivacyPin(pin: String) = ds.edit { it[PRIVACY_PIN_HASH] = sha256(pin) }
    suspend fun clearPrivacyPin() = ds.edit { it.remove(PRIVACY_PIN_HASH) }
    suspend fun setPrivacyHiddenBuckets(buckets: Set<Long>) =
        ds.edit { it[PRIVACY_HIDDEN] = buckets.joinToString(",") }

    fun verifyPrivacyPin(pin: String, hash: String): Boolean = hash.isNotBlank() && sha256(pin) == hash

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    // ---- 壁纸主题 ----
    /** "default" / "lavender" / "peach" / "mint" / "ocean" / "uri:<content uri>" */
    val wallpaper: Flow<String> = ds.data.map { it[WALLPAPER] ?: "default" }
    suspend fun setWallpaper(v: String) = ds.edit { it[WALLPAPER] = v }

    // ---- 应用语言（设置 → 切换语言） ----
    /** "" = 跟随系统；"zh-CN" 简体中文；"en-US" English。 */
    val appLocale: Flow<String> = ds.data.map { it[APP_LOCALE] ?: "" }
    suspend fun setAppLocale(v: String) = ds.edit { it[APP_LOCALE] = v }

    // ---- 播放器显示/手势扩展（对齐原版设置页「显示」与手势细项） ----
    val keepScreenOnWhilePaused: Flow<Boolean> = ds.data.map { it[KEEP_SCREEN_PAUSED] ?: false }
    val autoPlayAfterUnlock: Flow<Boolean> = ds.data.map { it[AUTO_PLAY_UNLOCK] ?: false }
    val doubleTapRipple: Flow<Boolean> = ds.data.map { it[DOUBLE_TAP_RIPPLE] ?: true }
    val doubleTapSeek: Flow<Boolean> = ds.data.map { it[DOUBLE_TAP_SEEK] ?: true }
    val centerSingleTapPlayPause: Flow<Boolean> = ds.data.map { it[CENTER_SINGLE_TAP] ?: false }
    /** 长按倍速（百分比，如 200 = 2.00x）。 */
    val longPressSpeedPct: Flow<Int> = ds.data.map { it[LONG_PRESS_SPEED] ?: 200 }
    val pinchZoomEnabled: Flow<Boolean> = ds.data.map { it[PINCH_ZOOM] ?: true }
    /** 常驻状态信息条："无" / "精简" / "详细"。 */
    val statusInfoBarMode: Flow<String> = ds.data.map { it[STATUS_INFO_BAR] ?: "无" }
    val mediaInfoBadges: Flow<Boolean> = ds.data.map { it[MEDIA_INFO_BADGES] ?: true }
    val panelOpacityPercent: Flow<Int> = ds.data.map { it[PANEL_OPACITY] ?: 100 }
    val showSystemStatusBar: Flow<Boolean> = ds.data.map { it[SHOW_STATUS_BAR] ?: false }
    val showNavBarWithControls: Flow<Boolean> = ds.data.map { it[SHOW_NAV_BAR] ?: false }
    val safeAreaWindow: Flow<Boolean> = ds.data.map { it[SAFE_AREA_WINDOW] ?: false }

    suspend fun setKeepScreenOnWhilePaused(v: Boolean) = ds.edit { it[KEEP_SCREEN_PAUSED] = v }
    suspend fun setAutoPlayAfterUnlock(v: Boolean) = ds.edit { it[AUTO_PLAY_UNLOCK] = v }
    suspend fun setDoubleTapRipple(v: Boolean) = ds.edit { it[DOUBLE_TAP_RIPPLE] = v }
    suspend fun setDoubleTapSeek(v: Boolean) = ds.edit { it[DOUBLE_TAP_SEEK] = v }
    suspend fun setCenterSingleTapPlayPause(v: Boolean) = ds.edit { it[CENTER_SINGLE_TAP] = v }
    suspend fun setLongPressSpeedPct(v: Int) = ds.edit { it[LONG_PRESS_SPEED] = v.coerceIn(125, 400) }
    suspend fun setPinchZoomEnabled(v: Boolean) = ds.edit { it[PINCH_ZOOM] = v }
    suspend fun setStatusInfoBarMode(v: String) = ds.edit { it[STATUS_INFO_BAR] = v }
    suspend fun setMediaInfoBadges(v: Boolean) = ds.edit { it[MEDIA_INFO_BADGES] = v }
    suspend fun setPanelOpacityPercent(v: Int) = ds.edit { it[PANEL_OPACITY] = v.coerceIn(30, 100) }
    suspend fun setShowSystemStatusBar(v: Boolean) = ds.edit { it[SHOW_STATUS_BAR] = v }
    suspend fun setShowNavBarWithControls(v: Boolean) = ds.edit { it[SHOW_NAV_BAR] = v }
    suspend fun setSafeAreaWindow(v: Boolean) = ds.edit { it[SAFE_AREA_WINDOW] = v }

    // ---- 外观扩展：应用主题色 / 表现力布局 / 应用图标 ----
    /** "dynamic" / "lavender" / "ocean" / "mint" / "peach"。 */
    val themeSeed: Flow<String> = ds.data.map { it[THEME_SEED] ?: "lavender" }
    suspend fun setThemeSeed(v: String) = ds.edit { it[THEME_SEED] = v }
    /** "minimal" 极简纯平 / "default" 默认。 */
    val expressiveLayout: Flow<String> = ds.data.map { it[EXPRESSIVE_LAYOUT] ?: "default" }
    suspend fun setExpressiveLayout(v: String) = ds.edit { it[EXPRESSIVE_LAYOUT] = v }
    /** "default" / "ocean" / "mint" / "peach" / "dark"。 */
    val appIconVariant: Flow<String> = ds.data.map { it[APP_ICON] ?: "default" }
    suspend fun setAppIconVariant(v: String) = ds.edit { it[APP_ICON] = v }

    companion object {
        private val TOOL_ORDER = stringPreferencesKey("ui_player_tool_order")
        private val TOOL_DISABLED = stringPreferencesKey("ui_player_tool_disabled")
        private val GESTURE_SEEK = booleanPreferencesKey("ui_gesture_seek")
        private val GESTURE_VERTICAL = booleanPreferencesKey("ui_gesture_vertical")
        private val GESTURE_LONG_PRESS = booleanPreferencesKey("ui_gesture_long_press")
        private val GESTURE_DOUBLE_TAP = booleanPreferencesKey("ui_gesture_double_tap")
        private val BOOKMARKS = stringPreferencesKey("ui_bookmarks_json")
        private val PRIVACY_PIN_HASH = stringPreferencesKey("ui_privacy_pin_hash")
        private val PRIVACY_HIDDEN = stringPreferencesKey("ui_privacy_hidden_buckets")
        private val WALLPAPER = stringPreferencesKey("ui_wallpaper")
        private val APP_LOCALE = stringPreferencesKey("ui_app_locale")
        private val PLAYER_ORIENTATION = stringPreferencesKey("ui_player_orientation")
        private val SAVE_PROGRESS = booleanPreferencesKey("ui_save_progress")
        private val RESUME_HINT = booleanPreferencesKey("ui_resume_hint")
        private val CLOSE_ON_END = booleanPreferencesKey("ui_close_on_end")
        private val EXIT_PROMPT = booleanPreferencesKey("ui_exit_prompt")
        private val AUTO_PLAY_NEXT = booleanPreferencesKey("ui_auto_play_next")
        private val PREV_NEXT_NAV = booleanPreferencesKey("ui_prev_next_nav")
        private val REMEMBER_BRIGHTNESS = booleanPreferencesKey("ui_remember_brightness")
        private val AUTO_PIP = booleanPreferencesKey("ui_auto_pip")
        private val SHOW_SEEK_TIME = booleanPreferencesKey("ui_show_seek_time")
        private val SHOW_TIME_SWIPE = booleanPreferencesKey("ui_show_time_swipe")
        private val USE_HR_SEEK = booleanPreferencesKey("ui_use_hr_seek")
        private val SEEK_STEP = intPreferencesKey("ui_seek_step")
        private val ENABLE_CACHE = booleanPreferencesKey("ui_enable_cache")
        private val DEFAULT_CACHE = booleanPreferencesKey("ui_default_cache")
        private val SKIP_INTRO = intPreferencesKey("ui_skip_intro")
        private val SKIP_OUTRO = intPreferencesKey("ui_skip_outro")
        private val CONTROL_SIZE = intPreferencesKey("ui_control_size")
        private val SEEK_SENSITIVITY = intPreferencesKey("ui_seek_sensitivity")
        private val SHOW_SEEKBAR_SWIPE = booleanPreferencesKey("ui_show_seekbar_swipe")
        private val NEGATIVE_BRIGHTNESS = booleanPreferencesKey("ui_negative_brightness")
        private val SWAP_VOL_BRI = booleanPreferencesKey("ui_swap_vol_bri")
        private val SLIDER_WIDTH = intPreferencesKey("ui_slider_width")
        private val AMOLED_BLACK = booleanPreferencesKey("ui_amoled_black")
        private val UI_SCALE = intPreferencesKey("ui_scale_percent")
        private val KEEP_SCREEN_PAUSED = booleanPreferencesKey("ui_keep_screen_paused")
        private val AUTO_PLAY_UNLOCK = booleanPreferencesKey("ui_auto_play_unlock")
        private val DOUBLE_TAP_RIPPLE = booleanPreferencesKey("ui_double_tap_ripple")
        private val DOUBLE_TAP_SEEK = booleanPreferencesKey("ui_double_tap_seek")
        private val CENTER_SINGLE_TAP = booleanPreferencesKey("ui_center_single_tap")
        private val LONG_PRESS_SPEED = intPreferencesKey("ui_long_press_speed_pct")
        private val PINCH_ZOOM = booleanPreferencesKey("ui_pinch_zoom")
        private val STATUS_INFO_BAR = stringPreferencesKey("ui_status_info_bar")
        private val MEDIA_INFO_BADGES = booleanPreferencesKey("ui_media_info_badges")
        private val PANEL_OPACITY = intPreferencesKey("ui_panel_opacity")
        private val SHOW_STATUS_BAR = booleanPreferencesKey("ui_show_status_bar")
        private val SHOW_NAV_BAR = booleanPreferencesKey("ui_show_nav_bar")
        private val SAFE_AREA_WINDOW = booleanPreferencesKey("ui_safe_area_window")
        private val THEME_SEED = stringPreferencesKey("ui_theme_seed")
        private val EXPRESSIVE_LAYOUT = stringPreferencesKey("ui_expressive_layout")
        private val APP_ICON = stringPreferencesKey("ui_app_icon")
        private val ANIME4K_MODE = stringPreferencesKey("ui_anime4k_mode")
        private val ANIME4K_QUALITY = stringPreferencesKey("ui_anime4k_quality")
        private val HDR_TONE = stringPreferencesKey("ui_hdrt_tone")
        private val HDR_GAMUT = stringPreferencesKey("ui_hdrt_gamut")
        private val EQ_CUSTOM_NAME = stringPreferencesKey("ui_eq_custom_name")
        private val EQ_CUSTOM_GAINS = stringPreferencesKey("ui_eq_custom_gains")
    }
}
