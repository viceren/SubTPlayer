package com.example.alistmpv.domain.danmu

import android.content.Context
import android.net.Uri
import com.example.alistmpv.BuildConfig
import com.example.alistmpv.database.DanmakuServerDao
import com.example.alistmpv.database.DanmakuServerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import okhttp3.OkHttpClient

/** 弹幕提供者（对应原版 DanmakuProvider）。 */
interface DanmakuProvider {
    fun getId(): String
    suspend fun createSession(episodeId: Long): DanmakuSession?
    suspend fun fetch(title: String, episode: String): DanmakuMatchedSession?
    suspend fun fetchByEpisodeId(episodeId: Long): DanmakuSession?
    suspend fun searchDanmakuEpisodes(keyword: String): List<SearchAnimeEpisodes>
    fun close() {}
}

class DandanplayDanmakuProvider(
    private val client: OkHttpClient,
    private val baseUrl: String,
    private val appId: String = BuildConfig.DANDANPLAY_APP_ID,
    private val appSecret: String = BuildConfig.DANDANPLAY_APP_SECRET
) : DanmakuProvider {
    private val dandanplayClient = DandanplayClient(client, baseUrl, appId, appSecret)

    override fun getId(): String = "dandanplay"

    override suspend fun createSession(episodeId: Long): DanmakuSession? {
        if (episodeId <= 0) return null
        val list = dandanplayClient.getDanmakuList(episodeId)
        return DanmakuSession(episodeId, list.mapNotNull(::parseDandanplayComment))
    }

    override suspend fun fetch(title: String, episode: String): DanmakuMatchedSession? {
        val resp = dandanplayClient.searchEpisode(title, episode)
        val anime = resp.animes.firstOrNull() ?: return null
        val ep = anime.episodes.firstOrNull() ?: return null
        val session = createSession(ep.episodeId) ?: return null
        return DanmakuMatchedSession(session, anime.animeTitle, ep.episodeTitle)
    }

    override suspend fun fetchByEpisodeId(episodeId: Long): DanmakuSession? {
        if (episodeId <= 0) return null
        return createSession(episodeId)
    }

    override suspend fun searchDanmakuEpisodes(keyword: String): List<SearchAnimeEpisodes> =
        dandanplayClient.searchEpisodeAll(keyword).animes
}

interface DanmakuServerRepository {
    fun getAllServers(): Flow<List<DanmakuServerEntity>>
    fun getEnabledServers(): Flow<List<DanmakuServerEntity>>
    suspend fun getServerById(id: Long): DanmakuServerEntity?
    suspend fun insertServer(entity: DanmakuServerEntity): Long
    suspend fun updateServer(entity: DanmakuServerEntity)
    suspend fun deleteServer(entity: DanmakuServerEntity)
    suspend fun deleteServerById(id: Long)
    suspend fun initializeDefaultServers()
}

class DanmakuServerRepositoryImpl(
    private val dao: DanmakuServerDao,
    private val context: Context
) : DanmakuServerRepository {
    override fun getAllServers(): Flow<List<DanmakuServerEntity>> = dao.all()
    override fun getEnabledServers(): Flow<List<DanmakuServerEntity>> = dao.enabled()
    override suspend fun getServerById(id: Long): DanmakuServerEntity? = dao.byId(id)
    override suspend fun insertServer(entity: DanmakuServerEntity): Long = dao.insert(entity)
    override suspend fun updateServer(entity: DanmakuServerEntity) = dao.update(entity)
    override suspend fun deleteServer(entity: DanmakuServerEntity) = dao.delete(entity)
    override suspend fun deleteServerById(id: Long) = dao.deleteById(id)

    /** 对应原版：表为空时插入一条默认服务器（DandanplayClient.baseUrl）。 */
    override suspend fun initializeDefaultServers() {
        if (dao.count() == 0) {
            dao.insert(
                DanmakuServerEntity(
                    name = context.getString(com.example.alistmpv.R.string.danmaku_default_server_name),
                    baseUrl = DandanplayClient.DEFAULT_BASE_URL,
                    enabled = true
                )
            )
        }
    }
}

/** 弹幕仓储（对应原版 DanmakuRepository / DanmakuRepositoryImpl）。 */
interface DanmakuRepository {
    fun createProvider(serverUrl: String): DanmakuProvider
    fun isDandanplayServer(serverUrl: String): Boolean
    suspend fun fetchDanmakuSession(title: String, episode: String, serverUrl: String): DanmakuSessionResult
    suspend fun fetchDanmakuSessionByEpisodeId(episodeId: Long, serverUrl: String): DanmakuSession?
    suspend fun searchDanmakuEpisodes(keyword: String, serverUrl: String): List<SearchAnimeEpisodes>
    fun searchDanmakuEpisodesAcrossServersFlow(keyword: String): Flow<List<DanmakuSearchResult>>
    fun loadLocalDanmakuFile(uri: Uri, context: Context): DanmakuSession?
    fun parseDanmaku(raw: String, episodeId: Long = 0L): DanmakuSession
}

class DanmakuRepositoryImpl(
    private val serverRepository: DanmakuServerRepository,
    private val httpClient: OkHttpClient,
    private val appId: String = BuildConfig.DANDANPLAY_APP_ID,
    private val appSecret: String = BuildConfig.DANDANPLAY_APP_SECRET
) : DanmakuRepository {

    override fun createProvider(serverUrl: String): DanmakuProvider =
        DandanplayDanmakuProvider(httpClient, serverUrl.ifBlank { DandanplayClient.DEFAULT_BASE_URL }, appId, appSecret)

    override fun isDandanplayServer(serverUrl: String): Boolean =
        serverUrl.trimEnd('/') == DandanplayClient.DEFAULT_BASE_URL

    override suspend fun fetchDanmakuSession(
        title: String,
        episode: String,
        serverUrl: String
    ): DanmakuSessionResult = runCatching {
        val matched = createProvider(serverUrl).fetch(title, episode)
            ?: return DanmakuSessionResult.Error("no danmaku matched")
        DanmakuSessionResult.Success(matched.session)
    }.getOrElse { DanmakuSessionResult.Error(it.message ?: "error") }

    override suspend fun fetchDanmakuSessionByEpisodeId(episodeId: Long, serverUrl: String): DanmakuSession? =
        runCatching { createProvider(serverUrl).fetchByEpisodeId(episodeId) }.getOrNull()

    override suspend fun searchDanmakuEpisodes(keyword: String, serverUrl: String): List<SearchAnimeEpisodes> =
        runCatching { createProvider(serverUrl).searchDanmakuEpisodes(keyword) }.getOrDefault(emptyList())

    override fun searchDanmakuEpisodesAcrossServersFlow(keyword: String): Flow<List<DanmakuSearchResult>> = flow {
        val servers = serverRepository.getEnabledServers().first()
        val results = servers.map { server ->
            DanmakuSearchResult(server.baseUrl, searchDanmakuEpisodes(keyword, server.baseUrl))
        }
        emit(results)
    }

    override fun loadLocalDanmakuFile(uri: Uri, context: Context): DanmakuSession? = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return null
        parseDanmaku(raw)
    }.getOrNull()

    override fun parseDanmaku(raw: String, episodeId: Long): DanmakuSession =
        DanmakuSession(episodeId, parseDandanplayXml(raw))
}
