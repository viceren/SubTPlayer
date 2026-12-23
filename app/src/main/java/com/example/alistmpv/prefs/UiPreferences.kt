package com.example.alistmpv.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    }
}
