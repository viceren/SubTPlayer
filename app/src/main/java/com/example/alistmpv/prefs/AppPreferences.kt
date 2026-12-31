package com.example.alistmpv.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** 镜像逆向结果中的 5 个偏好容器（thb / vm3 / jue / bo0 / re），字段语义化重建。 */
class PlayerPreferences(context: Context) {
    private val ds = context.settingsDataStore
    val speed: Flow<Float> = ds.data.map { it[SPEED] ?: 1.0f }
    val hrSeek: Flow<Boolean> = ds.data.map { it[HR_SEEK] ?: true }
    val cacheEnabled: Flow<Boolean> = ds.data.map { it[CACHE_ENABLED] ?: false }
    val cacheSizeKb: Flow<Int> = ds.data.map { it[CACHE_SIZE_KB] ?: 300 }
    val cacheSecs: Flow<String> = ds.data.map { it[CACHE_SECS] ?: "auto" }
    val screenshotToPictures: Flow<Boolean> = ds.data.map { it[SCREENSHOT_PICTURES] ?: true }

    suspend fun setSpeed(v: Float) = ds.edit { it[SPEED] = v }
    suspend fun setHrSeek(v: Boolean) = ds.edit { it[HR_SEEK] = v }
    suspend fun setCacheEnabled(v: Boolean) = ds.edit { it[CACHE_ENABLED] = v }
    suspend fun setCacheSizeKb(v: Int) = ds.edit { it[CACHE_SIZE_KB] = v }
    suspend fun setCacheSecs(v: String) = ds.edit { it[CACHE_SECS] = v }

    companion object {
        private val SPEED = floatPreferencesKey("player_speed")
        private val HR_SEEK = booleanPreferencesKey("player_hr_seek")
        private val CACHE_ENABLED = booleanPreferencesKey("player_cache_enabled")
        private val CACHE_SIZE_KB = intPreferencesKey("player_cache_size_kb")
        private val CACHE_SECS = stringPreferencesKey("player_cache_secs")
        private val SCREENSHOT_PICTURES = booleanPreferencesKey("player_screenshot_pictures")
    }
}

class DecoderPreferences(context: Context) {
    private val ds = context.settingsDataStore
    /** mpv `vo`（gpu / mediacodec_embed）。 */
    val vo: Flow<String> = ds.data.map { it[VO] ?: "gpu" }
    /** mpv `profile`（如 fast / default）。 */
    val profile: Flow<String> = ds.data.map { it[PROFILE] ?: "fast" }
    /** mpv `hwdec`（mediacodec / mediacodec-copy / no 等）。 */
    val hwdec: Flow<String> = ds.data.map { it[HWDEC] ?: "mediacodec" }
    /** 偏好 gpu-api（可空，交给 autodetect）。 */
    val gpuApi: Flow<String> = ds.data.map { it[GPU_API] ?: "" }
    val gpuContext: Flow<String> = ds.data.map { it[GPU_CONTEXT] ?: "" }
    val forceYuv420p: Flow<Boolean> = ds.data.map { it[YUV420P] ?: false }
    val tunneled: Flow<Boolean> = ds.data.map { it[TUNNELED] ?: false }
    val gpuTiming: Flow<Boolean> = ds.data.map { it[GPU_TIMING] ?: false }

    suspend fun setVo(v: String) = ds.edit { it[VO] = v }
    suspend fun setProfile(v: String) = ds.edit { it[PROFILE] = v }
    suspend fun setHwdec(v: String) = ds.edit { it[HWDEC] = v }
    suspend fun setGpuApi(v: String) = ds.edit { it[GPU_API] = v }
    suspend fun setGpuContext(v: String) = ds.edit { it[GPU_CONTEXT] = v }

    companion object {
        private val VO = stringPreferencesKey("decoder_vo")
        private val PROFILE = stringPreferencesKey("decoder_profile")
        private val HWDEC = stringPreferencesKey("decoder_hwdec")
        private val GPU_API = stringPreferencesKey("decoder_gpu_api")
        private val GPU_CONTEXT = stringPreferencesKey("decoder_gpu_context")
        private val YUV420P = booleanPreferencesKey("decoder_yuv420p")
        private val TUNNELED = booleanPreferencesKey("decoder_tunneled")
        private val GPU_TIMING = booleanPreferencesKey("decoder_gpu_timing")
    }
}

class SubtitlePreferences(context: Context) {
    private val ds = context.settingsDataStore
    val autoLoad: Flow<Boolean> = ds.data.map { it[AUTO_LOAD] ?: true }
    val fontSize: Flow<Int> = ds.data.map { it[FONT_SIZE] ?: 45 }
    val delayMs: Flow<Long> = ds.data.map { it[DELAY_MS] ?: 0L }
    val subSpeed: Flow<Float> = ds.data.map { it[SPEED] ?: 1.0f }
    val font: Flow<String> = ds.data.map { it[FONT] ?: "" }
    val forceStyle: Flow<Boolean> = ds.data.map { it[FORCE_STYLE] ?: false }
    /** ARGB 形式的 Long（字幕文字色，默认白）。 */
    val color: Flow<Long> = ds.data.map { it[COLOR] ?: 0xFFFFFFFFL }
    val borderSize: Flow<Int> = ds.data.map { it[BORDER_SIZE] ?: 3 }
    val shadowOffset: Flow<Int> = ds.data.map { it[SHADOW_OFFSET] ?: 0 }
    val borderColor: Flow<Long> = ds.data.map { it[BORDER_COLOR] ?: 0xFF000000L }
    val backColor: Flow<Long> = ds.data.map { it[BACK_COLOR] ?: 0x00000000L }
    /** "outline" 描边与阴影 / "box" 不透明框。 */
    val styleMode: Flow<String> = ds.data.map { it[STYLE_MODE] ?: "outline" }
    val scaleByWindow: Flow<Boolean> = ds.data.map { it[SCALE_BY_WINDOW] ?: true }
    /** 字幕与视频融合（sub-use-margins=no）。 */
    val subtitleFusion: Flow<Boolean> = ds.data.map { it[SUB_FUSION] ?: false }
    val scale: Flow<Float> = ds.data.map { it[SUB_SCALE] ?: 1.0f }
    val pos: Flow<Int> = ds.data.map { it[SUB_POS] ?: 100 }
    /** 自定义字体目录（SAF 树 URI 字符串）。 */
    val fontsDir: Flow<String> = ds.data.map { it[FONTS_DIR] ?: "" }
    /** 字幕保存目录（SAF 树 URI 字符串）。 */
    val saveDir: Flow<String> = ds.data.map { it[SAVE_DIR] ?: "" }
    val saveToVideoDir: Flow<Boolean> = ds.data.map { it[SAVE_TO_VIDEO_DIR] ?: false }
    val languages: Flow<String> = ds.data.map { it[LANGUAGES] ?: "English, Chinese" }
    val sources: Flow<String> = ds.data.map { it[SOURCES] ?: "" }
    /** 播放器内实时字幕：off / translation / bilingual。 */
    val realtimeMode: Flow<String> = ds.data.map { it[REALTIME_MODE] ?: "off" }
    val realtimeTarget: Flow<String> = ds.data.map { it[REALTIME_TARGET] ?: "中文" }
    /** 播放器内实时 ASR（滑动窗口离线识别媒体音轨）。 */
    val realtimeAsrEnabled: Flow<Boolean> = ds.data.map { it[REALTIME_ASR] ?: false }

    suspend fun setAutoLoad(v: Boolean) = ds.edit { it[AUTO_LOAD] = v }
    suspend fun setFontSize(v: Int) = ds.edit { it[FONT_SIZE] = v }
    suspend fun setDelayMs(v: Long) = ds.edit { it[DELAY_MS] = v }
    suspend fun setSubSpeed(v: Float) = ds.edit { it[SPEED] = v }
    suspend fun setFont(v: String) = ds.edit { it[FONT] = v }
    suspend fun setForceStyle(v: Boolean) = ds.edit { it[FORCE_STYLE] = v }
    suspend fun setColor(v: Long) = ds.edit { it[COLOR] = v }
    suspend fun setBorderSize(v: Int) = ds.edit { it[BORDER_SIZE] = v.coerceIn(0, 20) }
    suspend fun setShadowOffset(v: Int) = ds.edit { it[SHADOW_OFFSET] = v.coerceIn(0, 20) }
    suspend fun setBorderColor(v: Long) = ds.edit { it[BORDER_COLOR] = v }
    suspend fun setBackColor(v: Long) = ds.edit { it[BACK_COLOR] = v }
    suspend fun setStyleMode(v: String) = ds.edit { it[STYLE_MODE] = v }
    suspend fun setScaleByWindow(v: Boolean) = ds.edit { it[SCALE_BY_WINDOW] = v }
    suspend fun setSubtitleFusion(v: Boolean) = ds.edit { it[SUB_FUSION] = v }
    suspend fun setScale(v: Float) = ds.edit { it[SUB_SCALE] = v.coerceIn(0.5f, 2f) }
    suspend fun setPos(v: Int) = ds.edit { it[SUB_POS] = v.coerceIn(85, 110) }
    suspend fun setFontsDir(v: String) = ds.edit { it[FONTS_DIR] = v }
    suspend fun setSaveDir(v: String) = ds.edit { it[SAVE_DIR] = v }
    suspend fun setSaveToVideoDir(v: Boolean) = ds.edit { it[SAVE_TO_VIDEO_DIR] = v }
    suspend fun setLanguages(v: String) = ds.edit { it[LANGUAGES] = v }
    suspend fun setSources(v: String) = ds.edit { it[SOURCES] = v }
    suspend fun setRealtimeMode(v: String) = ds.edit { it[REALTIME_MODE] = v }
    suspend fun setRealtimeTarget(v: String) = ds.edit { it[REALTIME_TARGET] = v }
    suspend fun setRealtimeAsrEnabled(v: Boolean) = ds.edit { it[REALTIME_ASR] = v }

    companion object {
        private val AUTO_LOAD = booleanPreferencesKey("sub_auto_load")
        private val FONT_SIZE = intPreferencesKey("sub_font_size")
        private val DELAY_MS = longPreferencesKey("sub_delay_ms")
        private val SPEED = floatPreferencesKey("sub_speed")
        private val FONT = stringPreferencesKey("sub_font")
        private val FORCE_STYLE = booleanPreferencesKey("sub_force_style")
        private val COLOR = longPreferencesKey("sub_color")
        private val BORDER_SIZE = intPreferencesKey("sub_border_size")
        private val SHADOW_OFFSET = intPreferencesKey("sub_shadow_offset")
        private val BORDER_COLOR = longPreferencesKey("sub_border_color")
        private val BACK_COLOR = longPreferencesKey("sub_back_color")
        private val STYLE_MODE = stringPreferencesKey("sub_style_mode")
        private val SCALE_BY_WINDOW = booleanPreferencesKey("sub_scale_by_window")
        private val SUB_FUSION = booleanPreferencesKey("sub_fusion")
        private val SUB_SCALE = floatPreferencesKey("sub_scale")
        private val SUB_POS = intPreferencesKey("sub_pos")
        private val FONTS_DIR = stringPreferencesKey("sub_fonts_dir")
        private val SAVE_DIR = stringPreferencesKey("sub_save_dir")
        private val SAVE_TO_VIDEO_DIR = booleanPreferencesKey("sub_save_to_video_dir")
        private val LANGUAGES = stringPreferencesKey("sub_languages")
        private val SOURCES = stringPreferencesKey("sub_sources")
        private val REALTIME_MODE = stringPreferencesKey("sub_realtime_mode")
        private val REALTIME_TARGET = stringPreferencesKey("sub_realtime_target")
        private val REALTIME_ASR = booleanPreferencesKey("sub_realtime_asr")
    }
}

class AudioPreferences(context: Context) {
    private val ds = context.settingsDataStore
    val delayMs: Flow<Long> = ds.data.map { it[DELAY_MS] ?: 0L }
    val pitchCorrection: Flow<Boolean> = ds.data.map { it[PITCH] ?: true }
    val volumeMax: Flow<Int> = ds.data.map { it[VOLUME_MAX] ?: 100 }
    val normalizeDownmix: Flow<Boolean> = ds.data.map { it[NORMALIZE] ?: false }
    val dynaudnorm: Flow<Boolean> = ds.data.map { it[DYNAUDNORM] ?: false }
    val passthrough: Flow<Boolean> = ds.data.map { it[PASSTHROUGH] ?: false }

    suspend fun setDelayMs(v: Long) = ds.edit { it[DELAY_MS] = v }
    suspend fun setPitchCorrection(v: Boolean) = ds.edit { it[PITCH] = v }
    suspend fun setVolumeMax(v: Int) = ds.edit { it[VOLUME_MAX] = v }
    suspend fun setDynaudnorm(v: Boolean) = ds.edit { it[DYNAUDNORM] = v }
    suspend fun setPassthrough(v: Boolean) = ds.edit { it[PASSTHROUGH] = v }

    companion object {
        private val DELAY_MS = longPreferencesKey("audio_delay_ms")
        private val PITCH = booleanPreferencesKey("audio_pitch_correction")
        private val VOLUME_MAX = intPreferencesKey("audio_volume_max")
        private val NORMALIZE = booleanPreferencesKey("audio_normalize_downmix")
        private val DYNAUDNORM = booleanPreferencesKey("audio_dynaudnorm")
        private val PASSTHROUGH = booleanPreferencesKey("audio_passthrough")
    }
}

class DanmakuPreferences(context: Context) {
    private val ds = context.settingsDataStore
    /** 弹幕字号（sp）。 */
    val textSizeSp: Flow<Float> = ds.data.map { it[TEXT_SIZE] ?: 18f }
    /** 弹幕不透明度 0.2~1.0。 */
    val opacity: Flow<Float> = ds.data.map { it[OPACITY] ?: 1.0f }
    /** 弹幕在屏幕上的停留时长（ms）。 */
    val durationMs: Flow<Long> = ds.data.map { it[DURATION] ?: 6000L }
    /** 显示区域占屏高比例 0.3~1.0。 */
    val area: Flow<Float> = ds.data.map { it[AREA] ?: 0.6f }
    /** 最多同屏弹幕数。 */
    val maxCount: Flow<Int> = ds.data.map { it[MAX_COUNT] ?: 120 }

    suspend fun setTextSizeSp(v: Float) = ds.edit { it[TEXT_SIZE] = v }
    suspend fun setOpacity(v: Float) = ds.edit { it[OPACITY] = v }
    suspend fun setDurationMs(v: Long) = ds.edit { it[DURATION] = v }
    suspend fun setArea(v: Float) = ds.edit { it[AREA] = v }
    suspend fun setMaxCount(v: Int) = ds.edit { it[MAX_COUNT] = v }

    companion object {
        private val TEXT_SIZE = floatPreferencesKey("danmaku_text_size_sp")
        private val OPACITY = floatPreferencesKey("danmaku_opacity")
        private val DURATION = longPreferencesKey("danmaku_duration_ms")
        private val AREA = floatPreferencesKey("danmaku_area")
        private val MAX_COUNT = intPreferencesKey("danmaku_max_count")
    }
}

class AdvancedPreferences(context: Context) {
    private val ds = context.settingsDataStore
    val verboseLogging: Flow<Boolean> = ds.data.map { it[VERBOSE] ?: false }
    val tlsVerify: Flow<Boolean> = ds.data.map { it[TLS_VERIFY] ?: true }
    val enableDlnaReceiver: Flow<Boolean> = ds.data.map { it[DLNA_RECEIVER] ?: false }
    val enableAnime4k: Flow<Boolean> = ds.data.map { it[ANIME4K] ?: false }
    val enableHdrToys: Flow<Boolean> = ds.data.map { it[HDR_TOYS] ?: false }
    val enableFrc: Flow<Boolean> = ds.data.map { it[FRC] ?: false }
    /** 打开应用时自动播放最近一次视频 */
    val autoStartLastPlayed: Flow<Boolean> = ds.data.map { it[AUTO_START_LAST_PLAYED] ?: false }
    /** 是否加载 config-dir/scripts 下的 Lua/JS 脚本 */
    val enableLuaScripts: Flow<Boolean> = ds.data.map { it[ENABLE_LUA_SCRIPTS] ?: true }
    /** 通知样式：media_controls / progress_with_chapters */
    val notificationStyle: Flow<String> = ds.data.map { it[NOTIFICATION_STYLE] ?: "media_controls" }
    val danmakuSync: Flow<Boolean> = ds.data.map { it[DANMAKU_SYNC] ?: true }
    val customUserAgent: Flow<String> = ds.data.map { it[USER_AGENT] ?: DEFAULT_USER_AGENT }
    /** dandanplay 开发者凭据（原版内置；复刻由用户自申请后填入）。 */
    val dandanplayAppId: Flow<String> = ds.data.map { it[DANDANPLAY_APP_ID] ?: "" }
    val dandanplayAppSecret: Flow<String> = ds.data.map { it[DANDANPLAY_APP_SECRET] ?: "" }
    /** 在线字幕服务 API key（各自从对应平台申请）。 */
    val subdlApiKey: Flow<String> = ds.data.map { it[SUBDL_KEY] ?: "" }
    val openSubtitlesApiKey: Flow<String> = ds.data.map { it[OPENSUBTITLES_KEY] ?: "" }
    val wyzieApiKey: Flow<String> = ds.data.map { it[WYZIE_KEY] ?: "" }
    /** AI 字幕/翻译（OpenAI 兼容端点） */
    val aiEndpoint: Flow<String> = ds.data.map { it[AI_ENDPOINT] ?: "https://api.openai.com/v1" }
    val aiApiKey: Flow<String> = ds.data.map { it[AI_KEY] ?: "" }
    val aiModel: Flow<String> = ds.data.map { it[AI_MODEL] ?: "whisper-1" }
    val aiSttLanguage: Flow<String> = ds.data.map { it[AI_STT_LANGUAGE] ?: "auto" }
    /** WebDAV 设置备份（单个 JSON 文件 URL + 可选 Basic Auth） */
    val webDavBackupUrl: Flow<String> = ds.data.map { it[WEBDAV_BACKUP_URL] ?: "" }
    val webDavBackupUser: Flow<String> = ds.data.map { it[WEBDAV_BACKUP_USER] ?: "" }
    val webDavBackupPass: Flow<String> = ds.data.map { it[WEBDAV_BACKUP_PASS] ?: "" }
    /** 自定义 mpv 配置存储位置（SAF 目录树 URI） */
    val mpvConfigStorageUri: Flow<String> = ds.data.map { it[MPV_CONFIG_STORAGE_URI] ?: "" }
    val theme: Flow<ThemeMode> = ds.data.map {
        runCatching { ThemeMode.valueOf(it[THEME] ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun setVerboseLogging(v: Boolean) = ds.edit { it[VERBOSE] = v }
    suspend fun setTlsVerify(v: Boolean) = ds.edit { it[TLS_VERIFY] = v }
    suspend fun setEnableDlnaReceiver(v: Boolean) = ds.edit { it[DLNA_RECEIVER] = v }
    suspend fun setEnableAnime4k(v: Boolean) = ds.edit { it[ANIME4K] = v }
    suspend fun setEnableHdrToys(v: Boolean) = ds.edit { it[HDR_TOYS] = v }
    suspend fun setEnableFrc(v: Boolean) = ds.edit { it[FRC] = v }
    suspend fun setAutoStartLastPlayed(v: Boolean) = ds.edit { it[AUTO_START_LAST_PLAYED] = v }
    suspend fun setEnableLuaScripts(v: Boolean) = ds.edit { it[ENABLE_LUA_SCRIPTS] = v }
    suspend fun setNotificationStyle(v: String) = ds.edit { it[NOTIFICATION_STYLE] = v }
    suspend fun setDanmakuSync(v: Boolean) = ds.edit { it[DANMAKU_SYNC] = v }
    suspend fun setCustomUserAgent(v: String) = ds.edit { it[USER_AGENT] = v }
    suspend fun setDandanplayCredentials(appId: String, appSecret: String) = ds.edit {
        it[DANDANPLAY_APP_ID] = appId
        it[DANDANPLAY_APP_SECRET] = appSecret
    }
    suspend fun setSubtitleApiKeys(subdl: String, openSubtitles: String, wyzie: String) = ds.edit {
        it[SUBDL_KEY] = subdl
        it[OPENSUBTITLES_KEY] = openSubtitles
        it[WYZIE_KEY] = wyzie
    }
    suspend fun setAiConfig(endpoint: String, apiKey: String, model: String) = ds.edit {
        it[AI_ENDPOINT] = endpoint
        it[AI_KEY] = apiKey
        it[AI_MODEL] = model
    }
    suspend fun setAiSttLanguage(v: String) = ds.edit { it[AI_STT_LANGUAGE] = v }
    suspend fun setWebDavBackupConfig(url: String, user: String, pass: String) = ds.edit {
        it[WEBDAV_BACKUP_URL] = url
        it[WEBDAV_BACKUP_USER] = user
        it[WEBDAV_BACKUP_PASS] = pass
    }
    suspend fun setMpvConfigStorageUri(uri: String) = ds.edit { it[MPV_CONFIG_STORAGE_URI] = uri }
    suspend fun setTheme(v: ThemeMode) = ds.edit { it[THEME] = v.name }

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        private val VERBOSE = booleanPreferencesKey("adv_verbose_logging")
        private val TLS_VERIFY = booleanPreferencesKey("adv_tls_verify")
        private val DLNA_RECEIVER = booleanPreferencesKey("adv_dlna_receiver")
        private val ANIME4K = booleanPreferencesKey("adv_anime4k")
        private val HDR_TOYS = booleanPreferencesKey("adv_hdr_toys")
        private val FRC = booleanPreferencesKey("adv_frc")
        private val AUTO_START_LAST_PLAYED = booleanPreferencesKey("adv_auto_start_last_played")
        private val ENABLE_LUA_SCRIPTS = booleanPreferencesKey("adv_enable_lua_scripts")
        private val NOTIFICATION_STYLE = stringPreferencesKey("adv_notification_style")
        private val DANMAKU_SYNC = booleanPreferencesKey("adv_danmaku_sync")
        private val USER_AGENT = stringPreferencesKey("adv_user_agent")
        private val DANDANPLAY_APP_ID = stringPreferencesKey("adv_dandanplay_app_id")
        private val DANDANPLAY_APP_SECRET = stringPreferencesKey("adv_dandanplay_app_secret")
        private val SUBDL_KEY = stringPreferencesKey("adv_subdl_api_key")
        private val OPENSUBTITLES_KEY = stringPreferencesKey("adv_opensubtitles_api_key")
        private val WYZIE_KEY = stringPreferencesKey("adv_wyzie_api_key")
        private val AI_ENDPOINT = stringPreferencesKey("adv_ai_endpoint")
        private val AI_KEY = stringPreferencesKey("adv_ai_api_key")
        private val AI_MODEL = stringPreferencesKey("adv_ai_model")
        private val AI_STT_LANGUAGE = stringPreferencesKey("adv_ai_stt_language")
        private val WEBDAV_BACKUP_URL = stringPreferencesKey("adv_webdav_backup_url")
        private val WEBDAV_BACKUP_USER = stringPreferencesKey("adv_webdav_backup_user")
        private val WEBDAV_BACKUP_PASS = stringPreferencesKey("adv_webdav_backup_pass")
        private val MPV_CONFIG_STORAGE_URI = stringPreferencesKey("adv_mpv_config_storage_uri")
        private val THEME = stringPreferencesKey("adv_theme")
    }
}
