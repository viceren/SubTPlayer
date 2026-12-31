package com.example.alistmpv.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/** 设置导出/导入：覆盖 DataStore 全部偏好（JSON 格式，不包含播放历史与数据库）。 */
object SettingsBackup {
    const val VERSION = 1

    sealed interface Value {
        data class Bool(val value: Boolean) : Value
        data class IntVal(val value: Int) : Value
        data class LongVal(val value: Long) : Value
        data class FloatVal(val value: Float) : Value
        data class DoubleVal(val value: Double) : Value
        data class Str(val value: String) : Value
        data class StrSet(val value: Set<String>) : Value
    }

    data class Entry(val key: String, val value: Value)

    fun fromPreferences(prefs: Preferences): List<Entry> {
        val out = ArrayList<Entry>()
        for ((k, v) in prefs.asMap()) {
            val value: Value = when (v) {
                is Boolean -> Value.Bool(v)
                is Int -> Value.IntVal(v)
                is Long -> Value.LongVal(v)
                is Float -> Value.FloatVal(v)
                is Double -> Value.DoubleVal(v)
                is String -> Value.Str(v)
                is Set<*> -> Value.StrSet(v.filterIsInstance<String>().toSet())
                else -> continue
            }
            out.add(Entry(k.name, value))
        }
        return out.sortedBy { it.key }
    }

    fun encode(entries: List<Entry>): String {
        val root = JSONObject()
        root.put("version", VERSION)
        val settings = JSONObject()
        for (e in entries) {
            val obj = JSONObject()
            when (val v = e.value) {
                is Value.Bool -> { obj.put("type", "bool"); obj.put("value", v.value) }
                is Value.IntVal -> { obj.put("type", "int"); obj.put("value", v.value) }
                is Value.LongVal -> { obj.put("type", "long"); obj.put("value", v.value) }
                is Value.FloatVal -> { obj.put("type", "float"); obj.put("value", v.value.toDouble()) }
                is Value.DoubleVal -> { obj.put("type", "double"); obj.put("value", v.value) }
                is Value.Str -> { obj.put("type", "string"); obj.put("value", v.value) }
                is Value.StrSet -> { obj.put("type", "string_set"); obj.put("value", JSONArray(v.value.sorted())) }
            }
            settings.put(e.key, obj)
        }
        root.put("settings", settings)
        return root.toString(2)
    }

    fun decode(json: String): List<Entry> {
        val root = JSONObject(json)
        val version = root.optInt("version", 0)
        require(version == VERSION) { AppText.t("不支持的备份版本：$version", "Unsupported backup version: $version") }
        val settings = root.getJSONObject("settings")
        val out = ArrayList<Entry>()
        for (key in settings.keys()) {
            val obj = settings.getJSONObject(key)
            val value: Value = when (obj.getString("type")) {
                "bool" -> Value.Bool(obj.getBoolean("value"))
                "int" -> Value.IntVal(obj.getInt("value"))
                "long" -> Value.LongVal(obj.getLong("value"))
                "float" -> Value.FloatVal(obj.getDouble("value").toFloat())
                "double" -> Value.DoubleVal(obj.getDouble("value"))
                "string" -> Value.Str(obj.getString("value"))
                "string_set" -> {
                    val arr = obj.getJSONArray("value")
                    Value.StrSet((0 until arr.length()).map { arr.getString(it) }.toSet())
                }
            else -> error(AppText.t("不支持的设置类型：${obj.getString("type")}", "Unsupported setting type: ${obj.getString("type")}"))
            }
            out.add(Entry(key, value))
        }
        return out.sortedBy { it.key }
    }

    suspend fun readFrom(ds: DataStore<Preferences>): List<Entry> = fromPreferences(ds.data.first())

    suspend fun applyTo(ds: DataStore<Preferences>, entries: List<Entry>): Int {
        var count = 0
        ds.edit { prefs ->
            prefs.clear()
            for (e in entries) {
                when (val v = e.value) {
                    is Value.Bool -> prefs[booleanPreferencesKey(e.key)] = v.value
                    is Value.IntVal -> prefs[intPreferencesKey(e.key)] = v.value
                    is Value.LongVal -> prefs[longPreferencesKey(e.key)] = v.value
                    is Value.FloatVal -> prefs[floatPreferencesKey(e.key)] = v.value
                    is Value.DoubleVal -> prefs[doublePreferencesKey(e.key)] = v.value
                    is Value.Str -> prefs[stringPreferencesKey(e.key)] = v.value
                    is Value.StrSet -> prefs[stringSetPreferencesKey(e.key)] = v.value
                }
                count++
            }
        }
        return count
    }
}
