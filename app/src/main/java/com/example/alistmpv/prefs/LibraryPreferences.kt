package com.example.alistmpv.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** 媒体库（Jellyfin/Emby/Plex）连接配置与登录态（token 存 DataStore，与其它凭据一致）。 */
class LibraryPreferences(context: Context) {
    private val ds = context.settingsDataStore

    val server: Flow<String> = ds.data.map { it[SERVER] ?: "" }
    /** jellyfin / plex */
    val kind: Flow<String> = ds.data.map { it[KIND] ?: "jellyfin" }
    val username: Flow<String> = ds.data.map { it[USERNAME] ?: "" }
    val token: Flow<String> = ds.data.map { it[TOKEN] ?: "" }
    val userId: Flow<String> = ds.data.map { it[USER_ID] ?: "" }

    /** Plex OAuth PIN 登录用的客户端标识（首次使用时生成并持久化）。 */
    val plexClientId: Flow<String> = ds.data.map { it[PLEX_CLIENT_ID] ?: "" }

    suspend fun plexClientIdOrCreate(): String {
        val cur = plexClientId.first()
        if (cur.isNotBlank()) return cur
        val created = java.util.UUID.randomUUID().toString()
        ds.edit { it[PLEX_CLIENT_ID] = created }
        return created
    }

    suspend fun save(server: String, kind: String, username: String, token: String, userId: String) =
        ds.edit { p ->
            p[SERVER] = server
            p[KIND] = kind
            p[USERNAME] = username
            p[TOKEN] = token
            p[USER_ID] = userId
        }

    suspend fun clearSession() = ds.edit { p ->
        p.remove(TOKEN)
        p.remove(USER_ID)
    }

    companion object {
        private val SERVER = stringPreferencesKey("library_server")
        private val KIND = stringPreferencesKey("library_kind")
        private val USERNAME = stringPreferencesKey("library_username")
        private val TOKEN = stringPreferencesKey("library_token")
        private val USER_ID = stringPreferencesKey("library_user_id")
        private val PLEX_CLIENT_ID = stringPreferencesKey("library_plex_client_id")
    }
}
